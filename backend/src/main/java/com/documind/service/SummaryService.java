package com.documind.service;

import com.documind.ai.AiProvider;
import com.documind.ai.AiProviderException;
import com.documind.config.DocuMindProperties;
import com.documind.domain.Chunk;
import com.documind.domain.Document;
import com.documind.domain.KeywordItem;
import com.documind.domain.Summary;
import com.documind.dto.SummaryResponse;
import com.documind.exception.DocuMindException;
import com.documind.exception.ErrorCode;
import com.documind.repository.ChunkRepository;
import com.documind.repository.DocumentRepository;
import com.documind.repository.SummaryRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

/**
 * F-02 문서 요약·키워드 생성. 업로드와 분리된 별도 요청이며(D-40) 동기로 처리한다.
 * AI 호출이 실패하면 저장하지 않고 오류를 그대로 올려 기존 요약을 유지한다 (D-41).
 * QnaService와 같은 이유로 AI 호출 동안 트랜잭션을 잡지 않는다.
 */
@Service
public class SummaryService {

    /** 프롬프트에서 요청하는 키워드 수. AI가 더 많이 내도 저장은 MAX_KEYWORDS까지만 한다. */
    static final int KEYWORD_COUNT = 5;
    static final int MAX_KEYWORDS = 10;
    static final String INVALID_RESPONSE_MESSAGE = "AI 요약 응답 형식이 올바르지 않습니다. 다시 시도해 주세요.";
    // 인용 대조(EvidenceVerifier)와 같은 기준: NBSP·전각 공백도 공백으로 본다 (DEF-004)
    private static final Pattern WHITESPACE = EvidenceVerifier.WHITESPACE;
    private static final Logger log = LoggerFactory.getLogger(SummaryService.class);

    private final DocumentRepository documentRepository;
    private final ChunkRepository chunkRepository;
    private final SummaryRepository summaryRepository;
    private final AiProvider aiProvider;
    private final PromptBuilder promptBuilder;
    private final ObjectMapper objectMapper;
    private final int maxInputLength;

    public SummaryService(
            DocumentRepository documentRepository,
            ChunkRepository chunkRepository,
            SummaryRepository summaryRepository,
            AiProvider aiProvider,
            PromptBuilder promptBuilder,
            ObjectMapper objectMapper,
            DocuMindProperties properties) {
        this.documentRepository = documentRepository;
        this.chunkRepository = chunkRepository;
        this.summaryRepository = summaryRepository;
        this.aiProvider = aiProvider;
        this.promptBuilder = promptBuilder;
        this.objectMapper = objectMapper;
        this.maxInputLength = properties.summary().maxInputLength();
    }

