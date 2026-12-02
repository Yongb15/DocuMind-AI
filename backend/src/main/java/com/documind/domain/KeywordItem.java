package com.documind.domain;

/**
 * summary.keywords_json 배열의 원소 (D-42). foundInText는 AI 키워드가 문서 원문에 실제로 있는지 대조한 결과다.
 */
public record KeywordItem(String keyword, boolean foundInText) {
}
