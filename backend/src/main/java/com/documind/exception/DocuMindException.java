package com.documind.exception;

/**
 * 모든 업무 예외의 상위 클래스. GlobalExceptionHandler가 {code, message}로 변환한다.
 */
public class DocuMindException extends RuntimeException {

    private final ErrorCode errorCode;

    public DocuMindException(ErrorCode errorCode) {
        this(errorCode, errorCode.getDefaultMessage());
    }

    public DocuMindException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public DocuMindException(ErrorCode errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
