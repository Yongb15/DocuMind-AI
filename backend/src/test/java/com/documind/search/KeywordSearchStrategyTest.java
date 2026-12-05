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
    private Document leaveGuide;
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

        // 시연 문서 2(연차지침)와 같은 구조: 4개 조각 모두 "연차"를 한 번씩 포함하고, 목적 조항에 "제1조"라는 숫자가 있다
        leaveGuide = new Document("연차지침", FileType.TXT, null, List.of());
        leaveGuide.addChunk(1, null, 1, "가상기관 연차 휴가 운영 지침 (테스트용 가상 문서)");
        leaveGuide.addChunk(2, null, 2, "제1조(목적) 이 지침은 가상기관 직원의 연차 휴가 사용 절차를 정한다.");
        leaveGuide.addChunk(3, null, 3, "제2조(부여) 1년 이상 근무한 직원에게는 연차 휴가 15일을 부여한다.");
        leaveGuide.addChunk(4, null, 4, "제3조(이월) 사용하지 못한 연차는 최대 5일까지 다음 해로 이월할 수 있다.");
        documentRepository.save(leaveGuide);
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void tokenize_조사와어미를떼고_질문어를빼고_2글자이상만_중복없이() {
        // D-31a ①: "며칠", "어디" 같은 질문어는 원문에 없으므로 토큰에서 뺀다
        assertThat(KeywordSearchStrategy.tokenize("연차는 며칠인가요?")).containsExactly("연차");
        assertThat(KeywordSearchStrategy.tokenize("출장비를 어디에서 정산하나요"))
                .containsExactly("출장비", "정산");
        assertThat(KeywordSearchStrategy.tokenize("이월은 언제까지 얼마나 가능한가요"))
                .containsExactly("이월", "가능한가요");
        // 떼고 나면 1글자가 되는 단어는 지킨다("휴가"의 "가", "제도"의 "도")
        assertThat(KeywordSearchStrategy.tokenize("휴가 제도 연차 연차")).containsExactly("휴가", "제도", "연차");
        // 1글자 단어와 문장부호는 버리고, 영문은 소문자로
        assertThat(KeywordSearchStrategy.tokenize("PDF 및 a ?!")).containsExactly("pdf");
        assertThat(KeywordSearchStrategy.tokenize("  ")).isEmpty();
    }

    @Test
    void search_조사를떼어_원문과일치하고_점수내림차순() {
        List<ScoredChunk> result = strategy.search("연차는 며칠인가요?", null, 5);

        // 전체 9개 조각 중 "연차"가 나오는 조각 7개(df=7). leave#2는 2회, 나머지는 1회로 동점
        // → 동점은 수량 표현(15일·5일)이 있는 조각 먼저, 그다음 문서 id·순번 순
        assertThat(result).extracting(item -> item.chunk().getText())
                .containsExactly(
                        "제2조 연차는 최대 5일까지 이월한다. 연차 이월 신청은 12월에 한다.",
                        "제1조 연차 휴가는 15일을 부여한다.",
                        "제2조(부여) 1년 이상 근무한 직원에게는 연차 휴가 15일을 부여한다.",
                        "제3조(이월) 사용하지 못한 연차는 최대 5일까지 다음 해로 이월할 수 있다.",
                        "연차 기간에도 도서관을 이용할 수 있다.");
        double idf = Math.log(1 + 9.0 / 7);
        assertThat(result).extracting(ScoredChunk::score)
                .containsExactly(2 * idf, idf, idf, idf, idf);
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
    void search_수량질문이면_동점중_수량표현있는조각이_제목보다앞선다_CODE005a() {
        // 필수 ①: "며칠"을 빼면 토큰은 "연차"뿐이라 4개 조각이 동점. 15일이 있는 본문이 제목·목적 조항보다 앞
        List<ScoredChunk> result = strategy.search("연차는 며칠인가요?", leaveGuide.getId(), 5);

        assertThat(result).extracting(item -> item.chunk().getSequence()).containsExactly(3, 4, 1, 2);
        assertThat(result.get(0).chunk().getText()).contains("15일");
    }

    @Test
    void search_의문사가없으면_기존정렬을_유지한다_회귀() {
        // 필수 ②: 같은 동점이라도 수량 질문이 아니면 순번 순 그대로
        assertThat(strategy.search("연차 휴가 안내", leaveGuide.getId(), 5))
                .extracting(item -> item.chunk().getSequence()).startsWith(1);
        assertThat(strategy.search("연차", leaveGuide.getId(), 5))
                .extracting(item -> item.chunk().getSequence()).containsExactly(1, 2, 3, 4);
    }

    @Test
    void search_질문어만있으면_토큰이없어_빈결과() {
        // 필수 ③(검색 단계): 불용어만 있는 질문은 검색 0건 → QnaService가 AI를 부르지 않고 NO_EVIDENCE
        assertThat(KeywordSearchStrategy.tokenize("며칠 언제 어디인가요? 왜?")).isEmpty();
        assertThat(strategy.search("며칠 언제 어디인가요? 왜?", null, 5)).isEmpty();
    }

    @Test
    void search_IDF로_드문낱말1회가_흔한낱말1회보다_앞선다() {
        // 범위 = 연차 규정 3개 조각(N=3). "연차"는 #1·#2(df=2), "출장비"는 #3(df=1)
        // 횟수만 세면 #2(2) > #1(1) = #3(1)이라 #1이 #3보다 앞서지만, IDF를 곱하면 드문 낱말의 #3이 #1보다 앞선다
        List<ScoredChunk> result = strategy.search("연차 출장비", leaveRule.getId(), 5);

        assertThat(result).extracting(item -> item.chunk().getSequence()).containsExactly(2, 3, 1);
        org.assertj.core.data.Offset<Double> precision = org.assertj.core.data.Offset.offset(1e-9);
        assertThat(result.get(0).score()).isCloseTo(2 * Math.log(1 + 3.0 / 2), precision);
        assertThat(result.get(1).score()).isCloseTo(Math.log(1 + 3.0 / 1), precision);
        assertThat(result.get(2).score()).isCloseTo(Math.log(1 + 3.0 / 2), precision);
    }

    @Test
    void containsQuantity_숫자와단위만_수량으로본다() {
        assertThat(KeywordSearchStrategy.containsQuantity("연차 휴가 15일을 부여")).isTrue();
        assertThat(KeywordSearchStrategy.containsQuantity("1박 9만 원")).isTrue();
        assertThat(KeywordSearchStrategy.containsQuantity("최대 18학점")).isTrue();
        assertThat(KeywordSearchStrategy.containsQuantity("제1조(목적) 이 지침은")).isFalse();
        assertThat(KeywordSearchStrategy.containsQuantity("숫자 없음")).isFalse();
        assertThat(KeywordSearchStrategy.asksQuantity("연차는 며칠인가요?")).isTrue();
        assertThat(KeywordSearchStrategy.asksQuantity("연차 이월 방법")).isFalse();
    }

    @Test
    void search_topK개까지만() {
        assertThat(strategy.search("연차", null, 2)).hasSize(2);
        assertThat(strategy.search("연차", null, 5)).hasSize(5);
        assertThat(strategy.search("연차", null, 10)).hasSize(7);
    }
}
