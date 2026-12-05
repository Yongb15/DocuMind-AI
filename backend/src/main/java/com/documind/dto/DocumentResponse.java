package com.documind.dto;

import com.documind.domain.Document;
import com.documind.domain.FileType;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/** 업로드 결과·목록용 문서 요약 정보 (원문 조각 제외). */
public record DocumentResponse(
        Long id,
        String title,
        FileType fileType,
        LocalDateTime createdAt,
        NamedItemResponse category,
        List<NamedItemResponse> tags,
        int chunkCount) {

    public static DocumentResponse from(Document document) {
        return new DocumentResponse(
                document.getId(),
                document.getTitle(),
                document.getFileType(),
                document.getCreatedAt(),
                NamedItemResponse.from(document.getCategory()),
                tagsOf(document),
                document.getChunks().size());
    }

    static List<NamedItemResponse> tagsOf(Document document) {
        return document.getTags().stream()
                .map(NamedItemResponse::from)
                .sorted(Comparator.comparing(NamedItemResponse::name))
                .toList();
    }
}
