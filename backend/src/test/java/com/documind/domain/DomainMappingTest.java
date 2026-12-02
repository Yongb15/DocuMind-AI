package com.documind.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.documind.repository.CategoryRepository;
import com.documind.repository.DocumentRepository;
import com.documind.repository.QuestionRepository;
import com.documind.repository.SummaryRepository;
import com.documind.repository.TagRepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

/** 엔티티 8개와 조인 테이블 1개가 ERD대로 저장·조회되는지 H2에서 확인한다. */
@DataJpaTest
class DomainMappingTest {

    @Autowired
    private EntityManager entityManager;
    @Autowired
    private CategoryRepository categoryRepository;
    @Autowired
    private TagRepository tagRepository;
    @Autowired
    private DocumentRepository documentRepository;
    @Autowired
    private SummaryRepository summaryRepository;
    @Autowired
    private QuestionRepository questionRepository;

    @Test
    void 문서_조각_분류_태그가_함께_저장된다() {
        // given
        Category category = categoryRepository.save(new Category("규정"));
        Tag tag = tagRepository.save(new Tag("인사"));
        Document document = new Document("휴가 규정", FileType.TXT, category, List.of(tag));
        document.addChunk(1, null, 1, "첫 문단");
        document.addChunk(2, null, 2, "둘째 문단");

        // when
        Long id = documentRepository.save(document).getId();
        entityManager.flush();
        entityManager.clear();
        Document found = documentRepository.findById(id).orElseThrow();

        // then
        assertThat(found.getCreatedAt()).isNotNull();
        assertThat(found.getCategory().getName()).isEqualTo("규정");
        assertThat(found.getTags()).extracting(Tag::getName).containsExactly("인사");
        assertThat(found.getChunks()).extracting(Chunk::getSequence).containsExactly(1, 2);
        assertThat(found.getChunks().get(0).getPage()).isNull();
        assertThat(found.getChunks().get(1).getParagraph()).isEqualTo(2);
    }

    @Test
    void 조각원문은_800자를_넘어도_잘리지않고_저장된다() {
        // given: MySQL에서 tinytext(255바이트)로 생성됐던 결함의 회귀 방지
        String longText = "가".repeat(5000);
        Document document = new Document("긴 문서", FileType.TXT, null, List.of());
        document.addChunk(1, null, 1, longText);

        // when
        Long id = documentRepository.save(document).getId();
        entityManager.flush();
        entityManager.clear();

        // then
        assertThat(documentRepository.findById(id).orElseThrow().getChunks().get(0).getText()).isEqualTo(longText);
    }

    @Test
    void 요약_키워드JSON이_객체목록으로_왕복된다() {
        // given
        Document document = documentRepository.save(new Document("출장 규정", FileType.PDF, null, List.of()));
        List<KeywordItem> keywords = List.of(new KeywordItem("출장비", true), new KeywordItem("환율", false));
        summaryRepository.save(new Summary(document, "요약문", keywords, "mock"));
        entityManager.flush();
        entityManager.clear();

        // when
        Summary found = summaryRepository.findByDocumentId(document.getId()).orElseThrow();

        // then
        assertThat(found.getKeywords()).containsExactlyElementsOf(keywords);
        assertThat(found.getModel()).isEqualTo("mock");
    }

    @Test
    void 질문을_저장하면_답변과_근거가_함께_저장된다() {
        // given
        Document document = new Document("보안 지침", FileType.TXT, null, List.of());
        document.addChunk(1, null, 1, "비밀번호는 90일마다 변경한다.");
        documentRepository.save(document);
        Chunk chunk = document.getChunks().get(0);

        Question question = new Question("비밀번호 변경 주기는?", document);
        Answer answer = question.attachAnswer("90일입니다.", AnswerStatus.VERIFIED, "mock");
        answer.addEvidence(chunk, "90일마다 변경");

        // when
        Long id = questionRepository.save(question).getId();
        entityManager.flush();
        entityManager.clear();
        Question found = questionRepository.findById(id).orElseThrow();

        // then
        assertThat(found.getDocument().getId()).isEqualTo(document.getId());
        assertThat(found.getAnswer().getStatus()).isEqualTo(AnswerStatus.VERIFIED);
        assertThat(found.getAnswer().getEvidences()).hasSize(1);
        assertThat(found.getAnswer().getEvidences().get(0).getChunk().getText()).contains("90일");
    }

    @Test
    void 전체문서_범위질문과_AI미호출답변은_NULL을_허용한다() {
        // given
        Question question = new Question("문서에 없는 질문", null);
        question.attachAnswer("문서에서 찾을 수 없습니다.", AnswerStatus.NO_EVIDENCE, null);

        // when
        Long id = questionRepository.save(question).getId();
        entityManager.flush();
        entityManager.clear();

        // then
        Question found = questionRepository.findById(id).orElseThrow();
        assertThat(found.getDocument()).isNull();
        assertThat(found.getAnswer().getModel()).isNull();
    }
}
