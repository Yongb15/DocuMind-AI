package com.documind.repository;

import com.documind.domain.Summary;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SummaryRepository extends JpaRepository<Summary, Long> {

    Optional<Summary> findByDocumentId(Long documentId);

    /** 목록 화면의 "요약 있음" 표시용. 페이지에 나온 문서들만 한 번에 확인한다. */
    @Query("select s.document.id from Summary s where s.document.id in :documentIds")
    List<Long> findDocumentIdsWithSummary(@Param("documentIds") Collection<Long> documentIds);

    @Query("select new com.documind.repository.SummaryKeywords(s.document.id, s.keywords) from Summary s")
    List<SummaryKeywords> findAllKeywords();
}
