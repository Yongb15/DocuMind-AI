package com.documind.dto;

import com.documind.exception.DocuMindException;
import com.documind.exception.ErrorCode;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

/**
 * 목록 조회 페이지 값 (D-79b): size 기본 20, 최대 100.
 * 100을 넘는 size는 오류 대신 100으로 줄이고(TC-F05-E02 "최대 100으로 제한"), 음수 page·1 미만 size는 400으로 거부한다.
 */
public record PageQuery(int page, int size) {

    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    public static PageQuery of(Integer page, Integer size) {
        int resolvedPage = page == null ? 0 : page;
        int resolvedSize = size == null ? DEFAULT_SIZE : size;
        if (resolvedPage < 0 || resolvedSize < 1) {
            throw new DocuMindException(ErrorCode.INVALID_REQUEST, "page는 0 이상, size는 1 이상이어야 합니다.");
        }
        return new PageQuery(resolvedPage, Math.min(resolvedSize, MAX_SIZE));
    }

    public PageRequest toPageRequest(Sort sort) {
        return PageRequest.of(page, size, sort);
    }
}
