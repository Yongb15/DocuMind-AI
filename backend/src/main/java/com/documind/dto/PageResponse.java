package com.documind.dto;

import java.util.List;
import org.springframework.data.domain.Page;

/**
 * 목록 응답. Spring Page를 그대로 직렬화하면 구조가 버전마다 달라질 수 있어 필요한 값만 담는다 (CODE-001 B-5).
 */
public record PageResponse<T>(List<T> items, int page, int size, long totalElements, int totalPages) {

    public static <T> PageResponse<T> of(Page<?> page, List<T> items) {
        return new PageResponse<>(items, page.getNumber(), page.getSize(), page.getTotalElements(),
                page.getTotalPages());
    }
}
