package com.gatepass.repository;

import com.gatepass.entity.DocType;
import com.gatepass.entity.RagDocument;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface RagDocumentRepository extends JpaRepository<RagDocument, Long> {

    Optional<RagDocument> findByTypeAndRefId(DocType type, Long refId);

    /** Public pool: flights that have not departed yet. */
    List<RagDocument> findByTypeAndRelevantUntilAfter(DocType type, LocalDateTime now);

    /** Private pool: ONLY the given user's tickets. This is the single query that feeds tickets to the chatbot. */
    List<RagDocument> findByTypeAndUserIdOrderByUpdatedAtDesc(DocType type, Long userId);

    List<RagDocument> findByEmbeddingIsNull(Pageable pageable);

    /** Writes only the vector, so it can never overwrite fresher text saved by a booking in the meantime. */
    @Transactional
    @Modifying
    @Query("update RagDocument d set d.embedding = :embedding where d.id = :id")
    int updateEmbedding(@Param("id") Long id, @Param("embedding") byte[] embedding);
}
