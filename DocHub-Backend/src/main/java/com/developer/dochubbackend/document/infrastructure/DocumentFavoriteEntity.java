package com.developer.dochubbackend.document.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "document_favorites")
public class DocumentFavoriteEntity {
    @EmbeddedId
    private DocumentFavoriteId id;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected DocumentFavoriteEntity() {
    }

    public DocumentFavoriteEntity(DocumentFavoriteId id) {
        this.id = id;
    }
}
