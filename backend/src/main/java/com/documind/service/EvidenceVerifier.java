package com.documind.service;

import com.documind.domain.AnswerStatus;
import com.documind.domain.Chunk;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * AI 응답의 근거를 원문과 대조한다 (D-34, D-35). AI 없이 단독으로 단위 테스트할 수 있도록 분리했다 (04 SRP).
 * VERIFIED는 근거 형식·인용 검증 통과일 뿐 답변의 의미적 정답을 보장하지 않는다.
 */
@Component
public class EvidenceVerifier {

    // \s는 NBSP(U+00A0)·전각 공백(U+3000)을 포함하지 않아 유니코드 공백 문자(\p{Z})도 함께 지운다 (DEF-004)
    static final Pattern WHITESPACE = Pattern.compile("[\\s\\p{Z}]+");

    private final ObjectMapper objectMapper;

    public EvidenceVerifier(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /** 판정 순서: ① 형식 오류 → AI_ERROR ② 답변 불가·근거 없음 → NO_EVIDENCE ③ 근거 하나라도 불일치 → INVALID_EVIDENCE */
    public VerificationResult verify(String aiJson, List<Chunk> candidates) {
        JsonNode root = parse(aiJson);
        if (root == null || !root.isObject()) {
            return VerificationResult.of(AnswerStatus.AI_ERROR, null, "JSON 파싱 실패");
        }
        JsonNode answerable = root.get("answerable");
        JsonNode answer = root.get("answer");
        JsonNode evidence = root.get("evidence");
        if (answerable == null || !answerable.isBoolean() || answer == null || !answer.isTextual()
                || evidence == null || !evidence.isArray()) {
            return VerificationResult.of(AnswerStatus.AI_ERROR, null, "필수 필드 누락 또는 형식 오류");
        }

        String aiAnswer = answer.asText();
        if (!answerable.asBoolean() || evidence.isEmpty()) {
            return VerificationResult.of(AnswerStatus.NO_EVIDENCE, aiAnswer, "answerable=false 또는 근거 없음");
        }
        // 근거가 있는데 답변이 비어 있으면 보여 줄 내용이 없으므로 형식 오류로 본다 (CODE-001 A-4)
        if (aiAnswer.isBlank()) {
            return VerificationResult.of(AnswerStatus.AI_ERROR, aiAnswer, "근거는 있으나 답변이 비어 있음");
        }

        Map<Long, Chunk> candidateById = candidates.stream()
                .collect(Collectors.toMap(Chunk::getId, Function.identity(), (left, right) -> left));
        List<EvidenceDraft> verified = new ArrayList<>();
        for (JsonNode item : evidence) {
            JsonNode chunkIdNode = item.get("chunkId");
            JsonNode quoteNode = item.get("quote");
            if (chunkIdNode == null || !chunkIdNode.canConvertToLong()
                    || quoteNode == null || !quoteNode.isTextual() || quoteNode.asText().isBlank()) {
                return VerificationResult.of(AnswerStatus.INVALID_EVIDENCE, aiAnswer, "근거 항목 형식 오류");
            }
            Chunk chunk = candidateById.get(chunkIdNode.asLong());
            if (chunk == null) {
                return VerificationResult.of(AnswerStatus.INVALID_EVIDENCE, aiAnswer,
                        "검색 결과에 없는 chunkId " + chunkIdNode.asLong());
            }
            String quote = quoteNode.asText();
            if (!containsIgnoringWhitespace(chunk.getText(), quote)) {
                return VerificationResult.of(AnswerStatus.INVALID_EVIDENCE, aiAnswer,
                        "원문에 없는 인용문 (chunkId " + chunk.getId() + ")");
            }
            verified.add(new EvidenceDraft(chunk, quote));
        }
        return new VerificationResult(AnswerStatus.VERIFIED, aiAnswer, verified, "검증 통과");
    }

    /** PDF 줄바꿈("7\n일") 때문에 맞는 인용이 불일치가 되지 않도록 양쪽 공백을 모두 지우고 비교한다 (D-35, DOC-001). */
    static boolean containsIgnoringWhitespace(String source, String quote) {
        String compactQuote = WHITESPACE.matcher(quote).replaceAll("");
        return !compactQuote.isEmpty() && WHITESPACE.matcher(source).replaceAll("").contains(compactQuote);
    }

    private JsonNode parse(String aiJson) {
        if (aiJson == null || aiJson.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readTree(aiJson);
        } catch (JsonProcessingException exception) {
            return null;
        }
    }
}
