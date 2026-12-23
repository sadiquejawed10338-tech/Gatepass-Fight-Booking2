package com.gatepass.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One searchable "knowledge chunk" for the chatbot: a flight or a ticket written out as plain text,
 * plus its embedding vector. userId is NULL for public flight documents and set for tickets.
 */
@Entity
@Table(name = "rag_document",
        uniqueConstraints = @UniqueConstraint(name = "uk_rag_type_ref", columnNames = {"type", "ref_id"}),
        indexes = @Index(name = "idx_rag_type_user", columnList = "type, user_id"))
@Getter @Setter @NoArgsConstructor
public class RagDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private DocType type;

    /** id of the flight or booking this document describes. */
    @Column(name = "ref_id", nullable = false)
    private Long refId;

    /** Owner of a ticket document. NULL means public (flights). */
    @Column(name = "user_id")
    private Long userId;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    /** float32 vector stored as raw bytes. NULL until the embedding job has processed this document. */
    @Column(columnDefinition = "LONGBLOB")
    private byte[] embedding;

    /** Flights stop being retrieved after departure. NULL for tickets. */
    @Column(name = "relevant_until")
    private LocalDateTime relevantUntil;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
