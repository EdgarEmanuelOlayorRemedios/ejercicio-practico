package com.transport.order.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class LocalFileStorage implements FileStorage {

    private final Path root;

    public LocalFileStorage(@Value("${app.storage.location}") String location) {
        this.root = Path.of(location).toAbsolutePath().normalize();
    }

    @Override
    public void store(InputStream content, String storageKey) {
        Path target = resolve(storageKey);

        try {
            Files.createDirectories(root);
            Files.copy(content, target);
        } catch (FileAlreadyExistsException exception) {
            throw new FileStorageException("El archivo ya existe en el almacenamiento", exception);
        } catch (IOException exception) {
            delete(storageKey);
            throw new FileStorageException("No se pudo guardar el archivo", exception);
        }
    }

    @Override
    public void delete(String storageKey) {
        Path target = resolve(storageKey);

        try {
            Files.deleteIfExists(target);
        } catch (IOException exception) {
            throw new FileStorageException("No se pudo eliminar el archivo", exception);
        }
    }

    private Path resolve(String storageKey) {
        Path target = root.resolve(storageKey).normalize();

        if (!root.equals(target.getParent())) {
            throw new IllegalArgumentException("La clave de almacenamiento no es válida");
        }

        return target;
    }
}
