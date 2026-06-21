package com.developer.dochubbackend.activity.application;

import com.developer.dochubbackend.activity.api.ActivityDtos;
import com.developer.dochubbackend.activity.infrastructure.ActivityLogEntity;
import com.developer.dochubbackend.activity.infrastructure.ActivityLogRepository;
import com.developer.dochubbackend.auth.application.AuthenticatedUser;
import com.developer.dochubbackend.workspace.application.WorkspaceService;
import com.developer.dochubbackend.workspace.domain.WorkspaceRole;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ActivityService {
    private final ActivityLogRepository activityLogs;
    private final WorkspaceService workspaceService;

    public ActivityService(ActivityLogRepository activityLogs, WorkspaceService workspaceService) {
        this.activityLogs = activityLogs;
        this.workspaceService = workspaceService;
    }

    @Transactional(readOnly = true)
    public ActivityDtos.ActivityListResponse list(AuthenticatedUser user, UUID workspaceId) {
        workspaceService.requireRole(user.id(), workspaceId, WorkspaceRole.VIEWER);
        return new ActivityDtos.ActivityListResponse(activityLogs.findTop100ByWorkspace_IdOrderByCreatedAtDesc(workspaceId).stream().map(this::toResponse).toList());
    }

    private ActivityDtos.ActivityResponse toResponse(ActivityLogEntity log) {
        return new ActivityDtos.ActivityResponse(log.getId(), log.getEntityType(), log.getEntityId(), log.getAction(), log.getMetadata(), log.getCreatedAt());
    }
}
