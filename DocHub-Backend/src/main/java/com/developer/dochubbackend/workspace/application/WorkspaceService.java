package com.developer.dochubbackend.workspace.application;

import com.developer.dochubbackend.auth.application.AuthenticatedUser;
import com.developer.dochubbackend.user.infrastructure.UserEntity;
import com.developer.dochubbackend.user.infrastructure.UserRepository;
import com.developer.dochubbackend.workspace.api.WorkspaceDtos;
import com.developer.dochubbackend.workspace.domain.WorkspaceRole;
import com.developer.dochubbackend.workspace.infrastructure.WorkspaceEntity;
import com.developer.dochubbackend.workspace.infrastructure.WorkspaceMemberEntity;
import com.developer.dochubbackend.workspace.infrastructure.WorkspaceMemberId;
import com.developer.dochubbackend.workspace.infrastructure.WorkspaceMemberRepository;
import com.developer.dochubbackend.workspace.infrastructure.WorkspaceRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class WorkspaceService {
    private final WorkspaceRepository workspaces;
    private final WorkspaceMemberRepository members;
    private final UserRepository users;

    public WorkspaceService(WorkspaceRepository workspaces, WorkspaceMemberRepository members, UserRepository users) {
        this.workspaces = workspaces;
        this.members = members;
        this.users = users;
    }

    @Transactional
    public void ensurePersonalWorkspace(UserEntity user) {
        if (workspaces.findFirstByOwnerId(user.getId()).isPresent()) {
            return;
        }
        createWorkspace(user, user.getDisplayName() == null ? "Personal Workspace" : user.getDisplayName() + "'s Workspace");
    }

    @Transactional
    public WorkspaceDtos.WorkspaceResponse create(AuthenticatedUser currentUser, WorkspaceDtos.WorkspaceRequest request) {
        UserEntity owner = users.findById(currentUser.id()).orElseThrow();
        return toResponse(createWorkspace(owner, request.name()), WorkspaceRole.OWNER);
    }

    @Transactional(readOnly = true)
    public WorkspaceDtos.WorkspaceListResponse list(AuthenticatedUser currentUser) {
        List<WorkspaceDtos.WorkspaceResponse> response = members.findByIdUserId(currentUser.id()).stream()
                .map(member -> toResponse(member.getWorkspace(), member.getRole()))
                .toList();
        return new WorkspaceDtos.WorkspaceListResponse(response);
    }

    @Transactional(readOnly = true)
    public WorkspaceDtos.MemberListResponse members(AuthenticatedUser currentUser, UUID workspaceId) {
        requireRole(currentUser.id(), workspaceId, WorkspaceRole.VIEWER);
        return new WorkspaceDtos.MemberListResponse(members.findByIdWorkspaceId(workspaceId).stream()
                .map(member -> new WorkspaceDtos.MemberResponse(member.getUser().getId(), member.getUser().getEmail(), member.getUser().getDisplayName(), member.getRole()))
                .toList());
    }

    @Transactional
    public WorkspaceDtos.MemberResponse invite(AuthenticatedUser currentUser, UUID workspaceId, WorkspaceDtos.InviteMemberRequest request) {
        requireRole(currentUser.id(), workspaceId, WorkspaceRole.ADMIN);
        WorkspaceEntity workspace = workspaces.findById(workspaceId).orElseThrow();
        UserEntity user = users.findByEmailIgnoreCase(request.email()).orElseGet(() -> {
            UserEntity created = new UserEntity();
            created.setEmail(request.email().toLowerCase(Locale.ROOT));
            created.setDisplayName(request.email().substring(0, request.email().indexOf('@')));
            return users.save(created);
        });
        WorkspaceMemberEntity member = members.findByIdWorkspaceIdAndIdUserId(workspaceId, user.getId()).orElseGet(WorkspaceMemberEntity::new);
        member.setWorkspace(workspace);
        member.setUser(user);
        member.setId(new WorkspaceMemberId(workspaceId, user.getId()));
        member.setRole(request.role());
        members.save(member);
        return new WorkspaceDtos.MemberResponse(user.getId(), user.getEmail(), user.getDisplayName(), member.getRole());
    }

    public WorkspaceRole requireRole(UUID userId, UUID workspaceId, WorkspaceRole minimumRole) {
        WorkspaceMemberEntity member = members.findByIdWorkspaceIdAndIdUserId(workspaceId, userId)
                .orElseThrow(() -> new AccessDeniedException("Workspace access denied"));
        if (rank(member.getRole()) < rank(minimumRole)) {
            throw new AccessDeniedException("Insufficient workspace permissions");
        }
        return member.getRole();
    }

    private WorkspaceEntity createWorkspace(UserEntity owner, String name) {
        WorkspaceEntity workspace = new WorkspaceEntity();
        workspace.setName(name);
        workspace.setOwner(owner);
        workspace.setSlug(uniqueSlug(name));
        WorkspaceEntity saved = workspaces.save(workspace);
        WorkspaceMemberEntity member = new WorkspaceMemberEntity();
        member.setWorkspace(saved);
        member.setUser(owner);
        member.setId(new WorkspaceMemberId(saved.getId(), owner.getId()));
        member.setRole(WorkspaceRole.OWNER);
        members.save(member);
        return saved;
    }

    private WorkspaceDtos.WorkspaceResponse toResponse(WorkspaceEntity workspace, WorkspaceRole role) {
        return new WorkspaceDtos.WorkspaceResponse(workspace.getId(), workspace.getName(), workspace.getSlug(), role, workspace.getCreatedAt());
    }

    private String uniqueSlug(String name) {
        String base = Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        if (base.isBlank()) {
            base = "workspace";
        }
        String candidate = base;
        int suffix = 2;
        while (workspaces.existsBySlug(candidate)) {
            candidate = base + "-" + suffix++;
        }
        return candidate;
    }

    private int rank(WorkspaceRole role) {
        return switch (role) {
            case VIEWER -> 1;
            case EDITOR -> 2;
            case ADMIN -> 3;
            case OWNER -> 4;
        };
    }
}
