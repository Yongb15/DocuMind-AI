package com.documind.search;

import com.documind.domain.Chunk;

/** 검색 점수가 붙은 Chunk. 점수 0인 Chunk는 만들지 않는다 (D-30). */
public record ScoredChunk(Chunk chunk, int score) {
}
