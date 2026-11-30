package com.vessels.registry.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import org.springframework.web.multipart.MultipartFile;

public record UploadedImage(byte[] data, String contentType, String originalName) {

    public static UploadedImage from(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new RuleViolationException("file", "Выберите файл");
        }
        String contentType = file.getContentType();
        if (!PhotoStorage.isSupported(contentType)) {
            throw new RuleViolationException("file", "Поддерживаются только JPEG, PNG и WebP");
        }
        try {
            return new UploadedImage(file.getBytes(), contentType, shorten(file.getOriginalFilename()));
        } catch (IOException e) {
            throw new UncheckedIOException("Не удалось прочитать файл", e);
        }
    }

    public String filename() {
        return originalName == null ? "photo" : originalName;
    }

    private static String shorten(String name) {
        if (name == null) {
            return null;
        }
        return name.length() <= 255 ? name : name.substring(name.length() - 255);
    }
}
