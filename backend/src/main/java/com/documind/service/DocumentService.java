package com.documind.service;

import com.documind.config.DocuMindProperties;
import com.documind.domain.Category;
import com.documind.domain.Document;
import com.documind.domain.FileType;
import com.documind.domain.Tag;
import com.documind.dto.DocumentDetailResponse;
import com.documind.dto.DocumentListItemResponse;
import com.documind.dto.DocumentMetadataRequest;
import com.documind.dto.DocumentResponse;
import com.documind.dto.DocumentSearchCondition;
import com.documind.dto.DocumentUploadCommand;
import com.documind.dto.PageQuery;
import com.documind.dto.PageResponse;
import com.documind.exception.DocuMindException;
import com.documind.exception.ErrorCode;
import com.documind.extraction.ChunkDraft;
import com.documind.extraction.ExtractedText;
import com.documind.extraction.ExtractorCreatorRegistry;
import com.documind.extraction.TextChunker;
import com.documind.repository.CategoryRepository;
import com.documind.repository.DocumentRepository;
import com.documind.repository.DocumentSpecifications;
import com.documind.repository.SummaryKeywords;
import com.documind.repository.SummaryRepository;
import com.documind.repository.TagRepository;
import java.io.ByteArrayInputStream;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 문서 업로드 파이프라인의 흐름 조정자 (파이프-필터: 검증 → 추출 → 분할 → 저장, D-10).
 * 추출은 ExtractorCreatorRegistry, 분할은 TextChunker에 맡기고 여기서는 순서와 트랜잭션만 다룬다 (04 SRP).
 * 문서 검색과 분류·태그 변경(F-04)도 문서 단위 작업이라 여기서 다룬다 (04 클래스 다이어그램).
 */
@Service
public class DocumentService {

    static final String UNTITLED = "제목 없음";
    private static final Logger log = LoggerFactory.getLogger(DocumentService.class);

    private final DocumentRepository documentRepository;
    private final CategoryRepository categoryRepository;
    private final TagRepository tagRepository;
    private final SummaryRepository summaryRepository;
    private final ExtractorCreatorRegistry extractorCreatorRegistry;
    private final TextChunker textChunker;
    private final long maxFileBytes;

    public DocumentService(
            DocumentRepository documentRepository,
            CategoryRepository categoryRepository,
            TagRepository tagRepository,
            SummaryRepository summaryRepository,
            ExtractorCreatorRegistry extractorCreatorRegistry,
            TextChunker textChunker,
            DocuMindProperties properties) {
        this.documentRepository = documentRepository;
        this.categoryRepository = categoryRepository;
        this.tagRepository = tagRepository;
        this.summaryRepository = summaryRepository;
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
        return DocumentDetailResponse.from(document, summaryRepository.findByDocumentId(documentId).orElse(null));
    }

    /** F-04-03: 제목·요약 키워드·분류·태그 조건을 AND로 결합해 최신 업로드순으로 찾는다 (D-37, D-92). */
    @Transactional(readOnly = true)
    public PageResponse<DocumentListItemResponse> search(DocumentSearchCondition condition, PageQuery pageQuery) {
        Specification<Document> specification = (root, query, builder) -> builder.conjunction();
        if (condition.keyword() != null) {
            Set<Long> keywordMatchedIds = findDocumentIdsByKeyword(condition.keyword());
            specification = specification.and(
                    DocumentSpecifications.titleContainsOrIdIn(condition.keyword(), keywordMatchedIds));
        }
        if (condition.categoryId() != null) {
            specification = specification.and(DocumentSpecifications.hasCategory(condition.categoryId()));
        }
        if (condition.tagId() != null) {
            specification = specification.and(DocumentSpecifications.hasTag(condition.tagId()));
        }

        Sort latestFirst = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
        Page<Document> page = documentRepository.findAll(specification, pageQuery.toPageRequest(latestFirst));

        List<Long> documentIds = page.getContent().stream().map(Document::getId).toList();
        Set<Long> summarizedIds = documentIds.isEmpty()
                ? Set.of()
                : new HashSet<>(summaryRepository.findDocumentIdsWithSummary(documentIds));
        List<DocumentListItemResponse> items = page.getContent().stream()
                .map(document -> DocumentListItemResponse.of(document, summarizedIds.contains(document.getId())))
                .toList();
        return PageResponse.of(page, items);
    }

    /** F-04-01·02: 분류는 지정/해제, 태그는 전체 교체한다. 하나라도 없으면 아무것도 바꾸지 않는다 (D-92). */
    @Transactional
    public DocumentResponse updateMetadata(Long documentId, DocumentMetadataRequest request) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new DocuMindException(ErrorCode.DOCUMENT_NOT_FOUND));
        Category category = findCategory(request.categoryId());
        Set<Tag> tags = findTags(request.tagIds());
        document.changeCategory(category);
        document.changeTags(tags);
        return DocumentResponse.from(document);
    }

    /**
     * keywords_json의 문자열 형식이 DB마다 달라(MySQL은 콜론 뒤 공백) LIKE로는 필드명·true까지 걸리므로,
     * 키워드 항목 단위로 대소문자 무시 부분 일치를 Java에서 판정한다. MVP 규모(문서 수십 건)를 전제로 한다.
     */
    private Set<Long> findDocumentIdsByKeyword(String keyword) {
        String lowerKeyword = keyword.toLowerCase(Locale.ROOT);
        Set<Long> matched = new HashSet<>();
        for (SummaryKeywords summary : summaryRepository.findAllKeywords()) {
            boolean anyMatch = summary.keywords().stream()
                    .anyMatch(item -> item.keyword() != null
                            && item.keyword().toLowerCase(Locale.ROOT).contains(lowerKeyword));
            if (anyMatch) {
                matched.add(summary.documentId());
            }
        }
        return matched;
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
        String title = command.title() == null ? "" : command.title().strip();
        if (title.isEmpty()) {
            title = baseNameWithoutExtension(command.originalFileName()).strip();
        }
        if (title.isEmpty()) {
            title = UNTITLED;
        }
        return title.length() > Document.MAX_TITLE_LENGTH ? title.substring(0, Document.MAX_TITLE_LENGTH) : title;
    }

    /**
     * 파일명에 경로가 섞여 오면(API 직접 호출 시 "../../evil.txt" 등) 마지막 경로 구분자 뒤의 이름만 쓴다 (DEF-003).
     * 브라우저는 이름만 보내지만, 서버는 클라이언트를 믿지 않는다.
     */
    static String baseNameWithoutExtension(String fileName) {
        String name = fileName == null ? "" : fileName;
        int separator = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        name = name.substring(separator + 1);
        int dot = name.lastIndexOf('.');
        return dot >= 0 ? name.substring(0, dot) : name;
    }

    private long toMillis(long nanos) {
        return nanos / 1_000_000;
    }
}
