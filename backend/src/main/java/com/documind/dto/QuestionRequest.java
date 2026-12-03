package com.documind.dto;

/**
 * 질문 요청 (D-32). documentId가 없으면 전체 문서가 대상이다.
 * 길이 검사는 공백 제거 후 값으로 해야 하므로 서비스에서 한다 (D-79b).
 */
public record QuestionRequest(String question, Long documentId) {
}
