package com.developer.dochubbackend.document.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Embeddable
public class DocumentFavoriteId implements Serializable {
    @Column(name = "document_id")
    private UUID documentId;

    @Column(name = "user_id")
    private UUID userId;

    protected DocumentFavoriteId() {
    }

    public DocumentFavoriteId(UUID documentId, UUID userId) {
        this.documentId = documentId;
        this.userId = userId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof DocumentFavoriteId that)) {
            return false;
        }
        return Objects.equals(documentId, that.documentId) && Objects.equals(userId, that.userId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(documentId, userId);
    }
}
