package com.vessels.registry.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
public class PhotoStorage {

    private static final Logger log = LoggerFactory.getLogger(PhotoStorage.class);
    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp");

    private final Path root;

    public PhotoStorage(@Value("${app.photos.dir}") String dir) {
        Path path = Path.of(dir);
        if (!path.isAbsolute() && Files.isDirectory(Path.of("backend"))) {
            path = Path.of("backend").resolve(path);
        }
        this.root = path.toAbsolutePath().normalize();
        log.info("Фото судов хранятся в {}", root);
    }

    public static boolean isSupported(String contentType) {
        return contentType != null && EXTENSIONS.containsKey(contentType);
    }

    public String save(byte[] data, String contentType) {
        String name = UUID.randomUUID() + EXTENSIONS.get(contentType);
        try {
            Files.createDirectories(root);
            Files.write(root.resolve(name), data);
        } catch (IOException e) {
            throw new UncheckedIOException("Не удалось сохранить фото", e);
        }
        return name;
    }

    public Path resolve(String name) {
        Path file = root.resolve(name).normalize();
        if (!file.startsWith(root)) {
            throw new IllegalArgumentException("Недопустимый путь: " + name);
        }
        return file;
    }

    public void deleteAfterCommit(List<String> names) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            names.forEach(this::delete);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                names.forEach(PhotoStorage.this::delete);
            }
        });
    }

    public void delete(String name) {
        try {
            Files.deleteIfExists(resolve(name));
        } catch (IOException e) {
            log.warn("Не удалось удалить файл {}: {}", name, e.getMessage());
        }
    }
}
