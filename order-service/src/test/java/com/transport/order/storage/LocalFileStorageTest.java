package com.transport.order.storage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LocalFileStorageTest {

    @TempDir
    private Path temporaryDirectory;

    private Path root;
    private LocalFileStorage storage;

    @BeforeEach
    void setUp() {
        root = temporaryDirectory.resolve("uploads");
        storage = new LocalFileStorage(root.toString());
    }

    @Test
    void shouldStoreContentUnderRoot() throws IOException {

        storage.store(content("original"), "a.pdf");

        assertEquals("original", Files.readString(root.resolve("a.pdf")));
    }

    @Test
    void shouldNotOverwriteExistingFile() throws IOException {

        storage.store(content("original"), "a.pdf");

        assertThrows(FileStorageException.class, () -> storage.store(content("other"), "a.pdf"));
        assertEquals("original", Files.readString(root.resolve("a.pdf")));
    }

    @Test
    void shouldRemovePartialFileWhenReadingFails() {

        InputStream failing = new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("broken");
            }
        };

        assertThrows(FileStorageException.class, () -> storage.store(failing, "a.pdf"));
        assertFalse(Files.exists(root.resolve("a.pdf")));
    }

    @Test
    void shouldDeleteStoredFile() {

        storage.store(content("original"), "a.pdf");

        storage.delete("a.pdf");

        assertFalse(Files.exists(root.resolve("a.pdf")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"../outside.pdf", "/etc/passwd", "folder/a.pdf", "..", ""})
    void shouldRejectKeysOutsideRoot(String storageKey) {

        assertThrows(IllegalArgumentException.class, () -> storage.store(content("x"), storageKey));
        assertThrows(IllegalArgumentException.class, () -> storage.delete(storageKey));
        assertFalse(Files.exists(temporaryDirectory.resolve("outside.pdf")));
    }

    private InputStream content(String value) {
        return new ByteArrayInputStream(value.getBytes(StandardCharsets.UTF_8));
    }
}
