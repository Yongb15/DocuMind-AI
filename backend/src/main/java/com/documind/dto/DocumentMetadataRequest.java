package com.documind.dto;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * 분류·태그 변경 (D-38, D-92). categoryId가 null이면 분류 해제, tagIds는 전체 교체(빈 배열이면 모두 제거).
 * tagIds를 빠뜨린 요청은 "모두 제거"로 오해될 수 있어 필수로 받는다.
 */
public record DocumentMetadataRequest(
        Long categoryId,
        @NotNull(message = "태그 목록(tagIds)을 보내 주세요. 태그를 모두 지우려면 빈 배열 []을 보내면 됩니다.")
        List<@NotNull(message = "태그 id에는 null을 넣을 수 없습니다.") Long> tagIds) {
}
