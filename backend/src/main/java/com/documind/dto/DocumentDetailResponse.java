package com.documind.dto;

import com.documind.domain.Document;
import com.documind.domain.FileType;
import com.documind.domain.Summary;
import java.time.LocalDateTime;
import java.util.List;

/** 문서 상세: 원문 조각을 순번대로, 요약이 있으면 요약도 포함한다 (03 API GET /api/documents/{id}, 화면 S-03). */
public record DocumentDetailResponse(
        Long id,
        String title,
        FileType fileType,
        LocalDateTime createdAt,
        NamedItemResponse category,
        List<NamedItemResponse> tags,
        List<ChunkResponse> chunks,
        SummaryResponse summary) {

    public static DocumentDetailResponse from(Document document, Summary summary) {
        return new DocumentDetailResponse(
                document.getId(),
                document.getTitle(),
                document.getFileType(),
                document.getCreatedAt(),
                NamedItemResponse.from(document.getCategory()),
                DocumentResponse.tagsOf(document),
                document.getChunks().stream().map(ChunkResponse::from).toList(),
                SummaryResponse.from(document.getId(), summary));
    }
}
