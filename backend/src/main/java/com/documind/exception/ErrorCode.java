package com.documind.exception;

import org.springframework.http.HttpStatus;

/**
 * 업무 오류 코드. 화면이 원인을 구분해 안내할 수 있도록 코드를 세분화한다
 * (02 요구사항 정의서 4절: 지원하지 않는 파일, 빈 문서, 검색 결과 없음, AI 호출 실패 구분).
 */
public enum ErrorCode {

    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "요청 값이 올바르지 않습니다."),
    // 업로드 오류 4종 (D-75)
    UNSUPPORTED_FILE_TYPE(HttpStatus.BAD_REQUEST, "PDF 또는 TXT 파일만 업로드할 수 있습니다."),
    FILE_TOO_LARGE(HttpStatus.PAYLOAD_TOO_LARGE, "파일 크기는 20MB 이하만 업로드할 수 있습니다."),
    EMPTY_DOCUMENT(HttpStatus.BAD_REQUEST, "내용이 없는 문서입니다. (빈 파일이거나, 글자를 추출할 수 없는 스캔 이미지 PDF입니다.)"),
    UNREADABLE_FILE(HttpStatus.BAD_REQUEST, "파일을 읽을 수 없습니다. 손상된 파일인지 확인하고, TXT는 UTF-8로 저장해 주세요."),
    DOCUMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "문서를 찾을 수 없습니다."),
    CATEGORY_NOT_FOUND(HttpStatus.NOT_FOUND, "분류를 찾을 수 없습니다."),
    TAG_NOT_FOUND(HttpStatus.NOT_FOUND, "태그를 찾을 수 없습니다."),
    QUESTION_NOT_FOUND(HttpStatus.NOT_FOUND, "질의 이력을 찾을 수 없습니다."),
    QUESTION_INVALID(HttpStatus.BAD_REQUEST, "질문은 공백을 제외하고 1~1,000자로 입력해 주세요."),
    SUMMARY_IN_PROGRESS(HttpStatus.CONFLICT, "같은 문서의 요약을 다른 요청이 생성하고 있습니다. 잠시 후 다시 시도해 주세요."),
    // 이름 중복은 대소문자를 구분하지 않는다 (D-92)
    CATEGORY_DUPLICATE(HttpStatus.CONFLICT, "같은 이름의 분류가 이미 있습니다."),
    TAG_DUPLICATE(HttpStatus.CONFLICT, "같은 이름의 태그가 이미 있습니다."),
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
