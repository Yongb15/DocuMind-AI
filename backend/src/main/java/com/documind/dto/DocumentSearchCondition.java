package com.documind.dto;

/** 문서 검색 조건. 값이 없는 조건은 적용하지 않는다 (D-37). */
public record DocumentSearchCondition(String keyword, Long categoryId, Long tagId) {

    public DocumentSearchCondition {
        keyword = keyword == null || keyword.isBlank() ? null : keyword.strip();
    }
}
