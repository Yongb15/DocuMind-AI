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
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "document")
public class Document {

    public static final int MAX_TITLE_LENGTH = 255;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 분류 미지정 허용 (03 설계서 ERD)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(nullable = false, length = MAX_TITLE_LENGTH)
    private String title;

    // Hibernate 기본값인 DB enum 타입 대신 ERD의 VARCHAR(10)을 따른다
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "file_type", nullable = false, length = 10)
    private FileType fileType;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    // 구성(Composition): 문서가 사라지면 조각도 함께 사라진다 (04 클래스 다이어그램)
    @OneToMany(mappedBy = "document", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sequence ASC")
    private List<Chunk> chunks = new ArrayList<>();

    // 집합(Aggregation): 태그는 문서와 독립적으로 존재하므로 cascade 하지 않는다
    @ManyToMany
    @JoinTable(
            name = "document_tag",
            joinColumns = @JoinColumn(name = "document_id"),
            inverseJoinColumns = @JoinColumn(name = "tag_id"))
    private Set<Tag> tags = new LinkedHashSet<>();

    protected Document() {
    }

    public Document(String title, FileType fileType, Category category, Collection<Tag> tags) {
        this.title = title;
        this.fileType = fileType;
        this.category = category;
        changeTags(tags);
    }

    @PrePersist
    void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public void addChunk(int sequence, Integer page, Integer paragraph, String text) {
        chunks.add(new Chunk(this, sequence, page, paragraph, text));
    }

    public void changeCategory(Category category) {
        this.category = category;
    }

    public void changeTags(Collection<Tag> newTags) {
        tags.clear();
        if (newTags != null) {
            tags.addAll(newTags);
        }
    }

    public Long getId() {
        return id;
    }

    public Category getCategory() {
        return category;
    }

    public String getTitle() {
        return title;
    }

    public FileType getFileType() {
        return fileType;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public List<Chunk> getChunks() {
        return Collections.unmodifiableList(chunks);
    }

    public Set<Tag> getTags() {
        return Collections.unmodifiableSet(tags);
    }
}
