package com.developer.dochubbackend.document.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FolderRepository extends JpaRepository<FolderEntity, UUID> {
    List<FolderEntity> findByWorkspace_Id(UUID workspaceId);
}
