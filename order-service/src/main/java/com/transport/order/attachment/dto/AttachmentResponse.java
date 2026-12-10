package com.transport.order.attachment.dto;

import com.transport.order.attachment.model.AttachmentType;

import java.time.Instant;
import java.util.UUID;

public record AttachmentResponse(
        UUID id,
        UUID assignmentId,
        AttachmentType type,
        String originalName,
        String contentType,
        long size,
        Instant createdAt
) {
}
