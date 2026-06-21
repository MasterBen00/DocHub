package com.developer.dochubbackend.workspace.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface WorkspaceRepository extends JpaRepository<WorkspaceEntity, UUID> {
    boolean existsBySlug(String slug);

    Optional<WorkspaceEntity> findFirstByOwnerId(UUID ownerId);
}
