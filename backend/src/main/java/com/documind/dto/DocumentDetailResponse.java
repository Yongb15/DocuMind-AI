package com.documind.dto;

import com.documind.domain.Document;
import com.documind.domain.FileType;
import java.time.LocalDateTime;
import java.util.List;

/** 문서 상세: 원문 조각을 순번대로 포함한다 (03 API GET /api/documents/{id}). */
public record DocumentDetailResponse(
        Long id,
        String title,
        FileType fileType,
        LocalDateTime createdAt,
        NamedItemResponse category,
        List<NamedItemResponse> tags,
        List<ChunkResponse> chunks) {

    public static DocumentDetailResponse from(Document document) {
        return new DocumentDetailResponse(
                document.getId(),
                document.getTitle(),
                document.getFileType(),
                document.getCreatedAt(),
                NamedItemResponse.from(document.getCategory()),
                DocumentResponse.tagsOf(document),
                document.getChunks().stream().map(ChunkResponse::from).toList());
    }
}
