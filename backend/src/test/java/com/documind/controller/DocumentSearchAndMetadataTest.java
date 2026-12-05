package com.documind.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.documind.domain.Category;
import com.documind.domain.Document;
import com.documind.domain.FileType;
import com.documind.domain.KeywordItem;
import com.documind.domain.Summary;
import com.documind.domain.Tag;
import com.documind.repository.CategoryRepository;
import com.documind.repository.DocumentRepository;
import com.documind.repository.SummaryRepository;
import com.documind.repository.TagRepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * F-04 문서 검색(조건 조합·페이지)과 분류·태그 변경. 데이터는 직접 만든 가상 문서 제목만 쓴다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DocumentSearchAndMetadataTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private DocumentRepository documentRepository;
    @Autowired
    private CategoryRepository categoryRepository;
    @Autowired
    private TagRepository tagRepository;
    @Autowired
    private SummaryRepository summaryRepository;

    private Category rule;
    private Category manual;
    private Tag library;
    private Tag loan;
    private Document libraryRule;
    private Document workManual;
    private Document safetyGuide;

    @BeforeEach
    void setUp() {
        rule = categoryRepository.save(new Category("규정"));
        manual = categoryRepository.save(new Category("매뉴얼"));
        library = tagRepository.save(new Tag("도서관"));
        loan = tagRepository.save(new Tag("대출"));

        libraryRule = saveDocument("도서관 이용 규정", rule, List.of(library, loan));
        workManual = saveDocument("유연근무 매뉴얼", manual, List.of(library));
        safetyGuide = saveDocument("시설 점검 안내", null, List.of());
        summaryRepository.save(new Summary(safetyGuide, "요약",
                List.of(new KeywordItem("안전교육", true), new KeywordItem("Fire Drill", false)), "mock"));
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void search_조건이없으면_전체를_최신업로드순으로() throws Exception {
        mockMvc.perform(get("/api/documents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].title").value(contains("시설 점검 안내", "유연근무 매뉴얼", "도서관 이용 규정")))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.items[0].hasSummary").value(true))
                .andExpect(jsonPath("$.items[1].hasSummary").value(false))
                .andExpect(jsonPath("$.items[1].category.name").value("매뉴얼"));
    }

    @Test
    void search_단독조건_제목키워드() throws Exception {
        mockMvc.perform(get("/api/documents").param("keyword", "유연근무"))
                .andExpect(jsonPath("$.items[*].title").value(contains("유연근무 매뉴얼")));
    }

    @Test
    void search_단독조건_요약키워드는_항목단위로_대소문자무시_부분일치() throws Exception {
        mockMvc.perform(get("/api/documents").param("keyword", "안전교육"))
                .andExpect(jsonPath("$.items[*].title").value(contains("시설 점검 안내")));
        mockMvc.perform(get("/api/documents").param("keyword", "fire"))
                .andExpect(jsonPath("$.items[*].title").value(contains("시설 점검 안내")));
        // JSON 필드명·값(keyword, true)은 검색 대상이 아니다
        mockMvc.perform(get("/api/documents").param("keyword", "foundInText"))
                .andExpect(jsonPath("$.items", empty()));
    }

    @Test
    void search_단독조건_분류와_태그() throws Exception {
        mockMvc.perform(get("/api/documents").param("categoryId", rule.getId().toString()))
                .andExpect(jsonPath("$.items[*].title").value(contains("도서관 이용 규정")));
        mockMvc.perform(get("/api/documents").param("tagId", library.getId().toString()))
                .andExpect(jsonPath("$.items", hasSize(2)));
    }

    @Test
    void search_분류와태그와키워드는_AND로결합한다() throws Exception {
        mockMvc.perform(get("/api/documents")
                        .param("categoryId", rule.getId().toString())
                        .param("tagId", library.getId().toString()))
                .andExpect(jsonPath("$.items[*].title").value(contains("도서관 이용 규정")));
        mockMvc.perform(get("/api/documents")
                        .param("keyword", "매뉴얼")
                        .param("tagId", library.getId().toString()))
                .andExpect(jsonPath("$.items[*].title").value(contains("유연근무 매뉴얼")));
    }

    @Test
    void search_결과가없으면_200과_빈목록() throws Exception {
        mockMvc.perform(get("/api/documents").param("keyword", "우주정거장"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", empty()))
                .andExpect(jsonPath("$.totalElements").value(0));
        mockMvc.perform(get("/api/documents")
                        .param("categoryId", manual.getId().toString())
                        .param("tagId", loan.getId().toString()))
                .andExpect(jsonPath("$.items", empty()));
    }

    @Test
    void search_특수문자는_글자그대로_검색한다() throws Exception {
        for (String keyword : List.of("%", "_", "' OR 1=1 --", "\\")) {
            mockMvc.perform(get("/api/documents").param("keyword", keyword))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items", empty()));
        }
    }

    @Test
    void search_size는_최대100으로_제한되고_잘못된page는_400() throws Exception {
        mockMvc.perform(get("/api/documents").param("size", "100000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));
        mockMvc.perform(get("/api/documents").param("size", "1").param("page", "1"))
                .andExpect(jsonPath("$.items[*].title").value(contains("유연근무 매뉴얼")))
                .andExpect(jsonPath("$.totalPages").value(3));
        mockMvc.perform(get("/api/documents").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        mockMvc.perform(get("/api/documents").param("page", "abc"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/documents").param("size", "0"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateMetadata_태그는_전체교체되고_다른문서태그는_그대로다() throws Exception {
        // when: 도서관+대출 → 대출만
        patchMetadata(libraryRule.getId(), "{\"categoryId\":" + manual.getId() + ",\"tagIds\":[" + loan.getId() + "]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category.name").value("매뉴얼"))
                .andExpect(jsonPath("$.tags[*].name").value(contains("대출")));

        // then
        entityManager.flush();
        entityManager.clear();
        assertThat(documentRepository.findById(libraryRule.getId()).orElseThrow().getTags())
                .extracting(Tag::getName).containsExactly("대출");
        assertThat(documentRepository.findById(workManual.getId()).orElseThrow().getTags())
                .extracting(Tag::getName).containsExactly("도서관");
    }

    @Test
    void updateMetadata_categoryId가_null이고_tagIds가_빈배열이면_모두해제() throws Exception {
        patchMetadata(libraryRule.getId(), "{\"categoryId\":null,\"tagIds\":[]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").doesNotExist())
                .andExpect(jsonPath("$.tags", empty()));
    }

    @Test
    void updateMetadata_없는문서_분류_태그면_404이고_기존값은_유지된다() throws Exception {
        patchMetadata(999999L, "{\"categoryId\":null,\"tagIds\":[]}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));
        patchMetadata(libraryRule.getId(), "{\"categoryId\":999999,\"tagIds\":[]}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));
        patchMetadata(libraryRule.getId(), "{\"categoryId\":null,\"tagIds\":[" + loan.getId() + ",999999]}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TAG_NOT_FOUND"));

        entityManager.clear();
        Document unchanged = documentRepository.findById(libraryRule.getId()).orElseThrow();
        assertThat(unchanged.getCategory().getName()).isEqualTo("규정");
        assertThat(unchanged.getTags()).extracting(Tag::getName).containsExactlyInAnyOrder("도서관", "대출");
    }

    @Test
    void updateMetadata_tagIds가_없으면_400() throws Exception {
        patchMetadata(libraryRule.getId(), "{\"categoryId\":null}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.message").value(
                        "태그 목록(tagIds)을 보내 주세요. 태그를 모두 지우려면 빈 배열 []을 보내면 됩니다."));
        patchMetadata(libraryRule.getId(), "{\"categoryId\":null,\"tagIds\":[null]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("태그 id에는 null을 넣을 수 없습니다."));
    }

    private Document saveDocument(String title, Category category, List<Tag> tags) {
        Document document = new Document(title, FileType.TXT, category, tags);
        document.addChunk(1, null, 1, title + " 본문");
        // 같은 시각으로 저장되면 정렬이 id에만 의존하므로 순서를 확실히 하려고 하나씩 반영한다
        Document saved = documentRepository.saveAndFlush(document);
        return saved;
    }

    private org.springframework.test.web.servlet.ResultActions patchMetadata(Long id, String body) throws Exception {
        return mockMvc.perform(patch("/api/documents/" + id + "/metadata")
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
