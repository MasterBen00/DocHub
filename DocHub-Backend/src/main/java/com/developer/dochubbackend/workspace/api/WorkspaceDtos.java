package com.developer.dochubbackend.workspace.api;

import com.developer.dochubbackend.workspace.domain.WorkspaceRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class WorkspaceDtos {
    private WorkspaceDtos() {
    }

    public record WorkspaceRequest(@NotBlank String name) {
    }

    public record InviteMemberRequest(@Email @NotBlank String email, @NotNull WorkspaceRole role) {
    }

    public record UpdateRoleRequest(@NotNull WorkspaceRole role) {
    }

    public record WorkspaceResponse(UUID id, String name, String slug, WorkspaceRole role, Instant createdAt) {
    }

    public record MemberResponse(UUID userId, String email, String displayName, WorkspaceRole role) {
    }

    public record WorkspaceListResponse(List<WorkspaceResponse> workspaces) {
    }

    public record MemberListResponse(List<MemberResponse> members) {
    }
}
