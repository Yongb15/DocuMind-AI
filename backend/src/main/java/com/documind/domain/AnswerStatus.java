package com.documind.domain;

/**
 * 답변 검증 상태 (D-34). VERIFIED는 근거 형식·인용 검증 통과를 뜻할 뿐 의미적 정답을 보장하지 않는다.
 */
public enum AnswerStatus {
    VERIFIED,
    NO_EVIDENCE,
    INVALID_EVIDENCE,
    AI_ERROR
}
