package com.documind.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "question")
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String text;

    // 질문 범위. NULL이면 전체 문서 대상 (D-32, 기준선 ERD에 추가한 컬럼)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id")
    private Document document;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    // 구성(Composition): 질문이 사라지면 답변도 함께 사라진다
    @OneToOne(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
    private Answer answer;

    protected Question() {
    }

    public Question(String text, Document document) {
        this.text = text;
        this.document = document;
    }

    @PrePersist
    void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    /** 답변을 질문에 연결한다. 질문을 저장하면 답변·근거도 함께 저장된다. */
    public Answer attachAnswer(String answerText, AnswerStatus status, String model) {
        this.answer = new Answer(this, answerText, status, model);
        return answer;
    }

    public Long getId() {
        return id;
    }

    public String getText() {
        return text;
    }

    public Document getDocument() {
        return document;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public Answer getAnswer() {
        return answer;
    }
}
