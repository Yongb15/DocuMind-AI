package com.documind.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.documind.ai.AiProvider;
import com.documind.ai.MockAiProvider;
import com.documind.ai.MockScenario;
import com.documind.config.DocuMindProperties;
import com.documind.domain.Document;
import com.documind.domain.FileType;
import com.documind.repository.DocumentRepository;
import com.documind.repository.SummaryRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.util.unit.DataSize;

/**
 * DEF-005 / TC: 요약이 없는 문서에 생성 요청 2건을 동시에 보내도 500이 나지 않고 요약은 1행만 남는다.
 * 두 요청이 모두 AI 응답을 받은 뒤에야 저장을 시작하도록 장벽(barrier)에서 기다리게 해 경합 가능성을 높인다.
 * 실제 커밋이 필요하므로 테스트 트랜잭션을 쓰지 않고, 만든 데이터는 끝나면 지운다(공유 H2라 다른 테스트에 영향 방지).
 */
@SpringBootTest
class SummaryConcurrentRequestTest {

    private static final int ROUNDS = 5;
    private static final CyclicBarrier BARRIER = new CyclicBarrier(2);

    @Autowired
    private SummaryService summaryService;
    @Autowired
    private DocumentRepository documentRepository;
    @Autowired
    private SummaryRepository summaryRepository;

    private final List<Long> createdDocumentIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        for (Long id : createdDocumentIds) {
            summaryRepository.findByDocumentId(id).ifPresent(summaryRepository::delete);
            documentRepository.deleteById(id);
        }
    }

    @Test
    void generate_같은문서에_동시요청2건이와도_실패없이_요약1행() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            for (int round = 0; round < ROUNDS; round++) {
                Document document = new Document("[CODE] 동시 요약 " + round, FileType.TXT, null, List.of());
                document.addChunk(1, null, 1, "출장 규정 출장비는 7일 이내 정산한다. 라운드 " + round);
                Long documentId = documentRepository.saveAndFlush(document).getId();
                createdDocumentIds.add(documentId);

                Future<?> first = executor.submit(() -> summaryService.generate(documentId));
                Future<?> second = executor.submit(() -> summaryService.generate(documentId));

                // 예외가 있으면 get()에서 다시 던져져 테스트가 실패한다
                first.get(30, TimeUnit.SECONDS);
                second.get(30, TimeUnit.SECONDS);
                assertThat(summaryRepository.findByDocumentId(documentId)).isPresent();
            }
            assertThat(summaryRepository.findAll())
                    .filteredOn(summary -> createdDocumentIds.contains(summary.getDocument().getId()))
                    .hasSize(ROUNDS);
        } finally {
            executor.shutdownNow();
        }
    }

    @TestConfiguration
    static class BarrierAiConfig {

        /** 두 요청이 모두 AI 응답을 받은 시점에 함께 저장 단계로 넘어가게 한다. */
        @Bean
        @Primary
        AiProvider barrierAiProvider(ObjectMapper objectMapper) {
            MockAiProvider delegate = new MockAiProvider(objectMapper, new DocuMindProperties(
                    new DocuMindProperties.Upload(DataSize.ofMegabytes(20)),
                    new DocuMindProperties.Chunk(800),
                    new DocuMindProperties.Search(5),
                    new DocuMindProperties.Summary(6000),
                    new DocuMindProperties.Ai("mock", null, "http://localhost:11434", Duration.ofSeconds(60),
                            MockScenario.NORMAL.getConfigValue())));
            return new AiProvider() {
                @Override
                public String generate(String prompt) {
                    String result = delegate.generate(prompt);
                    try {
                        BARRIER.await(10, TimeUnit.SECONDS);
                    } catch (Exception exception) {
                        throw new IllegalStateException(exception);
                    }
                    return result;
                }

                @Override
                public String modelName() {
                    return delegate.modelName();
                }
            };
        }
    }
}
