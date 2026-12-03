package com.documind.dto;

import com.documind.ai.MockAiProvider;
import com.documind.domain.Answer;
import com.documind.domain.AnswerStatus;
import com.documind.domain.Document;
import com.documind.domain.Question;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 질문 결과 (CODE_TASK CODE-005 5절). 질의 이력 상세(CODE-006)도 같은 형식을 쓴다.
 * VERIFIED가 아니면 답변 본문(answerText)을 내보내지 않고 상태별 안내 문구(displayText)만 보여 준다 (D-34).
 */
public record QuestionAnswerResponse(
        Long questionId,
        String question,
        Long documentId,
        String documentTitle,
        AnswerStatus status,
        String displayText,
        String answerText,
        String model,
        boolean aiGenerated,
        boolean mock,
        List<EvidenceResponse> evidences,
        LocalDateTime createdAt) {

    public static final String NO_EVIDENCE_MESSAGE = "문서에서 찾을 수 없습니다.";
    public static final String AI_ERROR_MESSAGE = "AI 응답을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요.";
    public static final String INVALID_EVIDENCE_MESSAGE = "근거를 확인할 수 없어 답변을 표시하지 않습니다.";

    public static QuestionAnswerResponse from(Question question) {
        Answer answer = question.getAnswer();
        AnswerStatus status = answer.getStatus();
        boolean verified = status == AnswerStatus.VERIFIED;
        Document document = question.getDocument();
        String model = answer.getModel();
        return new QuestionAnswerResponse(
                question.getId(),
                question.getText(),
                document == null ? null : document.getId(),
                document == null ? null : document.getTitle(),
                status,
                verified ? answer.getText() : guideMessage(status),
                verified ? answer.getText() : null,
                model,
                model != null,
                MockAiProvider.MODEL_NAME.equals(model),
                verified ? answer.getEvidences().stream().map(EvidenceResponse::from).toList() : List.of(),
                question.getCreatedAt());
    }

    public static String guideMessage(AnswerStatus status) {
        return switch (status) {
            case VERIFIED -> null;
            case NO_EVIDENCE -> NO_EVIDENCE_MESSAGE;
            case INVALID_EVIDENCE -> INVALID_EVIDENCE_MESSAGE;
            case AI_ERROR -> AI_ERROR_MESSAGE;
        };
    }
}
