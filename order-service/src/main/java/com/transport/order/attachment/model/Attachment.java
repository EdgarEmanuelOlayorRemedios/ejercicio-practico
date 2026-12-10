package com.transport.order.attachment.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "attachments")
public class Attachment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "assignment_id", nullable = false, updatable = false)
    private UUID assignmentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 20)
    private AttachmentType type;

    @Column(name = "original_name", nullable = false, updatable = false, length = 255)
    private String originalName;

    @Column(name = "storage_key", nullable = false, updatable = false, length = 100)
    private String storageKey;

    @Column(name = "content_type", nullable = false, updatable = false, length = 100)
    private String contentType;

    @Column(nullable = false, updatable = false)
    private long size;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Attachment() {

    }

    private Attachment(
            UUID assignmentId,
            AttachmentType type,
            String originalName,
            String storageKey,
            String contentType,
            long size,
            Instant createdAt
    ) {
        this.assignmentId = Objects.requireNonNull(assignmentId, "La asignación es obligatoria");
        this.type = Objects.requireNonNull(type, "El tipo es obligatorio");
        this.originalName = Objects.requireNonNull(originalName, "El nombre es obligatorio");
        this.storageKey = Objects.requireNonNull(storageKey, "La clave es obligatoria");
        this.contentType = Objects.requireNonNull(contentType, "El tipo de contenido es obligatorio");
        this.size = size;
        this.createdAt = Objects.requireNonNull(createdAt, "La fecha es obligatoria");
    }

    public static Attachment create(
            UUID assignmentId,
            AttachmentType type,
            String originalName,
            String storageKey,
            String contentType,
            long size,
            Instant createdAt
    ) {
        return new Attachment(
                assignmentId, type, originalName, storageKey, contentType, size, createdAt
        );
    }

    public UUID getId() {
        return id;
    }

    public UUID getAssignmentId() {
        return assignmentId;
    }

    public AttachmentType getType() {
        return type;
    }

    public String getOriginalName() {
        return originalName;
    }

    public String getStorageKey() {
        return storageKey;
    }

    public String getContentType() {
        return contentType;
    }

    public long getSize() {
        return size;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
