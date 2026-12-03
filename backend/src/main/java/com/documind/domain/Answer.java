package com.documind.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "answer")
public class Answer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 질문당 답변은 최대 1개 (03 설계서 ERD: question_id UNIQUE)
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false, unique = true)
    private Question question;

    // @Lob만 쓰면 MySQL에서 tinytext(255바이트)로 생성되어 ERD의 LONGTEXT를 명시한다
    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String text;

    // Hibernate 기본값인 DB enum 타입 대신 ERD의 VARCHAR(30)을 따른다
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 30)
    private AnswerStatus status;

    // AI를 호출하지 않은 NO_EVIDENCE는 모델이 없으므로 NULL 허용
    @Column(length = 100)
    private String model;

    @OneToMany(mappedBy = "answer", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AnswerEvidence> evidences = new ArrayList<>();

    protected Answer() {
    }

    Answer(Question question, String text, AnswerStatus status, String model) {
        this.question = question;
        this.text = text;
        this.status = status;
        this.model = model;
    }

    public void addEvidence(Chunk chunk, String quote) {
        evidences.add(new AnswerEvidence(this, chunk, quote));
    }

    public Long getId() {
        return id;
    }

    public Question getQuestion() {
        return question;
    }

    public String getText() {
        return text;
    }

    public AnswerStatus getStatus() {
        return status;
    }

    public String getModel() {
        return model;
    }

    public List<AnswerEvidence> getEvidences() {
        return Collections.unmodifiableList(evidences);
    }
}
