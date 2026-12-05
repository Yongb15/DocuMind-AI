package com.documind.dto;

import java.util.List;

/**
 * 업로드 요청을 웹 계층(MultipartFile)과 분리해 서비스에 넘기는 값 (CODE-001 C-4).
 * title이 비어 있으면 확장자를 뺀 파일명을 제목으로 쓴다.
 */
public record DocumentUploadCommand(
        String originalFileName,
        byte[] content,
        String title,
        Long categoryId,
        List<Long> tagIds) {

    public DocumentUploadCommand {
        tagIds = tagIds == null ? List.of() : List.copyOf(tagIds);
    }
}
