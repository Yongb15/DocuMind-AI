package com.documind.controller;

import com.documind.dto.DocumentDetailResponse;
import com.documind.dto.DocumentListItemResponse;
import com.documind.dto.DocumentMetadataRequest;
import com.documind.dto.DocumentResponse;
import com.documind.dto.DocumentSearchCondition;
import com.documind.dto.DocumentUploadCommand;
import com.documind.dto.PageQuery;
import com.documind.dto.PageResponse;
import com.documind.dto.SummaryResponse;
import com.documind.exception.DocuMindException;
import com.documind.exception.ErrorCode;
import com.documind.service.DocumentService;
import com.documind.service.SummaryService;
import jakarta.validation.Valid;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;
    private final SummaryService summaryService;

    public DocumentController(DocumentService documentService, SummaryService summaryService) {
        this.documentService = documentService;
        this.summaryService = summaryService;
    }

    /** F-01: PDF·TXT 등록 및 텍스트 추출·분할 저장. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentResponse> upload(
            @RequestPart("file") MultipartFile file,
            @RequestParam(value = "title", required = false) String title,
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @RequestParam(value = "tagIds", required = false) List<Long> tagIds) {
        DocumentUploadCommand command = new DocumentUploadCommand(
                file.getOriginalFilename(), readBytes(file), title, categoryId, tagIds);
        DocumentResponse response = documentService.upload(command);
        return ResponseEntity.created(URI.create("/api/documents/" + response.id())).body(response);
    }

    /** F-04-03: 문서 목록·검색. 조건은 모두 선택이며 AND로 결합한다. */
    @GetMapping
    public PageResponse<DocumentListItemResponse> search(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @RequestParam(value = "tagId", required = false) Long tagId,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return documentService.search(new DocumentSearchCondition(keyword, categoryId, tagId), PageQuery.of(page, size));
    }

    @GetMapping("/{id}")
    public DocumentDetailResponse getDetail(@PathVariable("id") Long id) {
        return documentService.getDetail(id);
    }

    /** F-04-01·02: 분류 지정·해제, 태그 전체 교체. */
    @PatchMapping("/{id}/metadata")
    public DocumentResponse updateMetadata(
            @PathVariable("id") Long id, @Valid @RequestBody DocumentMetadataRequest request) {
        return documentService.updateMetadata(id, request);
    }

    /**
     * F-02: 요약·키워드 생성 또는 재생성(덮어쓰기, D-40). 동기 호출이며
     * AI 실패는 502(AI_ERROR)·504(AI_TIMEOUT)로 응답하고 기존 요약은 그대로 둔다 (D-41).
     */
    @PostMapping("/{id}/summary")
    public SummaryResponse generateSummary(@PathVariable("id") Long id) {
        return summaryService.generate(id);
    }

    private byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException exception) {
            throw new DocuMindException(ErrorCode.UNREADABLE_FILE, ErrorCode.UNREADABLE_FILE.getDefaultMessage(), exception);
        }
    }
}
