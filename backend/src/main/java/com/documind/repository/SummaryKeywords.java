package com.documind.repository;

import com.documind.domain.KeywordItem;
import java.util.List;

/** 키워드 검색용 조회 결과. 요약 본문(LONGTEXT)은 읽지 않는다. */
public record SummaryKeywords(Long documentId, List<KeywordItem> keywords) {
}
