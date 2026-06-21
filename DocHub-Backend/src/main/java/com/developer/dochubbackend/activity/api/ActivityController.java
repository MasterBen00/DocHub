package com.developer.dochubbackend.activity.api;

import com.developer.dochubbackend.activity.application.ActivityService;
import com.developer.dochubbackend.common.security.CurrentUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/activity")
class ActivityController {
    private final ActivityService activity;

    ActivityController(ActivityService activity) {
        this.activity = activity;
    }

    @GetMapping
    ActivityDtos.ActivityListResponse list(@PathVariable UUID workspaceId) {
        return activity.list(CurrentUser.require(), workspaceId);
    }
}
