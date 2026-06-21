package com.developer.dochubbackend.common.storage;

import java.util.Optional;

/**
 * Stores small binary assets (avatars, document images) and serves them back by
 * key. The default implementation is local disk ({@link LocalFileStorage}); swap
 * in an S3/GCS-backed implementation for multi-node or cloud deployments.
 */
public interface FileStorage {

    /** Persists the bytes and returns a public URL path (e.g. {@code /api/files/<key>}). */
    String store(byte[] data, String contentType);

    Optional<StoredObject> load(String key);

    record StoredObject(byte[] data, String contentType) {
    }
}
