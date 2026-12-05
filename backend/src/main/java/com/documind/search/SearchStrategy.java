package com.documind.search;

import java.util.List;

/**
 * Q&A 근거 검색 Strategy (05 설명서 2절, D-14). 검색 방식이 바뀌어도 QnaService는 수정하지 않는다.
 */
public interface SearchStrategy {

    /**
     * @param documentId null이면 전체 문서, 값이 있으면 그 문서의 Chunk만 찾는다 (D-32)
     * @return 점수 내림차순 최대 topK개. 점수 0은 포함하지 않는다
     */
    List<ScoredChunk> search(String query, Long documentId, int topK);
}
