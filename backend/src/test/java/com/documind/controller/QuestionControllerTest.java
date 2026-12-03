package com.documind.controller;

import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.documind.ai.MockAiProvider;
import com.documind.ai.MockScenario;
import com.documind.domain.Document;
import com.documind.domain.FileType;
import com.documind.repository.DocumentRepository;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/** POST /api/questions: Mock 시나리오 10종별 응답 (CODE_TASK CODE-005 완료 기준 표). */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class QuestionControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private MockAiProvider mockAiProvider;
    @Autowired
    private DocumentRepository documentRepository;

    private Document document;

    @BeforeEach
    void setUp() {
        document = new Document("연차 규정", FileType.PDF, null, List.of());
        document.addChunk(1, 3, null, "연차 휴가는 1년 이상 근무한 직원에게 15일을 부여한다.");
        documentRepository.saveAndFlush(document);
    }

    @AfterEach
    void tearDown() {
        mockAiProvider.resetForTest(MockScenario.NORMAL);
    }

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({
        "normal, VERIFIED",
        "not-answerable, NO_EVIDENCE",
        "forged-chunk-id, INVALID_EVIDENCE",
        "quote-not-in-source, INVALID_EVIDENCE",
        "partial-forged, INVALID_EVIDENCE",
        "empty-evidence, NO_EVIDENCE",
        "broken-json, AI_ERROR",
        "exception, AI_ERROR",
        "timeout, AI_ERROR",
        "summary-unknown-keyword, VERIFIED"
    })
    void ask_Mock시나리오별_상태(String scenario, String expectedStatus) throws Exception {
        mockAiProvider.resetForTest(MockScenario.fromConfig(scenario));

        ask("{\"question\":\"연차는 며칠인가요?\",\"documentId\":" + document.getId() + "}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value(expectedStatus))
                .andExpect(jsonPath("$.aiGenerated").value(true))
                .andExpect(jsonPath("$.mock").value(true))
                .andExpect(jsonPath("$.model").value("mock"));
    }

    @Test
    void ask_VERIFIED면_답변과_근거위치를_돌려준다() throws Exception {
        ask("{\"question\":\"연차는 며칠인가요?\"}")
                .andExpect(jsonPath("$.status").value("VERIFIED"))
                .andExpect(jsonPath("$.answerText").value(org.hamcrest.Matchers.startsWith("[Mock]")))
                .andExpect(jsonPath("$.documentId").value(nullValue()))
                .andExpect(jsonPath("$.evidences", hasSize(1)))
                .andExpect(jsonPath("$.evidences[0].documentTitle").value("연차 규정"))
                .andExpect(jsonPath("$.evidences[0].page").value(3))
                .andExpect(jsonPath("$.evidences[0].sequence").value(1));
    }

    @Test
    void ask_VERIFIED가아니면_answerText와_근거를_숨기고_안내문구() throws Exception {
        mockAiProvider.resetForTest(MockScenario.FORGED_CHUNK_ID);

        ask("{\"question\":\"연차는 며칠인가요?\"}")
                .andExpect(jsonPath("$.status").value("INVALID_EVIDENCE"))
                .andExpect(jsonPath("$.answerText").value(nullValue()))
                .andExpect(jsonPath("$.evidences", empty()))
                .andExpect(jsonPath("$.displayText").value("근거를 확인할 수 없어 답변을 표시하지 않습니다."));
    }

    @Test
    void ask_검색결과0건이면_AI미호출_NO_EVIDENCE() throws Exception {
        ask("{\"question\":\"우주정거장 발사 일정\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("NO_EVIDENCE"))
                .andExpect(jsonPath("$.aiGenerated").value(false))
                .andExpect(jsonPath("$.mock").value(false))
                .andExpect(jsonPath("$.displayText").value("문서에서 찾을 수 없습니다."));
    }

    @Test
    void ask_입력오류는_400_없는문서는_404() throws Exception {
        ask("{\"question\":\"  \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("QUESTION_INVALID"));
        ask("{\"question\":\"" + "가".repeat(1001) + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("QUESTION_INVALID"));
        ask("{}").andExpect(status().isBadRequest());
        ask("{\"question\":\"연차\",\"documentId\":999999}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));
    }

    private ResultActions ask(String body) throws Exception {
        return mockMvc.perform(post("/api/questions").contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
