package com.developer.dochubbackend.document.infrastructure;

import com.developer.dochubbackend.document.application.DocumentSearchPort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/** Default search implementation backed by PostgreSQL. */
@Component
class PostgresDocumentSearch implements DocumentSearchPort {
    private final DocumentRepository documents;

    PostgresDocumentSearch(DocumentRepository documents) {
        this.documents = documents;
    }

    @Override
    public List<DocumentEntity> search(UUID workspaceId, String query) {
        return documents.findByWorkspace_IdAndSearchableTextContainingIgnoreCaseOrWorkspace_IdAndTitleContainingIgnoreCase(
                workspaceId, query, workspaceId, query);
    }
}
