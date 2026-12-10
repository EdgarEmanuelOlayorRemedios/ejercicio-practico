package com.transport.order.attachment.validation;

import com.transport.order.attachment.model.AttachmentType;

public record ValidatedFile(
        AttachmentType type,
        String contentType,
        String extension,
        String originalName,
        long size
) {
}
