package com.documind.dto;

import com.documind.domain.AnswerStatus;
import com.documind.domain.Document;
import com.documind.domain.Question;
import java.time.LocalDateTime;

/** 질의 이력 목록 한 줄 (CODE_TASK CODE-006). 전체 문서 대상 질문이면 documentId·documentTitle이 null이다. */
public record QuestionHistoryItemResponse(
        Long id,
        String question,
        AnswerStatus status,
        Long documentId,
        String documentTitle,
        String model,
        LocalDateTime createdAt) {

    public static QuestionHistoryItemResponse from(Question question) {
        Document document = question.getDocument();
        return new QuestionHistoryItemResponse(
                question.getId(),
                question.getText(),
                question.getAnswer().getStatus(),
                document == null ? null : document.getId(),
                document == null ? null : document.getTitle(),
                question.getAnswer().getModel(),
                question.getCreatedAt());
    }
}
