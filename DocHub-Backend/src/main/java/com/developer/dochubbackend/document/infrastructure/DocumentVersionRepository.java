package com.developer.dochubbackend.document.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DocumentVersionRepository extends JpaRepository<DocumentVersionEntity, UUID> {
    List<DocumentVersionEntity> findByDocument_IdOrderByVersionNumberDesc(UUID documentId);

    Optional<DocumentVersionEntity> findFirstByDocument_IdOrderByVersionNumberDesc(UUID documentId);
}
