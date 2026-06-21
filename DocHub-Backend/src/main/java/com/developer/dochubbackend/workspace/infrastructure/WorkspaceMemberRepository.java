package com.developer.dochubbackend.workspace.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkspaceMemberRepository extends JpaRepository<WorkspaceMemberEntity, WorkspaceMemberId> {
    List<WorkspaceMemberEntity> findByIdUserId(UUID userId);

    List<WorkspaceMemberEntity> findByIdWorkspaceId(UUID workspaceId);

    Optional<WorkspaceMemberEntity> findByIdWorkspaceIdAndIdUserId(UUID workspaceId, UUID userId);
}
