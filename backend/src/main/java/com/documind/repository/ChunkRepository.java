package com.documind.repository;

import com.documind.domain.Chunk;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChunkRepository extends JpaRepository<Chunk, Long> {

    List<Chunk> findByDocumentIdOrderBySequenceAsc(Long documentId);
}
