package com.documind.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.documind.ai.MockAiProvider;
import com.documind.ai.MockScenario;
import com.documind.domain.Document;
import com.documind.domain.FileType;
import com.documind.dto.QuestionAnswerResponse;
import com.documind.repository.DocumentRepository;
import com.documind.service.QnaService;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** F-05 질의 이력: 목록(최신순·문서 필터·페이지), 상세(상태별 저장 내용), 404. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class QuestionHistoryTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private QnaService qnaService;
    @Autowired
    private MockAiProvider mockAiProvider;
    @Autowired
    private DocumentRepository documentRepository;

    private Document leaveRule;
    private QuestionAnswerResponse verified;
    private QuestionAnswerResponse noEvidence;
    private QuestionAnswerResponse invalid;
    private QuestionAnswerResponse aiError;

    @BeforeEach
    void setUp() {
        leaveRule = new Document("연차 규정", FileType.TXT, null, List.of());
        leaveRule.addChunk(1, null, 1, "연차 휴가는 1년 이상 근무한 직원에게 15일을 부여한다.");
        documentRepository.saveAndFlush(leaveRule);

        // 상태 4종을 한 건씩 만든다 (D-36: 모든 상태 저장)
        mockAiProvider.resetForTest(MockScenario.NORMAL);
        verified = qnaService.ask("연차는 며칠?", leaveRule.getId());
        noEvidence = qnaService.ask("우주정거장 발사", null);
        mockAiProvider.resetForTest(MockScenario.QUOTE_NOT_IN_SOURCE);
        invalid = qnaService.ask("연차 이월", leaveRule.getId());
        mockAiProvider.resetForTest(MockScenario.TIMEOUT);
        aiError = qnaService.ask("연차 신청", null);
    }

    @AfterEach
    void tearDown() {
        mockAiProvider.resetForTest(MockScenario.NORMAL);
    }

    @Test
    void history_최신순이고_모든상태가_저장된다() throws Exception {
        mockMvc.perform(get("/api/questions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(4))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.items[*].id").value(contains(
                        aiError.questionId().intValue(), invalid.questionId().intValue(),
                        noEvidence.questionId().intValue(), verified.questionId().intValue())))
                .andExpect(jsonPath("$.items[*].status").value(contains(
                        "AI_ERROR", "INVALID_EVIDENCE", "NO_EVIDENCE", "VERIFIED")))
                .andExpect(jsonPath("$.items[0].documentId").value(nullValue()))
                .andExpect(jsonPath("$.items[0].documentTitle").value(nullValue()))
                .andExpect(jsonPath("$.items[0].model").value("mock"))
                .andExpect(jsonPath("$.items[2].model").value(nullValue()))
                .andExpect(jsonPath("$.items[1].documentTitle").value("연차 규정"))
                .andExpect(jsonPath("$.items[1].question").value("연차 이월"));
    }

    @Test
    void history_문서필터와_페이지() throws Exception {
        mockMvc.perform(get("/api/questions").param("documentId", leaveRule.getId().toString()))
                .andExpect(jsonPath("$.items[*].status").value(contains("INVALID_EVIDENCE", "VERIFIED")));
        mockMvc.perform(get("/api/questions").param("documentId", "999999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", empty()));
        mockMvc.perform(get("/api/questions").param("size", "3").param("page", "1"))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items[0].status").value("VERIFIED"));
    }

    @Test
    void history_size는_100으로제한_잘못된page는_400() throws Exception {
        mockMvc.perform(get("/api/questions").param("size", "100000"))
                .andExpect(jsonPath("$.size").value(100));
        mockMvc.perform(get("/api/questions").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        mockMvc.perform(get("/api/questions").param("page", "abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void detail_VERIFIED는_당시답변과_근거를_다시보여준다() throws Exception {
        mockMvc.perform(get("/api/questions/" + verified.questionId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VERIFIED"))
                .andExpect(jsonPath("$.question").value("연차는 며칠?"))
                .andExpect(jsonPath("$.answerText").value(verified.answerText()))
                .andExpect(jsonPath("$.mock").value(true))
                .andExpect(jsonPath("$.evidences", hasSize(1)))
                .andExpect(jsonPath("$.evidences[0].documentTitle").value("연차 규정"))
                .andExpect(jsonPath("$.evidences[0].paragraph").value(1))
                .andExpect(jsonPath("$.evidences[0].quote").value(verified.evidences().get(0).quote()));
    }

    @Test
    void detail_VERIFIED가아니면_안내문구만_보여준다() throws Exception {
        mockMvc.perform(get("/api/questions/" + invalid.questionId()))
                .andExpect(jsonPath("$.status").value("INVALID_EVIDENCE"))
                .andExpect(jsonPath("$.answerText").value(nullValue()))
                .andExpect(jsonPath("$.evidences", empty()))
                .andExpect(jsonPath("$.displayText").value(QuestionAnswerResponse.INVALID_EVIDENCE_MESSAGE));
        mockMvc.perform(get("/api/questions/" + noEvidence.questionId()))
                .andExpect(jsonPath("$.status").value("NO_EVIDENCE"))
                .andExpect(jsonPath("$.aiGenerated").value(false))
                .andExpect(jsonPath("$.displayText").value(QuestionAnswerResponse.NO_EVIDENCE_MESSAGE));
        mockMvc.perform(get("/api/questions/" + aiError.questionId()))
                .andExpect(jsonPath("$.status").value("AI_ERROR"))
                .andExpect(jsonPath("$.aiGenerated").value(true))
                .andExpect(jsonPath("$.displayText").value(QuestionAnswerResponse.AI_ERROR_MESSAGE));
    }

    @Test
    void detail_없는질문이면_404_QUESTION_NOT_FOUND() throws Exception {
        mockMvc.perform(get("/api/questions/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("QUESTION_NOT_FOUND"));
    }
}
