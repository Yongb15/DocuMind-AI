package com.documind.dto;

/** 분류·태그 등록 요청. 길이 검사는 trim 이후 값으로 해야 하므로 서비스에서 한다 (D-92). */
public record NameRequest(String name) {
}