    /** 요약을 새로 만들거나 덮어쓴다 (D-40: 문서당 1개). */
    public SummaryResponse generate(Long documentId) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new DocuMindException(ErrorCode.DOCUMENT_NOT_FOUND));
        String fullText = chunkRepository.findByDocumentIdOrderBySequenceAsc(documentId).stream()
                .map(Chunk::getText)
                .collect(Collectors.joining("\n\n"));

        String prompt = promptBuilder.buildSummary(truncate(fullText, maxInputLength), KEYWORD_COUNT);
        // AiProviderException(AI_ERROR 502 / AI_TIMEOUT 504)은 잡지 않고 올린다: 저장 전이라 기존 요약이 유지된다
        String aiJson = aiProvider.generate(prompt);
        ParsedSummary parsed = parse(aiJson);

        // 키워드 대조는 잘린 입력이 아니라 문서 전체 원문을 기준으로 한다
        List<KeywordItem> keywords = parsed.keywords().stream()
                .map(keyword -> new KeywordItem(keyword, appearsInText(fullText, keyword)))
                .toList();

        Summary saved = saveOrOverwrite(document, parsed.summary(), keywords);
        log.info("요약 생성 documentId={} model={} 입력={}자/{}자 키워드={}개(원문 확인 {}개)", documentId,
                saved.getModel(), Math.min(fullText.length(), maxInputLength), fullText.length(), keywords.size(),
                keywords.stream().filter(KeywordItem::foundInText).count());
        return SummaryResponse.from(documentId, saved);
    }

    /**
     * 요약이 없는 문서에 생성 요청이 동시에 두 번 오면 둘 다 "기존 요약 없음"으로 보고 INSERT해
     * summary.document_id UNIQUE에 걸린다 (DEF-005). 그때는 먼저 저장된 행을 다시 읽어 덮어쓰고,
     * 그래도 실패하면 500 대신 409로 알린다 (D-98).
     */
    private Summary saveOrOverwrite(Document document, String text, List<KeywordItem> keywords) {
        try {
            return summaryRepository.save(prepare(document, text, keywords));
        } catch (DataIntegrityViolationException firstFailure) {
            log.info("요약 동시 생성 감지 documentId={}, 먼저 저장된 요약을 덮어씁니다", document.getId());
            try {
                return summaryRepository.save(prepare(document, text, keywords));
            } catch (DataIntegrityViolationException retryFailure) {
                throw new DocuMindException(ErrorCode.SUMMARY_IN_PROGRESS,
                        ErrorCode.SUMMARY_IN_PROGRESS.getDefaultMessage(), retryFailure);
            }
        }
    }

    /** 기존 요약이 있으면 덮어쓰고(D-40: 문서당 1행), 없으면 새로 만든다. */
    private Summary prepare(Document document, String text, List<KeywordItem> keywords) {
        return summaryRepository.findByDocumentId(document.getId())
                .map(existing -> {
                    existing.overwrite(text, keywords, aiProvider.modelName());
                    return existing;
                })
                .orElseGet(() -> new Summary(document, text, keywords, aiProvider.modelName()));
    }

    /** D-43: 모델 컨텍스트가 정해지지 않아 앞부분부터 설정 길이까지만 보낸다. 서로게이트 쌍은 쪼개지 않는다. */
    static String truncate(String text, int maxLength) {
        if (text.length() <= maxLength) {
            return text;
        }
        int end = Character.isHighSurrogate(text.charAt(maxLength - 1)) ? maxLength - 1 : maxLength;
        return text.substring(0, end);
    }

    /** D-42: 대소문자와 공백(줄바꿈 포함)을 무시하고 원문에 그대로 나오는지 본다. */
    static boolean appearsInText(String text, String keyword) {
        String compactKeyword = WHITESPACE.matcher(keyword).replaceAll("").toLowerCase(Locale.ROOT);
        String compactText = WHITESPACE.matcher(text).replaceAll("").toLowerCase(Locale.ROOT);
        return !compactKeyword.isEmpty() && compactText.contains(compactKeyword);
    }

    private ParsedSummary parse(String aiJson) {
        JsonNode root;
        try {
            root = aiJson == null || aiJson.isBlank() ? null : objectMapper.readTree(aiJson);
        } catch (JsonProcessingException exception) {
            throw new AiProviderException(ErrorCode.AI_ERROR, INVALID_RESPONSE_MESSAGE, exception);
        }
        if (root == null || !root.isObject()) {
            throw new AiProviderException(ErrorCode.AI_ERROR, INVALID_RESPONSE_MESSAGE);
        }
        JsonNode summaryNode = root.get("summary");
        JsonNode keywordsNode = root.get("keywords");
        if (summaryNode == null || !summaryNode.isTextual() || summaryNode.asText().isBlank()
                || keywordsNode == null || !keywordsNode.isArray()) {
            throw new AiProviderException(ErrorCode.AI_ERROR, INVALID_RESPONSE_MESSAGE);
        }

        // 같은 키워드가 대소문자만 달리 반복되면 하나만 남긴다
        Set<String> seen = new LinkedHashSet<>();
        List<String> keywords = new ArrayList<>();
        for (JsonNode item : keywordsNode) {
            if (!item.isTextual() || item.asText().isBlank()) {
                continue;
            }
            String keyword = item.asText().strip();
            if (seen.add(keyword.toLowerCase(Locale.ROOT)) && keywords.size() < MAX_KEYWORDS) {
                keywords.add(keyword);
            }
        }
        if (keywords.isEmpty()) {
            throw new AiProviderException(ErrorCode.AI_ERROR, INVALID_RESPONSE_MESSAGE);
        }
        return new ParsedSummary(summaryNode.asText().strip(), keywords);
    }

    private record ParsedSummary(String summary, List<String> keywords) {
    }
}
