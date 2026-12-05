package com.documind.extraction;

/** 저장 전 조각. sequence는 문서 안에서 1부터 이어진다. */
public record ChunkDraft(int sequence, Integer page, Integer paragraph, String text) {
}
