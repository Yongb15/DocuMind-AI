package com.documind.repository;

import com.documind.domain.Question;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    /**
     * 질의 이력 목록. 목록마다 상태를 보여 줘야 하므로 답변과 문서를 함께 읽어 질문별 추가 조회를 막는다.
     * documentId가 null이면 전체 이력이다.
     */
    @Query(value = "select q from Question q join fetch q.answer left join fetch q.document d"
            + " where (:documentId is null or d.id = :documentId)",
            countQuery = "select count(q) from Question q left join q.document d"
                    + " where (:documentId is null or d.id = :documentId)")
    Page<Question> findHistory(@Param("documentId") Long documentId, Pageable pageable);
}
