package com.developer.dochubbackend.document.application;

import com.developer.dochubbackend.document.infrastructure.DocumentEntity;

import java.util.List;
import java.util.UUID;

/**
 * Search strategy for documents within a workspace. The default implementation is
 * PostgreSQL full-text/ILIKE ({@code PostgresDocumentSearch}). To scale search,
 * provide an alternative implementation (e.g. OpenSearch/Elasticsearch) — index
 * documents on save and query here — and mark it {@code @Primary}. No other code
 * changes are required; {@link DocumentService} depends only on this port.
 */
public interface DocumentSearchPort {
    List<DocumentEntity> search(UUID workspaceId, String query);
}
