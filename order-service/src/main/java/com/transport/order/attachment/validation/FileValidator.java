package com.transport.order.attachment.validation;

import com.transport.order.attachment.exception.FileTooLargeException;
import com.transport.order.attachment.exception.InvalidFileException;
import com.transport.order.attachment.exception.UnsupportedFileTypeException;
import org.springframework.stereotype.Component;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Locale;

@Component
public class FileValidator {

    private static final long MAX_SIZE = DataSize.ofMegabytes(10).toBytes();
    private static final int MAX_NAME_LENGTH = 255;

    public ValidatedFile validate(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("El archivo es obligatorio y no puede estar vacío");
        }

        if (file.getSize() > MAX_SIZE) {
            throw new FileTooLargeException();
        }

        String originalName = sanitize(file.getOriginalFilename());

        FileFormat format = FileFormat.fromExtension(extensionOf(originalName))
                .filter(candidate -> candidate.matches(readHeader(file)))
                .orElseThrow(UnsupportedFileTypeException::new);

        return new ValidatedFile(
                format.type(),
                format.contentType(),
                format.storageExtension(),
                originalName,
                file.getSize()
        );
    }

    private String sanitize(String originalName) {
        String name = originalName == null ? "" : originalName;
        name = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1)
                .replaceAll("\\p{Cntrl}", "")
                .strip();

        if (name.isEmpty()) {
            throw new InvalidFileException("El nombre del archivo es obligatorio");
        }

        return name.length() <= MAX_NAME_LENGTH
                ? name
                : name.substring(name.length() - MAX_NAME_LENGTH);
    }

    private String extensionOf(String name) {
        return name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    private byte[] readHeader(MultipartFile file) {
        try (InputStream content = file.getInputStream()) {
            return content.readNBytes(FileFormat.HEADER_LENGTH);
        } catch (IOException exception) {
            throw new UncheckedIOException("No se pudo leer el archivo", exception);
        }
    }
}
