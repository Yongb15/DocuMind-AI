package com.documind.dto;

import com.documind.domain.Document;
import com.documind.domain.FileType;
import java.time.LocalDateTime;
import java.util.List;

/** 문서 목록 한 줄. 원문 조각을 읽지 않도록 chunkCount는 넣지 않는다. */
public record DocumentListItemResponse(
        Long id,
        String title,
        FileType fileType,
        LocalDateTime createdAt,
        NamedItemResponse category,
        List<NamedItemResponse> tags,
        boolean hasSummary) {

    public static DocumentListItemResponse of(Document document, boolean hasSummary) {
        return new DocumentListItemResponse(
                document.getId(),
                document.getTitle(),
                document.getFileType(),
                document.getCreatedAt(),
                NamedItemResponse.from(document.getCategory()),
                DocumentResponse.tagsOf(document),
                hasSummary);
    }
}
