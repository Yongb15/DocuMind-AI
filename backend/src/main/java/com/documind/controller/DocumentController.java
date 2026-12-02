package com.documind.controller;

import com.documind.dto.DocumentDetailResponse;
import com.documind.dto.DocumentResponse;
import com.documind.dto.DocumentUploadCommand;
import com.documind.exception.DocuMindException;
import com.documind.exception.ErrorCode;
import com.documind.service.DocumentService;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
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

    @GetMapping("/{id}")
    public DocumentDetailResponse getDetail(@PathVariable("id") Long id) {
        return documentService.getDetail(id);
    }

    private byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException exception) {
            throw new DocuMindException(ErrorCode.UNREADABLE_FILE, ErrorCode.UNREADABLE_FILE.getDefaultMessage(), exception);
        }
    }
}
