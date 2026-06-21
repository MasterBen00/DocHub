package com.developer.dochubbackend.document.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentFavoriteRepository extends JpaRepository<DocumentFavoriteEntity, DocumentFavoriteId> {
}
