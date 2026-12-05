package com.documind.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.documind.domain.Category;
import com.documind.domain.Tag;
import com.documind.extraction.TestPdfs;
import com.documind.repository.CategoryRepository;
import com.documind.repository.DocumentRepository;
import com.documind.repository.TagRepository;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DocumentControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private DocumentRepository documentRepository;
    @Autowired
    private CategoryRepository categoryRepository;
    @Autowired
    private TagRepository tagRepository;

    @Test
    void upload_TXT정상등록이면_201과_조각이저장된다() throws Exception {
        // given
        Category category = categoryRepository.save(new Category("규정"));
        Tag tag = tagRepository.save(new Tag("인사"));
        MockMultipartFile file = txt("휴가규정.txt", "제1조 목적\n\n제2조 연차는 15일이다.");

        // when, then
        mockMvc.perform(multipart("/api/documents").file(file)
                        .param("categoryId", category.getId().toString())
                        .param("tagIds", tag.getId().toString()))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/documents/")))
                .andExpect(jsonPath("$.title").value("휴가규정"))
                .andExpect(jsonPath("$.fileType").value("TXT"))
                .andExpect(jsonPath("$.chunkCount").value(2))
                .andExpect(jsonPath("$.category.name").value("규정"))
                .andExpect(jsonPath("$.tags[0].name").value("인사"));
        assertThat(documentRepository.count()).isEqualTo(1);
    }

    @Test
    void upload_PDF등록후_상세조회하면_페이지위치가있는_조각이나온다() throws Exception {
        // given
        MockMultipartFile file = new MockMultipartFile("file", "manual.pdf", MediaType.APPLICATION_PDF_VALUE,
                TestPdfs.withPages("Page one text", "Page two text"));
        String location = mockMvc.perform(multipart("/api/documents").file(file).param("title", "  업무 매뉴얼  "))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");

        // when, then
        mockMvc.perform(get(location))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("업무 매뉴얼"))
                .andExpect(jsonPath("$.category").value(nullValue()))
                .andExpect(jsonPath("$.chunks", hasSize(2)))
                .andExpect(jsonPath("$.chunks[0].sequence").value(1))
                .andExpect(jsonPath("$.chunks[1].page").value(2))
                .andExpect(jsonPath("$.chunks[1].paragraph").value(nullValue()))
                .andExpect(jsonPath("$.chunks[1].text").value("Page two text"));
    }

    @Test
    void upload_파일명에경로가있으면_마지막이름만_제목으로쓴다_DEF003() throws Exception {
        mockMvc.perform(multipart("/api/documents").file(txt("../../evil.txt", "본문")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("evil"));
        mockMvc.perform(multipart("/api/documents").file(txt("C:\\Users\\user\\보고서.v2.txt", "본문")))
                .andExpect(jsonPath("$.title").value("보고서.v2"));
        // 이름이 확장자뿐이면 "제목 없음"
        mockMvc.perform(multipart("/api/documents").file(txt("dir/.txt", "본문")))
                .andExpect(jsonPath("$.title").value("제목 없음"));
        // 직접 입력한 제목이 있으면 그대로(앞뒤 공백만 제거)
        mockMvc.perform(multipart("/api/documents").file(txt("../a.txt", "본문")).param("title", "  안내문  "))
                .andExpect(jsonPath("$.title").value("안내문"));
    }

    @Test
    void upload_지원하지않는확장자면_400_UNSUPPORTED_FILE_TYPE() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "보고서.docx", "application/octet-stream", new byte[] {1});

        mockMvc.perform(multipart("/api/documents").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_FILE_TYPE"));
        assertThat(documentRepository.count()).isZero();
    }

    @Test
    void upload_빈파일이면_400_EMPTY_DOCUMENT() throws Exception {
        mockMvc.perform(multipart("/api/documents").file(txt("empty.txt", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("EMPTY_DOCUMENT"));
    }

    @Test
    void upload_UTF8이아닌TXT면_400_UNREADABLE_FILE() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "cp949.txt", MediaType.TEXT_PLAIN_VALUE,
                "한글 문서".getBytes(Charset.forName("MS949")));

        mockMvc.perform(multipart("/api/documents").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("UNREADABLE_FILE"));
    }

    @Test
    void upload_없는분류나태그면_404이고_문서는저장되지않는다() throws Exception {
        mockMvc.perform(multipart("/api/documents").file(txt("a.txt", "본문")).param("categoryId", "9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));
        mockMvc.perform(multipart("/api/documents").file(txt("a.txt", "본문")).param("tagIds", "9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TAG_NOT_FOUND"));
        assertThat(documentRepository.count()).isZero();
    }

    @Test
    void upload_file파트가없으면_400_INVALID_REQUEST() throws Exception {
        mockMvc.perform(multipart("/api/documents").param("title", "제목만"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void getDetail_없는문서면_404_DOCUMENT_NOT_FOUND() throws Exception {
        mockMvc.perform(get("/api/documents/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));
    }

    private MockMultipartFile txt(String name, String content) {
        return new MockMultipartFile("file", name, MediaType.TEXT_PLAIN_VALUE, content.getBytes(StandardCharsets.UTF_8));
    }
}
