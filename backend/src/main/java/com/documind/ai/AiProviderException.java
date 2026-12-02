package com.documind.ai;

import com.documind.exception.DocuMindException;
import com.documind.exception.ErrorCode;

/** AI 호출 실패·시간 초과. Q&A에서는 AI_ERROR 상태로, 요약에서는 오류 응답으로 처리한다 (D-34, D-41). */
public class AiProviderException extends DocuMindException {

    public AiProviderException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }

    public AiProviderException(ErrorCode errorCode, String message, Throwable cause) {
        super(errorCode, message, cause);
    }
}
