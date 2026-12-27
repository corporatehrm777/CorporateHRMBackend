package com.hrm.api.shared.storage;

import com.hrm.api.shared.config.HrmProperties;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/** File-system adapter; every resolved path is confined to the configured root (no traversal). */
@Component
public class LocalFileSystemDocumentStorage implements DocumentStorage {

    private final Path root;

    public LocalFileSystemDocumentStorage(HrmProperties properties) {
        this.root = Path.of(properties.storage().documentsRoot()).toAbsolutePath().normalize();
    }

    @Override
    public String store(String directory, String originalFileName, InputStream content) throws IOException {
        Path dir = confine(root.resolve(directory));
        Files.createDirectories(dir);
        Path target = confine(dir.resolve(UUID.randomUUID() + "_" + sanitize(originalFileName)));
        Files.copy(content, target, StandardCopyOption.REPLACE_EXISTING);
        return root.relativize(target).toString().replace('\\', '/');
    }

    @Override
    public Resource load(String storageKey) throws IOException {
        Path path = confine(root.resolve(storageKey));
        if (!Files.isRegularFile(path)) {
            throw new NoSuchFileException(storageKey);
        }
        return new FileSystemResource(path);
    }

    private Path confine(Path candidate) throws IOException {
        Path normalized = candidate.toAbsolutePath().normalize();
        if (!normalized.startsWith(root)) {
            throw new IOException("Storage path escapes the document root");
        }
        return normalized;
    }

    private static String sanitize(String fileName) {
        String base = fileName == null ? "document.bin" : Path.of(fileName).getFileName().toString();
        String cleaned = base.replaceAll("[^a-zA-Z0-9._-]", "_");
        return cleaned.isBlank() ? "document.bin" : cleaned;
    }
}
