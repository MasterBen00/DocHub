package com.developer.dochubbackend.common.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;

/**
 * Stores assets on local disk under a configured directory. Each object is a
 * UUID-keyed file plus a sidecar {@code .type} file holding its content type.
 * Keys are unguessable UUIDs, so served files are effectively capability-URLs.
 */
@Component
class LocalFileStorage implements FileStorage {
    private final Path root;

    LocalFileStorage(@Value("${collabdoc.storage.local-dir:./data/uploads}") String dir) {
        this.root = Path.of(dir);
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new UncheckedIOException("Unable to create storage directory " + root, e);
        }
    }

    @Override
    public String store(byte[] data, String contentType) {
        String key = UUID.randomUUID().toString().replace("-", "");
        try {
            Files.write(root.resolve(key), data);
            Files.writeString(root.resolve(key + ".type"), contentType == null ? "application/octet-stream" : contentType);
        } catch (IOException e) {
            throw new UncheckedIOException("Unable to store file", e);
        }
        return "/api/files/" + key;
    }

    @Override
    public Optional<StoredObject> load(String key) {
        // Defend against path traversal: keys are hex UUIDs only.
        if (key == null || !key.matches("[a-f0-9]{32}")) {
            return Optional.empty();
        }
        Path file = root.resolve(key);
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        try {
            byte[] data = Files.readAllBytes(file);
            Path typeFile = root.resolve(key + ".type");
            String contentType = Files.exists(typeFile) ? Files.readString(typeFile) : "application/octet-stream";
            return Optional.of(new StoredObject(data, contentType));
        } catch (IOException e) {
            throw new UncheckedIOException("Unable to read file " + key, e);
        }
    }
}
