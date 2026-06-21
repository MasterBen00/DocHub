package com.developer.dochubbackend.workspace.api;

import com.developer.dochubbackend.common.security.CurrentUser;
import com.developer.dochubbackend.workspace.application.WorkspaceService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/workspaces")
class WorkspaceController {
    private final WorkspaceService workspaceService;

    WorkspaceController(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @GetMapping
    WorkspaceDtos.WorkspaceListResponse list() {
        return workspaceService.list(CurrentUser.require());
    }

    @PostMapping
    WorkspaceDtos.WorkspaceResponse create(@Valid @RequestBody WorkspaceDtos.WorkspaceRequest request) {
        return workspaceService.create(CurrentUser.require(), request);
    }

    @GetMapping("/{workspaceId}/members")
    WorkspaceDtos.MemberListResponse members(@PathVariable UUID workspaceId) {
        return workspaceService.members(CurrentUser.require(), workspaceId);
    }

    @PostMapping("/{workspaceId}/members")
    WorkspaceDtos.MemberResponse invite(@PathVariable UUID workspaceId, @Valid @RequestBody WorkspaceDtos.InviteMemberRequest request) {
        return workspaceService.invite(CurrentUser.require(), workspaceId, request);
    }
}
