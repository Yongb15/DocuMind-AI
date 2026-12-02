package com.documind.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * 문서 원문 조각. 위치는 PDF면 page, TXT면 paragraph만 채운다 (D-22).
 */
@Entity
@Table(name = "chunk", uniqueConstraints = @UniqueConstraint(columnNames = {"document_id", "sequence"}))
public class Chunk {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "document_id", nullable = false)
    private Document document;

    @Column(nullable = false)
    private int sequence;

    private Integer page;

    private Integer paragraph;

    // @Lob만 쓰면 MySQL에서 tinytext(255바이트)로 생성되어 ERD의 LONGTEXT를 명시한다
    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String text;

    protected Chunk() {
    }

    Chunk(Document document, int sequence, Integer page, Integer paragraph, String text) {
        this.document = document;
        this.sequence = sequence;
        this.page = page;
        this.paragraph = paragraph;
        this.text = text;
    }

    public Long getId() {
        return id;
    }

    public Document getDocument() {
        return document;
    }

    public int getSequence() {
        return sequence;
    }

    public Integer getPage() {
        return page;
    }

    public Integer getParagraph() {
        return paragraph;
    }

    public String getText() {
        return text;
    }
}
