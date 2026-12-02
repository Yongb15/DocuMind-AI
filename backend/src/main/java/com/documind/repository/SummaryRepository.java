package com.documind.repository;

import com.documind.domain.Summary;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SummaryRepository extends JpaRepository<Summary, Long> {

    Optional<Summary> findByDocumentId(Long documentId);
}
