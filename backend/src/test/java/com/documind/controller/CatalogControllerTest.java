package com.documind.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CatalogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createCategory_이름을_trim해서_저장하고_목록은_이름순이다() throws Exception {
        postName("/api/categories", "  지침  ")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("지침"));
        postName("/api/categories", "규정").andExpect(status().isCreated());

        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("규정"))
                .andExpect(jsonPath("$[1].name").value("지침"));
    }

    @Test
    void createCategory_대소문자만다른_중복이면_409_CATEGORY_DUPLICATE() throws Exception {
        postName("/api/categories", "Manual").andExpect(status().isCreated());

        postName("/api/categories", " manual ")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CATEGORY_DUPLICATE"));
    }

    @Test
    void createTag_중복이면_409_TAG_DUPLICATE() throws Exception {
        postName("/api/tags", "도서관").andExpect(status().isCreated());

        postName("/api/tags", "도서관")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TAG_DUPLICATE"));
    }

    @Test
    void createTag_이름길이는_trim후_1에서50자다() throws Exception {
        postName("/api/tags", "가".repeat(50)).andExpect(status().isCreated());

        postName("/api/tags", "나".repeat(51))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        postName("/api/tags", "   ").andExpect(status().isBadRequest());
        postName("/api/tags", "").andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/tags").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 분류삭제_API는_없다_D76() throws Exception {
        mockMvc.perform(delete("/api/categories/1"))
                .andExpect(status().is4xxClientError());
    }

    private ResultActions postName(String path, String name) throws Exception {
        String body = "{\"name\":\"" + name + "\"}";
        return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
