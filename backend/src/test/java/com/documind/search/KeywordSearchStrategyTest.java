package com.documind.search;

import static org.assertj.core.api.Assertions.assertThat;

import com.documind.domain.Document;
import com.documind.domain.FileType;
import com.documind.repository.DocumentRepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import(KeywordSearchStrategy.class)
class KeywordSearchStrategyTest {

    @Autowired
    private KeywordSearchStrategy strategy;
    @Autowired
    private DocumentRepository documentRepository;
    @Autowired
    private EntityManager entityManager;

    private Document leaveRule;
    private Document library;

    @BeforeEach
    void setUp() {
        leaveRule = new Document("연차 규정", FileType.TXT, null, List.of());
        leaveRule.addChunk(1, null, 1, "제1조 연차 휴가는 15일을 부여한다.");
        leaveRule.addChunk(2, null, 2, "제2조 연차는 최대 5일까지 이월한다. 연차 이월 신청은 12월에 한다.");
        leaveRule.addChunk(3, null, 3, "제3조 출장비는 실비로 정산한다.");
        documentRepository.save(leaveRule);

        library = new Document("도서관 이용 안내", FileType.TXT, null, List.of());
        library.addChunk(1, null, 1, "도서 대출은 1인 5권까지 가능하다.");
        library.addChunk(2, null, 2, "연차 기간에도 도서관을 이용할 수 있다.");
        documentRepository.save(library);
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void tokenize_조사와어미를떼고_2글자이상만_중복없이() {
        assertThat(KeywordSearchStrategy.tokenize("연차는 며칠인가요?"))
                .containsExactly("연차", "며칠");
        assertThat(KeywordSearchStrategy.tokenize("출장비를 어디에서 정산하나요"))
                .containsExactly("출장비", "어디", "정산");
        // 떼고 나면 1글자가 되는 단어는 지킨다("휴가"의 "가", "제도"의 "도")
        assertThat(KeywordSearchStrategy.tokenize("휴가 제도 연차 연차")).containsExactly("휴가", "제도", "연차");
        // 1글자 단어와 문장부호는 버리고, 영문은 소문자로
        assertThat(KeywordSearchStrategy.tokenize("PDF 및 a ?!")).containsExactly("pdf");
        assertThat(KeywordSearchStrategy.tokenize("  ")).isEmpty();
    }

    @Test
    void search_조사를떼어_원문과일치하고_점수내림차순() {
        List<ScoredChunk> result = strategy.search("연차는 며칠인가요?", null, 5);

        // "연차" 등장 횟수: leave#2(2회) > leave#1(1회) = library#2(1회) → 같으면 문서 id, 순번 순
        assertThat(result).extracting(item -> item.chunk().getText())
                .containsExactly(
                        "제2조 연차는 최대 5일까지 이월한다. 연차 이월 신청은 12월에 한다.",
                        "제1조 연차 휴가는 15일을 부여한다.",
                        "연차 기간에도 도서관을 이용할 수 있다.");
        assertThat(result).extracting(ScoredChunk::score).containsExactly(2, 1, 1);
        assertThat(result.get(0).chunk().getDocument().getTitle()).isEqualTo("연차 규정");
    }

    @Test
    void search_점수0인조각은_제외하고_하나도없으면_빈목록() {
        assertThat(strategy.search("출장비 정산", null, 5)).extracting(item -> item.chunk().getSequence())
                .containsExactly(3);
        assertThat(strategy.search("우주정거장 발사", null, 5)).isEmpty();
        assertThat(strategy.search("?? !", null, 5)).isEmpty();
    }

    @Test
    void search_documentId가있으면_그문서만() {
        List<ScoredChunk> result = strategy.search("연차", library.getId(), 5);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).chunk().getDocument().getId()).isEqualTo(library.getId());
    }

    @Test
    void search_topK개까지만() {
        assertThat(strategy.search("연차", null, 2)).hasSize(2);
        assertThat(strategy.search("연차", null, 5)).hasSize(3);
    }
}
