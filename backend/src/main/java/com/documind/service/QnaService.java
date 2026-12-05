package com.documind.service;

import com.documind.ai.AiProvider;
import com.documind.ai.AiProviderException;
import com.documind.config.DocuMindProperties;
import com.documind.domain.Answer;
import com.documind.domain.AnswerStatus;
import com.documind.domain.Chunk;
import com.documind.domain.Document;
import com.documind.domain.Question;
import com.documind.dto.PageQuery;
import com.documind.dto.PageResponse;
import com.documind.dto.QuestionAnswerResponse;
import com.documind.dto.QuestionHistoryItemResponse;
import com.documind.exception.DocuMindException;
import com.documind.exception.ErrorCode;
import com.documind.repository.DocumentRepository;
import com.documind.repository.QuestionRepository;
import com.documind.search.ScoredChunk;
import com.documind.search.SearchStrategy;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 질의응답 흐름 조정 (F-03): 검색 → 프롬프트 → AI 호출 → 근거 검증 → 이력 저장.
 * 각 단계는 SearchStrategy, PromptBuilder, AiProvider, EvidenceVerifier에 맡긴다 (04 SRP 개선).
 *
 * 질의 이력 조회(F-05)도 같은 Question·Answer를 다루므로 여기서 함께 제공한다 (04 클래스 다이어그램 history()).
 *
 * ask()는 메서드 전체를 트랜잭션으로 묶지 않는다. AI 호출(최대 60초) 동안 DB 연결을 잡고 있지 않도록
 * 검색과 저장만 각자의 짧은 트랜잭션으로 처리한다.
 */
@Service
public class QnaService {

    public static final int MAX_QUESTION_LENGTH = 1000;
    private static final Logger log = LoggerFactory.getLogger(QnaService.class);

    private final SearchStrategy searchStrategy;
    private final AiProvider aiProvider;
    private final PromptBuilder promptBuilder;
    private final EvidenceVerifier evidenceVerifier;
    private final QuestionRepository questionRepository;
    private final DocumentRepository documentRepository;
    private final int topK;

    public QnaService(
            SearchStrategy searchStrategy,
            AiProvider aiProvider,
            PromptBuilder promptBuilder,
            EvidenceVerifier evidenceVerifier,
            QuestionRepository questionRepository,
            DocumentRepository documentRepository,
            DocuMindProperties properties) {
        this.searchStrategy = searchStrategy;
        this.aiProvider = aiProvider;
        this.promptBuilder = promptBuilder;
        this.evidenceVerifier = evidenceVerifier;
        this.questionRepository = questionRepository;
        this.documentRepository = documentRepository;
        this.topK = properties.search().topK();
    }

    public QuestionAnswerResponse ask(String rawQuestion, Long documentId) {
        String questionText = validateQuestion(rawQuestion);
        Document document = documentId == null
                ? null
                : documentRepository.findById(documentId)
                        .orElseThrow(() -> new DocuMindException(ErrorCode.DOCUMENT_NOT_FOUND));

        List<Chunk> candidates = searchStrategy.search(questionText, documentId, topK).stream()
                .map(ScoredChunk::chunk)
                .toList();

        Question question = new Question(questionText, document);
        if (candidates.isEmpty()) {
            // 근거가 될 조각이 없으면 AI를 부르지 않는다 (D-30). 모델이 없으므로 model은 null
            question.attachAnswer(QuestionAnswerResponse.NO_EVIDENCE_MESSAGE, AnswerStatus.NO_EVIDENCE, null);
            return save(question, "검색 결과 없음", null);
        }

        String prompt = promptBuilder.buildQna(questionText, candidates);
        String aiJson;
        try {
            aiJson = aiProvider.generate(prompt);
        } catch (AiProviderException exception) {
            log.warn("AI 호출 실패: {}", exception.getMessage());
            question.attachAnswer(QuestionAnswerResponse.AI_ERROR_MESSAGE, AnswerStatus.AI_ERROR, aiProvider.modelName());
            return save(question, exception.getErrorCode().name(), null);
        }

        VerificationResult result = evidenceVerifier.verify(aiJson, candidates);
        Answer answer = question.attachAnswer(answerTextOf(result), result.status(), aiProvider.modelName());
        result.evidences().forEach(evidence -> answer.addEvidence(evidence.chunk(), evidence.quote()));
        return save(question, result.reason(), result.detail());
    }

    /** F-05-02: 질의 이력 목록. 최신순, size 최대 100 (D-79b). 없는 documentId로 거르면 빈 목록이다. */
    @Transactional(readOnly = true)
    public PageResponse<QuestionHistoryItemResponse> history(Long documentId, PageQuery pageQuery) {
        Sort latestFirst = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
        Page<Question> page = questionRepository.findHistory(documentId, pageQuery.toPageRequest(latestFirst));
        return PageResponse.of(page, page.getContent().stream().map(QuestionHistoryItemResponse::from).toList());
    }

    /** F-05-02: 당시 답변·근거를 질문 직후와 같은 형식으로 다시 보여 준다. */
    @Transactional(readOnly = true)
    public QuestionAnswerResponse getDetail(Long questionId) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new DocuMindException(ErrorCode.QUESTION_NOT_FOUND));
        return QuestionAnswerResponse.from(question);
    }

    /** D-36 저장값: VERIFIED·INVALID_EVIDENCE는 AI 원래 답변(감사용), 나머지는 고정 안내 문구. */
    private String answerTextOf(VerificationResult result) {
        return switch (result.status()) {
            case VERIFIED, INVALID_EVIDENCE -> result.aiAnswer();
            case NO_EVIDENCE -> QuestionAnswerResponse.NO_EVIDENCE_MESSAGE;
            case AI_ERROR -> QuestionAnswerResponse.AI_ERROR_MESSAGE;
        };
    }

    /** 사유와 chunkId는 INFO로, 인용문·응답 원문 미리보기는 DEBUG로 남긴다 (D-104: 로그에 원문이 쌓이지 않게). */
    private QuestionAnswerResponse save(Question question, String reason, String detail) {
        Question saved = questionRepository.save(question);
        log.info("질의 처리 id={} status={} model={} 사유={}", saved.getId(), saved.getAnswer().getStatus(),
                saved.getAnswer().getModel(), reason);
        if (detail != null) {
            log.debug("질의 처리 id={} 거부 원문 {}", saved.getId(), detail);
        }
        return QuestionAnswerResponse.from(saved);
    }

    private String validateQuestion(String rawQuestion) {
        String question = rawQuestion == null ? "" : rawQuestion.strip();
        if (question.isEmpty() || question.length() > MAX_QUESTION_LENGTH) {
            throw new DocuMindException(ErrorCode.QUESTION_INVALID);
        }
        return question;
    }
}
