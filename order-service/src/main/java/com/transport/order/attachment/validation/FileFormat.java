package com.transport.order.attachment.validation;

import com.transport.order.attachment.model.AttachmentType;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

enum FileFormat {

    PDF(
            AttachmentType.DOCUMENT,
            "application/pdf",
            Set.of("pdf"),
            new byte[]{0x25, 0x50, 0x44, 0x46, 0x2D}
    ),
    PNG(
            AttachmentType.IMAGE,
            "image/png",
            Set.of("png"),
            new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A}
    ),
    JPEG(
            AttachmentType.IMAGE,
            "image/jpeg",
            Set.of("jpg", "jpeg"),
            new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}
    );

    static final int HEADER_LENGTH = 8;

    private final AttachmentType type;
    private final String contentType;
    private final Set<String> extensions;
    private final byte[] signature;

    FileFormat(
            AttachmentType type,
            String contentType,
            Set<String> extensions,
            byte[] signature
    ) {
        this.type = type;
        this.contentType = contentType;
        this.extensions = extensions;
        this.signature = signature;
    }

    static Optional<FileFormat> fromExtension(String extension) {
        return Arrays.stream(values())
                .filter(format -> format.extensions.contains(extension))
                .findFirst();
    }

    boolean matches(byte[] header) {
        return header.length >= signature.length
                && Arrays.equals(header, 0, signature.length, signature, 0, signature.length);
    }

    AttachmentType type() {
        return type;
    }

    String contentType() {
        return contentType;
    }

    String storageExtension() {
        return this == JPEG ? "jpg" : name().toLowerCase(Locale.ROOT);
    }
}
