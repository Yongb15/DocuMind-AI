package com.documind.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.documind.ai.MockAiProvider;
import com.documind.ai.MockScenario;
import com.documind.config.DocuMindProperties;
import com.documind.domain.Chunk;
import com.documind.domain.Document;
import com.documind.domain.FileType;
import com.documind.domain.KeywordItem;
import com.documind.domain.Summary;
import com.documind.dto.SummaryResponse;
import com.documind.exception.DocuMindException;
import com.documind.exception.ErrorCode;
import com.documind.repository.ChunkRepository;
import com.documind.repository.DocumentRepository;
import com.documind.repository.SummaryRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.util.unit.DataSize;

/**
 * DEF-005: 다른 요청이 같은 문서의 요약을 먼저 INSERT한 상황을 저장소 대역으로 정확히 재현한다.
 * (실제 스레드 경합은 타이밍에 따라 재현되지 않을 수 있어, 처리 경로는 여기서 결정적으로 확인한다.)
 */
class SummaryServiceConcurrencyTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final DocumentRepository documentRepository = mock(DocumentRepository.class);
    private final ChunkRepository chunkRepository = mock(ChunkRepository.class);
    private final SummaryRepository summaryRepository = mock(SummaryRepository.class);
    private SummaryService summaryService;
    private Document document;

    @BeforeEach
    void setUp() {
        DocuMindProperties properties = new DocuMindProperties(
                new DocuMindProperties.Upload(DataSize.ofMegabytes(20)),
                new DocuMindProperties.Chunk(800),
                new DocuMindProperties.Search(5),
                new DocuMindProperties.Summary(6000),
                new DocuMindProperties.Ai("mock", null, "http://localhost:11434", Duration.ofSeconds(60), "normal"));
        summaryService = new SummaryService(documentRepository, chunkRepository, summaryRepository,
                new MockAiProvider(objectMapper, properties), new PromptBuilder(), objectMapper, properties);

        document = new Document("출장 규정", FileType.TXT, null, List.of());
        ReflectionTestUtils.setField(document, "id", 1L);
        document.addChunk(1, null, 1, "출장 규정 출장비는 7일 이내 정산한다.");
        Chunk chunk = document.getChunks().get(0);
        when(documentRepository.findById(1L)).thenReturn(Optional.of(document));
        when(chunkRepository.findByDocumentIdOrderBySequenceAsc(1L)).thenReturn(List.of(chunk));
    }

    @Test
    void generate_다른요청이먼저저장해_UNIQUE위반이면_그행을_덮어쓴다() {
        Summary savedByOther = new Summary(document, "다른 요청의 요약", List.of(new KeywordItem("기존", false)), "mock");
        when(summaryRepository.findByDocumentId(1L))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(savedByOther));
        when(summaryRepository.save(any(Summary.class)))
                .thenThrow(new DataIntegrityViolationException("Duplicate entry '1' for key 'summary.UK_document_id'"))
                .thenAnswer(invocation -> invocation.getArgument(0));

        SummaryResponse response = summaryService.generate(1L);

        verify(summaryRepository, times(2)).save(any(Summary.class));
        assertThat(response.summary()).startsWith("[Mock] 출장 규정");
        assertThat(savedByOther.getText()).startsWith("[Mock] 출장 규정");
        assertThat(savedByOther.getKeywords()).extracting(KeywordItem::keyword).doesNotContain("기존");
    }

    @Test
    void generate_다시시도해도_UNIQUE위반이면_500이아니라_409_SUMMARY_IN_PROGRESS() {
        when(summaryRepository.findByDocumentId(1L)).thenReturn(Optional.empty());
        when(summaryRepository.save(any(Summary.class)))
                .thenThrow(new DataIntegrityViolationException("Duplicate entry"));

        assertThatThrownBy(() -> summaryService.generate(1L))
                .isInstanceOf(DocuMindException.class)
                .extracting(exception -> ((DocuMindException) exception).getErrorCode())
                .isEqualTo(ErrorCode.SUMMARY_IN_PROGRESS);
        assertThat(ErrorCode.SUMMARY_IN_PROGRESS.getStatus().value()).isEqualTo(409);
    }

    @Test
    void generate_정상이면_한번만_저장한다() {
        when(summaryRepository.findByDocumentId(1L)).thenReturn(Optional.empty());
        when(summaryRepository.save(any(Summary.class))).thenAnswer(invocation -> invocation.getArgument(0));

        summaryService.generate(1L);

        verify(summaryRepository, times(1)).save(any(Summary.class));
        assertThat(MockScenario.fromConfig("normal")).isEqualTo(MockScenario.NORMAL);
    }
}
