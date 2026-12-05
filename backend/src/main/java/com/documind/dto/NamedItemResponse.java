package com.documind.dto;

import com.documind.domain.Category;
import com.documind.domain.Tag;

/** 분류·태그처럼 id와 이름만 가진 항목의 응답. */
public record NamedItemResponse(Long id, String name) {

    public static NamedItemResponse from(Category category) {
        return category == null ? null : new NamedItemResponse(category.getId(), category.getName());
    }

    public static NamedItemResponse from(Tag tag) {
        return new NamedItemResponse(tag.getId(), tag.getName());
    }
}
