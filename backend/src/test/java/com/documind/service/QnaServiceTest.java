package com.documind.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.documind.ai.MockAiProvider;
import com.documind.ai.MockScenario;
import com.documind.domain.AnswerStatus;
import com.documind.domain.Document;
import com.documind.domain.FileType;
import com.documind.domain.Question;
import com.documind.dto.QuestionAnswerResponse;
import com.documind.exception.DocuMindException;
import com.documind.exception.ErrorCode;
import com.documind.repository.DocumentRepository;
import com.documind.repository.QuestionRepository;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class QnaServiceTest {

    @Autowired
    private QnaService qnaService;
    @Autowired
    private MockAiProvider mockAiProvider;
    @Autowired
    private DocumentRepository documentRepository;
    @Autowired
    private QuestionRepository questionRepository;

    private Document leaveRule;

    @BeforeEach
    void setUp() {
        mockAiProvider.resetForTest(MockScenario.NORMAL);
        leaveRule = new Document("연차 규정", FileType.TXT, null, List.of());
        leaveRule.addChunk(1, null, 1, "연차 휴가는 1년 이상 근무한 직원에게 15일을 부여한다.");
        documentRepository.saveAndFlush(leaveRule);
    }

    @AfterEach
    void tearDown() {
        mockAiProvider.resetForTest(MockScenario.NORMAL);
    }

    @Test
    void ask_검색결과가없으면_AI를호출하지않고_NO_EVIDENCE로저장한다() {
        QuestionAnswerResponse response = qnaService.ask("우주정거장 발사 일정은?", null);

        assertThat(mockAiProvider.lastPrompt()).isNull();
        assertThat(response.status()).isEqualTo(AnswerStatus.NO_EVIDENCE);
        assertThat(response.displayText()).isEqualTo("문서에서 찾을 수 없습니다.");
        assertThat(response.aiGenerated()).isFalse();
        Question saved = questionRepository.findById(response.questionId()).orElseThrow();
        assertThat(saved.getAnswer().getModel()).isNull();
        assertThat(saved.getAnswer().getText()).isEqualTo("문서에서 찾을 수 없습니다.");
    }

    @Test
    void ask_질문어만있으면_AI를호출하지않고_NO_EVIDENCE_CODE005a() {
        // 필수 ③: 불용어(며칠·언제·어디)만 남으면 검색 토큰이 없어 검색 0건
        QuestionAnswerResponse response = qnaService.ask("며칠? 언제? 어디인가요?", null);

        assertThat(mockAiProvider.lastPrompt()).isNull();
        assertThat(response.status()).isEqualTo(AnswerStatus.NO_EVIDENCE);
    }

    @Test
    void ask_정상이면_VERIFIED와_근거를저장하고_Mock표시() {
        QuestionAnswerResponse response = qnaService.ask("연차는 며칠인가요?", leaveRule.getId());

        assertThat(mockAiProvider.lastPrompt()).contains("연차 휴가는 1년 이상", "연차는 며칠인가요?");
        assertThat(response.status()).isEqualTo(AnswerStatus.VERIFIED);
        assertThat(response.answerText()).startsWith("[Mock]");
        assertThat(response.displayText()).isEqualTo(response.answerText());
        assertThat(response.aiGenerated()).isTrue();
        assertThat(response.mock()).isTrue();
        assertThat(response.documentTitle()).isEqualTo("연차 규정");
        assertThat(response.evidences()).singleElement().satisfies(evidence -> {
            assertThat(evidence.documentTitle()).isEqualTo("연차 규정");
            assertThat(evidence.paragraph()).isEqualTo(1);
            assertThat(evidence.quote()).isEqualTo("연차 휴가는 1년 이상 근무한 직원에게 15일을 부여한다.".substring(0, 30));
        });
        Question saved = questionRepository.findById(response.questionId()).orElseThrow();
        assertThat(saved.getAnswer().getEvidences()).hasSize(1);
        assertThat(saved.getDocument().getId()).isEqualTo(leaveRule.getId());
    }

    @Test
    void ask_AI예외면_AI_ERROR로저장하고_모델은기록한다() {
        mockAiProvider.resetForTest(MockScenario.EXCEPTION);

        QuestionAnswerResponse response = qnaService.ask("연차는 며칠?", null);

        assertThat(response.status()).isEqualTo(AnswerStatus.AI_ERROR);
        assertThat(response.answerText()).isNull();
        assertThat(response.displayText()).isEqualTo(QuestionAnswerResponse.AI_ERROR_MESSAGE);
        Question saved = questionRepository.findById(response.questionId()).orElseThrow();
        assertThat(saved.getAnswer().getText()).isEqualTo(QuestionAnswerResponse.AI_ERROR_MESSAGE);
        assertThat(saved.getAnswer().getModel()).isEqualTo("mock");
    }

    @Test
    void ask_근거위조면_INVALID_EVIDENCE이고_AI원래답변은_저장하되_응답에는숨긴다() {
        mockAiProvider.resetForTest(MockScenario.PARTIAL_FORGED);

        QuestionAnswerResponse response = qnaService.ask("연차는 며칠?", null);

        assertThat(response.status()).isEqualTo(AnswerStatus.INVALID_EVIDENCE);
        assertThat(response.answerText()).isNull();
        assertThat(response.evidences()).isEmpty();
        assertThat(response.displayText()).isEqualTo(QuestionAnswerResponse.INVALID_EVIDENCE_MESSAGE);
        Question saved = questionRepository.findById(response.questionId()).orElseThrow();
        assertThat(saved.getAnswer().getText()).startsWith("[Mock]");
        assertThat(saved.getAnswer().getEvidences()).isEmpty();
    }

    @Test
    void ask_질문이비었거나_1000자를넘으면_400이고_저장하지않는다() {
        long before = questionRepository.count();

        assertErrorCode(() -> qnaService.ask("   ", null), ErrorCode.QUESTION_INVALID);
        assertErrorCode(() -> qnaService.ask(null, null), ErrorCode.QUESTION_INVALID);
        assertErrorCode(() -> qnaService.ask("가".repeat(1001), null), ErrorCode.QUESTION_INVALID);
        assertErrorCode(() -> qnaService.ask("연차", 999999L), ErrorCode.DOCUMENT_NOT_FOUND);

        assertThat(questionRepository.count()).isEqualTo(before);
        assertThat(qnaService.ask("가".repeat(1000), null).status()).isEqualTo(AnswerStatus.NO_EVIDENCE);
    }

    private void assertErrorCode(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(DocuMindException.class)
                .extracting(exception -> ((DocuMindException) exception).getErrorCode())
                .isEqualTo(expected);
    }
}
