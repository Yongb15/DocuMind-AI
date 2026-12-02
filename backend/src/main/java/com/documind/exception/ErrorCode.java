package com.documind.exception;

import org.springframework.http.HttpStatus;

/**
 * 업무 오류 코드. 화면이 원인을 구분해 안내할 수 있도록 코드를 세분화한다
 * (02 요구사항 정의서 4절: 지원하지 않는 파일, 빈 문서, 검색 결과 없음, AI 호출 실패 구분).
 */
public enum ErrorCode {

    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "요청 값이 올바르지 않습니다."),
    UNSUPPORTED_FILE_TYPE(HttpStatus.BAD_REQUEST, "PDF 또는 TXT 파일만 업로드할 수 있습니다."),
    INVALID_FILE_CONTENT(HttpStatus.BAD_REQUEST, "파일 내용이 확장자와 맞지 않거나 손상되었습니다."),
    INVALID_ENCODING(HttpStatus.BAD_REQUEST, "TXT 파일은 UTF-8로 저장해 주세요."),
    EMPTY_FILE(HttpStatus.BAD_REQUEST, "빈 파일은 업로드할 수 없습니다."),
    TEXT_NOT_EXTRACTED(HttpStatus.UNPROCESSABLE_ENTITY, "문서에서 텍스트를 추출할 수 없습니다. (스캔 이미지 PDF는 지원하지 않습니다.)"),
    FILE_TOO_LARGE(HttpStatus.PAYLOAD_TOO_LARGE, "업로드할 수 있는 최대 파일 크기를 초과했습니다."),
    DOCUMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "문서를 찾을 수 없습니다."),
    CATEGORY_NOT_FOUND(HttpStatus.NOT_FOUND, "분류를 찾을 수 없습니다."),
    TAG_NOT_FOUND(HttpStatus.NOT_FOUND, "태그를 찾을 수 없습니다."),
    QUESTION_NOT_FOUND(HttpStatus.NOT_FOUND, "질의 이력을 찾을 수 없습니다."),
    DUPLICATE_NAME(HttpStatus.CONFLICT, "이미 같은 이름이 있습니다."),
    AI_ERROR(HttpStatus.BAD_GATEWAY, "AI 호출에 실패했습니다. 잠시 후 다시 시도해 주세요."),
    AI_TIMEOUT(HttpStatus.GATEWAY_TIMEOUT, "AI 응답 시간이 초과되었습니다. 잠시 후 다시 시도해 주세요."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다.");

    private final HttpStatus status;
    private final String defaultMessage;

    ErrorCode(HttpStatus status, String defaultMessage) {
        this.status = status;
        this.defaultMessage = defaultMessage;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}
