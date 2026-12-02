package com.documind.service;

import com.documind.config.DocuMindProperties;
import com.documind.domain.Category;
import com.documind.domain.Document;
import com.documind.domain.FileType;
import com.documind.domain.Tag;
import com.documind.dto.DocumentDetailResponse;
import com.documind.dto.DocumentResponse;
import com.documind.dto.DocumentUploadCommand;
import com.documind.exception.DocuMindException;
import com.documind.exception.ErrorCode;
import com.documind.extraction.ChunkDraft;
import com.documind.extraction.ExtractedText;
import com.documind.extraction.ExtractorCreatorRegistry;
import com.documind.extraction.TextChunker;
import com.documind.repository.CategoryRepository;
import com.documind.repository.DocumentRepository;
import com.documind.repository.TagRepository;
import java.io.ByteArrayInputStream;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 문서 업로드 파이프라인의 흐름 조정자 (파이프-필터: 검증 → 추출 → 분할 → 저장, D-10).
 * 추출은 ExtractorCreatorRegistry, 분할은 TextChunker에 맡기고 여기서는 순서와 트랜잭션만 다룬다 (04 SRP).
 */
@Service
public class DocumentService {

    private static final Logger log = LoggerFactory.getLogger(DocumentService.class);

    private final DocumentRepository documentRepository;
    private final CategoryRepository categoryRepository;
    private final TagRepository tagRepository;
    private final ExtractorCreatorRegistry extractorCreatorRegistry;
    private final TextChunker textChunker;
    private final long maxFileBytes;

    public DocumentService(
            DocumentRepository documentRepository,
            CategoryRepository categoryRepository,
            TagRepository tagRepository,
            ExtractorCreatorRegistry extractorCreatorRegistry,
            TextChunker textChunker,
            DocuMindProperties properties) {
        this.documentRepository = documentRepository;
        this.categoryRepository = categoryRepository;
        this.tagRepository = tagRepository;
        this.extractorCreatorRegistry = extractorCreatorRegistry;
        this.textChunker = textChunker;
        this.maxFileBytes = properties.upload().maxFileSize().toBytes();
    }

    @Transactional
    public DocumentResponse upload(DocumentUploadCommand command) {
        long startedAt = System.nanoTime();

        FileType fileType = validateFile(command);
        Category category = findCategory(command.categoryId());
        Set<Tag> tags = findTags(command.tagIds());

        ExtractedText extractedText = extractorCreatorRegistry.creatorFor(fileType)
                .extract(new ByteArrayInputStream(command.content()));
        long extractedAt = System.nanoTime();
        List<ChunkDraft> drafts = textChunker.split(extractedText);

        Document document = new Document(resolveTitle(command), fileType, category, tags);
        for (ChunkDraft draft : drafts) {
            document.addChunk(draft.sequence(), draft.page(), draft.paragraph(), draft.text());
        }
        Document saved = documentRepository.saveAndFlush(document);
        long savedAt = System.nanoTime();

        // NFR-02(5MB 문서 5초 이내) 측정용: 추출과 분할·저장 시간을 따로 남긴다 (CODE-001 C-6)
        log.info("문서 업로드 id={} type={} bytes={} chunks={} 추출={}ms 분할·저장={}ms 합계={}ms",
                saved.getId(), fileType, command.content().length, drafts.size(),
                toMillis(extractedAt - startedAt), toMillis(savedAt - extractedAt), toMillis(savedAt - startedAt));
        return DocumentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public DocumentDetailResponse getDetail(Long documentId) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new DocuMindException(ErrorCode.DOCUMENT_NOT_FOUND));
        return DocumentDetailResponse.from(document);
    }

    private FileType validateFile(DocumentUploadCommand command) {
        FileType fileType = FileType.fromFileName(command.originalFileName())
                .orElseThrow(() -> new DocuMindException(ErrorCode.UNSUPPORTED_FILE_TYPE));
        byte[] content = command.content();
        if (content == null || content.length == 0) {
            throw new DocuMindException(ErrorCode.EMPTY_DOCUMENT);
        }
        // 20MB "초과"만 거부한다. 정확히 20MB는 허용 (D-75)
        if (content.length > maxFileBytes) {
            throw new DocuMindException(ErrorCode.FILE_TOO_LARGE);
        }
        return fileType;
    }

    private Category findCategory(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new DocuMindException(ErrorCode.CATEGORY_NOT_FOUND));
    }

    private Set<Tag> findTags(List<Long> tagIds) {
        Set<Long> uniqueIds = new LinkedHashSet<>(tagIds);
        List<Tag> tags = tagRepository.findAllById(uniqueIds);
        if (tags.size() != uniqueIds.size()) {
            throw new DocuMindException(ErrorCode.TAG_NOT_FOUND);
        }
        return new LinkedHashSet<>(tags);
    }

    private String resolveTitle(DocumentUploadCommand command) {
        String title = command.title();
        if (title == null || title.isBlank()) {
            String fileName = command.originalFileName();
            title = fileName.substring(0, fileName.lastIndexOf('.'));
        }
        title = title.strip();
        if (title.isEmpty()) {
            title = command.originalFileName();
        }
        return title.length() > Document.MAX_TITLE_LENGTH ? title.substring(0, Document.MAX_TITLE_LENGTH) : title;
    }

    private long toMillis(long nanos) {
        return nanos / 1_000_000;
    }
}
