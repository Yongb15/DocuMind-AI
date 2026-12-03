package com.documind.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.documind.ai.MockAiProvider;
import com.documind.ai.MockScenario;
import com.documind.domain.Document;
import com.documind.domain.FileType;
import com.documind.domain.KeywordItem;
import com.documind.domain.Summary;
import com.documind.dto.SummaryResponse;
import com.documind.exception.DocuMindException;
import com.documind.exception.ErrorCode;
import com.documind.repository.DocumentRepository;
import com.documind.repository.SummaryRepository;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class SummaryServiceTest {

    @Autowired
    private SummaryService summaryService;
    @Autowired
    private MockAiProvider mockAiProvider;
    @Autowired
    private DocumentRepository documentRepository;
    @Autowired
    private SummaryRepository summaryRepository;

    private Document travelRule;

    @BeforeEach
    void setUp() {
        mockAiProvider.resetForTest(MockScenario.NORMAL);
        travelRule = new Document("출장 규정", FileType.TXT, null, List.of());
        travelRule.addChunk(1, null, 1, "출장 규정 제1조 출장비는 출장 종료 후 7일 이내에 정산한다.");
        travelRule.addChunk(2, null, 2, "출장 신청은 출장 3일 전까지 전자결재로 한다.");
        documentRepository.saveAndFlush(travelRule);
    }

    @AfterEach
    void tearDown() {
        mockAiProvider.resetForTest(MockScenario.NORMAL);
    }

    @Test
    void generate_요약과키워드를_저장하고_Mock모델로_표시한다() {
        SummaryResponse response = summaryService.generate(travelRule.getId());

        assertThat(response.summary()).startsWith("[Mock] 출장 규정");
        assertThat(response.model()).isEqualTo("mock");
        assertThat(response.aiGenerated()).isTrue();
        assertThat(response.mock()).isTrue();
        assertThat(response.keywords()).isNotEmpty().allMatch(KeywordItem::foundInText);
        assertThat(response.verifiedKeywordCount()).isEqualTo(response.keywords().size());
        assertThat(mockAiProvider.lastPrompt()).contains("출장비는 출장 종료 후", "출장 신청은");
        assertThat(summaryRepository.findByDocumentId(travelRule.getId())).isPresent();
    }

    @Test
    void generate_원문에없는키워드는_foundInText_false() {
        mockAiProvider.resetForTest(MockScenario.SUMMARY_UNKNOWN_KEYWORD);

        SummaryResponse response = summaryService.generate(travelRule.getId());

        assertThat(response.keywords())
                .contains(new KeywordItem(MockAiProvider.UNKNOWN_KEYWORD, false))
                .anyMatch(KeywordItem::foundInText);
        assertThat(response.verifiedKeywordCount()).isEqualTo(response.keywords().size() - 1);
    }

    @Test
    void generate_다시생성하면_덮어쓰고_행은1개다() {
        Long firstId = summaryRepository.findByDocumentId(travelRule.getId()).map(Summary::getId).orElse(null);
        assertThat(firstId).isNull();

        summaryService.generate(travelRule.getId());
        Long createdId = summaryRepository.findByDocumentId(travelRule.getId()).orElseThrow().getId();
        mockAiProvider.resetForTest(MockScenario.SUMMARY_UNKNOWN_KEYWORD);
        summaryService.generate(travelRule.getId());

        Summary overwritten = summaryRepository.findByDocumentId(travelRule.getId()).orElseThrow();
        assertThat(overwritten.getId()).isEqualTo(createdId);
        assertThat(overwritten.getKeywords()).extracting(KeywordItem::keyword).contains(MockAiProvider.UNKNOWN_KEYWORD);
        assertThat(summaryRepository.count()).isEqualTo(1);
    }

    @Test
    void generate_AI실패면_오류를내고_기존요약은_유지한다() {
        SummaryResponse original = summaryService.generate(travelRule.getId());

        mockAiProvider.resetForTest(MockScenario.BROKEN_JSON);
        assertErrorCode(() -> summaryService.generate(travelRule.getId()), ErrorCode.AI_ERROR);
        mockAiProvider.resetForTest(MockScenario.EXCEPTION);
        assertErrorCode(() -> summaryService.generate(travelRule.getId()), ErrorCode.AI_ERROR);
        mockAiProvider.resetForTest(MockScenario.TIMEOUT);
        assertErrorCode(() -> summaryService.generate(travelRule.getId()), ErrorCode.AI_TIMEOUT);

        Summary kept = summaryRepository.findByDocumentId(travelRule.getId()).orElseThrow();
        assertThat(kept.getText()).isEqualTo(original.summary());
        assertThat(kept.getKeywords()).isEqualTo(original.keywords());
    }

    @Test
    void generate_없는문서면_404() {
        assertErrorCode(() -> summaryService.generate(999999L), ErrorCode.DOCUMENT_NOT_FOUND);
    }

    @Test
    void generate_입력은_설정길이까지만_보내고_키워드대조는_전체원문으로_한다() {
        Document longDocument = new Document("긴 문서", FileType.TXT, null, List.of());
        longDocument.addChunk(1, null, 1, "가".repeat(5990) + " 앞부분");
        longDocument.addChunk(2, null, 2, "뒷부분고유어 는 6000자 뒤에 있다");
        documentRepository.saveAndFlush(longDocument);

        summaryService.generate(longDocument.getId());

        assertThat(mockAiProvider.lastPrompt()).contains("앞부분").doesNotContain("뒷부분고유어");
        assertThat(SummaryService.appearsInText("가 앞부분\n\n뒷부분고유어", "뒷부분고유어")).isTrue();
    }

    @Test
    void appearsInText_대소문자와_공백줄바꿈을_무시한다() {
        String text = "출장비는 7\r\n일 이내에 정산한다. Fire Drill 실시";

        assertThat(SummaryService.appearsInText(text, "7일")).isTrue();
        assertThat(SummaryService.appearsInText(text, "fire drill")).isTrue();
        assertThat(SummaryService.appearsInText(text, "환율")).isFalse();
        assertThat(SummaryService.appearsInText(text, "  ")).isFalse();
        // DEF-004: NBSP·전각 공백도 무시
        assertThat(SummaryService.appearsInText("출장 여비　정산", "출장여비 정산")).isTrue();
    }

    @Test
    void truncate_서로게이트쌍을_자르지않는다() {
        assertThat(SummaryService.truncate("ab😀c", 3)).isEqualTo("ab");
        assertThat(SummaryService.truncate("abc", 5)).isEqualTo("abc");
    }

    private void assertErrorCode(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(DocuMindException.class)
                .extracting(exception -> ((DocuMindException) exception).getErrorCode())
                .isEqualTo(expected);
    }
}
