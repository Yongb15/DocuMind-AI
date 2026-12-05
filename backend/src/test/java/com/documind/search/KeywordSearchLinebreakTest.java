package com.documind.search;

import static org.assertj.core.api.Assertions.assertThat;

import com.documind.domain.Document;
import com.documind.domain.FileType;
import com.documind.repository.ChunkRepository;
import com.documind.repository.DocumentRepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.assertj.core.data.Offset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

/**
 * FIX-003 / DEF-006(D-99): PDF 추출 텍스트의 낱말 중간 줄바꿈 때문에 검색이 실패하던 문제.
 * 점수·IDF는 공백을 모두 지운 문자열에서 세고, 저장 원문은 그대로 둔다.
 */
@DataJpaTest
@Import(KeywordSearchStrategy.class)
class KeywordSearchLinebreakTest {

    @Autowired
    private KeywordSearchStrategy strategy;
    @Autowired
    private DocumentRepository documentRepository;
    @Autowired
    private ChunkRepository chunkRepository;
    @Autowired
    private EntityManager entityManager;

    private Document manual;

    @BeforeEach
    void setUp() {
        manual = new Document("연구실 안전관리 매뉴얼", FileType.PDF, null, List.of());
        // QA 실측(DEF-006): PDFBox가 줄 끝에서 낱말을 끊어 "화학물\r\n질이"처럼 저장한다
        manual.addChunk(1, 3, null, "연구실에서 화학물\r\n질이 피부에 닿으면 비상 샤워기로 15분 이상 씻어 낸다.");
        manual.addChunk(2, 4, null, "화학 실험 일정은 학기 초에 공지한다.");
        manual.addChunk(3, 5, null, "Material safety\ndata sheet must be kept near the lab entrance.");
        manual.addChunk(4, 6, null, "출장 비용은 실비로 정산한다.");
        documentRepository.save(manual);
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void search_낱말중간줄바꿈이있어도_화학물질로_검색된다() {
        List<ScoredChunk> result = strategy.search("화학물질", manual.getId(), 5);

        assertThat(result).extracting(item -> item.chunk().getSequence()).containsExactly(1);
        // 저장·화면용 원문은 바뀌지 않는다
        assertThat(result.get(0).chunk().getText()).contains("화학물\r\n질이");
        assertThat(chunkRepository.findByDocumentIdOrderBySequenceAsc(manual.getId()).get(0).getText())
                .contains("화학물\r\n질이");
    }

    @Test
    void idf_df도_공백을지운문자열기준으로_센다() {
        List<String> texts = List.of(
                KeywordSearchStrategy.searchable("화학물\r\n질이 닿으면"),
                KeywordSearchStrategy.searchable("화학 실험 일정"));

        Map<String, Double> idf = KeywordSearchStrategy.idf(Set.of("화학물질"), texts);

        // df=1(첫 조각만), N=2 → ln(1 + 2/1). 공백을 지우지 않으면 df=0이라 0이 된다
        assertThat(idf.get("화학물질")).isCloseTo(Math.log(1 + 2.0), Offset.offset(1e-9));
    }

    @Test
    void searchable_NBSP_전각공백_CRLF를_모두지우고_소문자로() {
        assertThat(KeywordSearchStrategy.searchable("Safety Data　시트\r\n관리")).isEqualTo("safetydata시트관리");
    }

    @Test
    void 영문은_띄어쓴질문과_붙여쓴질문_모두_일치한다() {
        // "safety\ndata" 원문: 띄어 쓴 질문은 토큰 2개로, 붙여 쓴 질문은 공백 제거 후 일치로 찾는다
        assertThat(strategy.search("safety data", manual.getId(), 5))
                .extracting(item -> item.chunk().getSequence()).containsExactly(3);
        assertThat(strategy.search("safetydata", manual.getId(), 5))
                .extracting(item -> item.chunk().getSequence()).containsExactly(3);
    }

    @Test
    void 알려진한계_낱말경계를넘는_부분일치가_생길수있다() {
        // "출장 비용"의 공백을 지우면 "출장비용"이 되어 "장비"가 걸린다(오탐). D-99 채택 시 감수한 한계로 REPORT에 기록
        assertThat(strategy.search("장비", manual.getId(), 5))
                .extracting(item -> item.chunk().getSequence()).containsExactly(4);
    }
}
