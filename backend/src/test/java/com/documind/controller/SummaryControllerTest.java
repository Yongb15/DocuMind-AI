package com.documind.controller;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** POST /api/documents/{id}/summary 와 상세 응답의 summary (TC-F02-01·03·04, E01~E04). */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SummaryControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private MockAiProvider mockAiProvider;
    @Autowired
    private DocumentRepository documentRepository;

    private Document document;

    @BeforeEach
    void setUp() {
        document = new Document("안전교육 안내", FileType.TXT, null, List.of());
        document.addChunk(1, null, 1, "안전교육 안전교육 일정은 매년 3월이다. 안전교육 이수는 필수다.");
        documentRepository.saveAndFlush(document);
    }

    @AfterEach
    void tearDown() {
        mockAiProvider.resetForTest(MockScenario.NORMAL);
    }

    @Test
    void summary_생성하면_200과_요약을_돌려주고_상세에도_보인다() throws Exception {
        mockMvc.perform(get("/api/documents/" + document.getId()))
                .andExpect(jsonPath("$.summary").value(nullValue()));

        mockMvc.perform(post("/api/documents/" + document.getId() + "/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentId").value(document.getId()))
                .andExpect(jsonPath("$.summary").value(org.hamcrest.Matchers.startsWith("[Mock]")))
                .andExpect(jsonPath("$.keywords[0].keyword").value("안전교육"))
                .andExpect(jsonPath("$.keywords[0].foundInText").value(true))
                .andExpect(jsonPath("$.aiGenerated").value(true))
                .andExpect(jsonPath("$.mock").value(true));

        mockMvc.perform(get("/api/documents/" + document.getId()))
                .andExpect(jsonPath("$.summary.model").value("mock"))
                .andExpect(jsonPath("$.summary.verifiedKeywordCount").value(greaterThan(0)));
        // 요약 키워드로 문서 검색이 된다 (TC-F04-05)
        mockMvc.perform(get("/api/documents").param("keyword", "안전교육"))
                .andExpect(jsonPath("$.items[0].id").value(document.getId()))
                .andExpect(jsonPath("$.items[0].hasSummary").value(true));
    }

    @Test
    void summary_원문에없는키워드는_foundInText_false() throws Exception {
        mockAiProvider.resetForTest(MockScenario.SUMMARY_UNKNOWN_KEYWORD);

        mockMvc.perform(post("/api/documents/" + document.getId() + "/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keywords[?(@.keyword == '" + MockAiProvider.UNKNOWN_KEYWORD
                        + "')].foundInText").value(false));
    }

    @Test
    void summary_AI실패는_502_시간초과는_504이고_기존요약을_유지한다() throws Exception {
        mockMvc.perform(post("/api/documents/" + document.getId() + "/summary")).andExpect(status().isOk());

        mockAiProvider.resetForTest(MockScenario.BROKEN_JSON);
        mockMvc.perform(post("/api/documents/" + document.getId() + "/summary"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("AI_ERROR"));
        mockAiProvider.resetForTest(MockScenario.TIMEOUT);
        mockMvc.perform(post("/api/documents/" + document.getId() + "/summary"))
                .andExpect(status().isGatewayTimeout())
                .andExpect(jsonPath("$.code").value("AI_TIMEOUT"));

        mockMvc.perform(get("/api/documents/" + document.getId()))
                .andExpect(jsonPath("$.summary.summary").value(org.hamcrest.Matchers.startsWith("[Mock]")))
                .andExpect(jsonPath("$.chunks[0].text").value(org.hamcrest.Matchers.startsWith("안전교육")));
    }

    @Test
    void summary_없는문서면_404() throws Exception {
        mockMvc.perform(post("/api/documents/999999/summary"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));
    }
}
