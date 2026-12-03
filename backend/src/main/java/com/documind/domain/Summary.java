package com.documind.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "summary")
public class Summary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 문서당 요약은 최대 1개 (03 설계서 ERD: document_id UNIQUE)
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "document_id", nullable = false, unique = true)
    private Document document;

    // @Lob만 쓰면 MySQL에서 tinytext(255바이트)로 생성되어 ERD의 LONGTEXT를 명시한다
    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String text;

    // 문자열로 직접 다루면 H2와 MySQL의 JSON 처리 차이가 생겨 Hibernate JSON 매핑을 쓴다 (CODE_REPORT D-3)
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "keywords_json", nullable = false)
    private List<KeywordItem> keywords = new ArrayList<>();

    @Column(nullable = false, length = 100)
    private String model;

    protected Summary() {
    }

    public Summary(Document document, String text, List<KeywordItem> keywords, String model) {
        this.document = document;
        overwrite(text, keywords, model);
    }

    /** 재생성 시 기존 행을 덮어쓴다 (D-40). */
    public void overwrite(String text, List<KeywordItem> keywords, String model) {
        this.text = text;
        this.keywords = new ArrayList<>(keywords);
        this.model = model;
    }

    public Long getId() {
        return id;
    }

    public Document getDocument() {
        return document;
    }

    public String getText() {
        return text;
    }

    public List<KeywordItem> getKeywords() {
        return List.copyOf(keywords);
    }

    public String getModel() {
        return model;
    }
}
