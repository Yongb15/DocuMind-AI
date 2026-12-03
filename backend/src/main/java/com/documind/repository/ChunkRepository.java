package com.documind.repository;

import com.documind.domain.Chunk;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ChunkRepository extends JpaRepository<Chunk, Long> {

    List<Chunk> findByDocumentIdOrderBySequenceAsc(Long documentId);

    /**
     * Q&A 근거 후보. 근거 카드에 문서 제목을 보여 줘야 하는데 AI 호출은 트랜잭션 밖에서 하므로
     * 문서를 함께 읽어 둔다.
     */
    @Query("select c from Chunk c join fetch c.document")
    List<Chunk> findAllWithDocument();

    @Query("select c from Chunk c join fetch c.document d where d.id = :documentId")
    List<Chunk> findAllWithDocumentByDocumentId(@Param("documentId") Long documentId);
}
