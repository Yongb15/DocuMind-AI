package com.documind.dto;

import com.documind.domain.AnswerEvidence;
import com.documind.domain.Chunk;
import com.documind.domain.Document;

/**
 * 근거 카드 한 장: 문서명과 위치(PDF 페이지 또는 TXT 문단)와 인용문 (F-03-02).
 * 근거 문서가 없어진 경우에도 화면이 깨지지 않도록 null을 허용한다 (CODE-006).
 */
public record EvidenceResponse(
        Long chunkId,
        Long documentId,
        String documentTitle,
        Integer page,
        Integer paragraph,
        Integer sequence,
        String quote) {

    public static EvidenceResponse from(AnswerEvidence evidence) {
        return of(evidence.getChunk(), evidence.getQuote());
    }

    public static EvidenceResponse of(Chunk chunk, String quote) {
        if (chunk == null) {
            return new EvidenceResponse(null, null, null, null, null, null, quote);
        }
        Document document = chunk.getDocument();
        return new EvidenceResponse(
                chunk.getId(),
                document == null ? null : document.getId(),
                document == null ? null : document.getTitle(),
                chunk.getPage(),
                chunk.getParagraph(),
                chunk.getSequence(),
                quote);
    }
}
