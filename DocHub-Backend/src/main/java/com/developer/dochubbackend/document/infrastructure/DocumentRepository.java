package com.developer.dochubbackend.document.infrastructure;

import com.developer.dochubbackend.document.domain.DocumentLifecycleStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DocumentRepository extends JpaRepository<DocumentEntity, UUID> {
    List<DocumentEntity> findByWorkspace_IdAndStatusNotOrderByUpdatedAtDesc(UUID workspaceId, DocumentLifecycleStatus status);

    List<DocumentEntity> findByWorkspace_IdAndSearchableTextContainingIgnoreCaseOrWorkspace_IdAndTitleContainingIgnoreCase(
            UUID workspaceIdForBody,
            String bodyQuery,
            UUID workspaceIdForTitle,
            String titleQuery
    );
}
