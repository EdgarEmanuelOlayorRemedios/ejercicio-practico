package com.transport.order.attachment.validation;

import com.transport.order.attachment.exception.FileTooLargeException;
import com.transport.order.attachment.exception.InvalidFileException;
import com.transport.order.attachment.exception.UnsupportedFileTypeException;
import com.transport.order.attachment.model.AttachmentType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockMultipartFile;

import java.util.Arrays;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FileValidatorTest {

    private static final String PDF = "255044462D312E37";
    private static final int MAX_SIZE = 10 * 1024 * 1024;

    private final FileValidator validator = new FileValidator();

    @ParameterizedTest
    @CsvSource({
            "file.pdf,  255044462D312E37,   DOCUMENT, application/pdf, pdf",
            "file.png,  89504E470D0A1A0A00, IMAGE,    image/png,       png",
            "file.jpg,  FFD8FFE000,         IMAGE,    image/jpeg,      jpg",
            "FILE.JPEG, FFD8FFE000,         IMAGE,    image/jpeg,      jpg"
    })
    void shouldAcceptSupportedFormats(
            String name,
            String hex,
            AttachmentType type,
            String contentType,
            String extension
    ) {

        ValidatedFile result = validator.validate(file(name, bytes(hex)));

        assertEquals(type, result.type());
        assertEquals(contentType, result.contentType());
        assertEquals(extension, result.extension());
        assertEquals(name, result.originalName());
    }

    @ParameterizedTest
    @CsvSource({
            "program.pdf, 4D5A900003000000",
            "image.pdf,   89504E470D0A1A0A",
            "short.png,   89504E47",
            "notes.txt,   255044462D312E37",
            "noextension, 255044462D312E37"
    })
    void shouldRejectUnsupportedOrMismatchedContent(String name, String hex) {

        assertThrows(UnsupportedFileTypeException.class, () -> validator.validate(file(name, bytes(hex))));
    }

    @Test
    void shouldRejectEmptyFile() {

        assertThrows(InvalidFileException.class, () -> validator.validate(file("a.pdf", new byte[0])));
    }

    @Test
    void shouldRejectMissingName() {

        assertThrows(InvalidFileException.class, () -> validator.validate(file("", bytes(PDF))));
    }

    @Test
    void shouldAcceptFileAtSizeLimit() {

        ValidatedFile result = validator.validate(file("a.pdf", pdfOfSize(MAX_SIZE)));

        assertEquals(MAX_SIZE, result.size());
    }

    @Test
    void shouldRejectFileOverSizeLimit() {

        assertThrows(
                FileTooLargeException.class,
                () -> validator.validate(file("a.pdf", pdfOfSize(MAX_SIZE + 1)))
        );
    }

    @Test
    void shouldRemoveDirectoriesAndControlCharactersFromName() {

        ValidatedFile result = validator.validate(file("..\\..//tmp/in\nvoice.pdf", bytes(PDF)));

        assertEquals("invoice.pdf", result.originalName());
    }

    @Test
    void shouldTruncateLongNameKeepingExtension() {

        ValidatedFile result = validator.validate(file("a".repeat(300) + ".pdf", bytes(PDF)));

        assertEquals(255, result.originalName().length());
        assertEquals("pdf", result.extension());
    }

    private MockMultipartFile file(String name, byte[] content) {
        return new MockMultipartFile("file", name, "text/plain", content);
    }

    private byte[] bytes(String hex) {
        return HexFormat.of().parseHex(hex);
    }

    private byte[] pdfOfSize(int size) {
        return Arrays.copyOf(bytes(PDF), size);
    }
}
