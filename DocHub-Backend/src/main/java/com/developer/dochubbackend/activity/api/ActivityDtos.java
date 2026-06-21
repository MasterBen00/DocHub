package com.developer.dochubbackend.activity.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class ActivityDtos {
    private ActivityDtos() {
    }

    public record ActivityResponse(UUID id, String entityType, UUID entityId, String action, String metadata, Instant createdAt) {
    }

    public record ActivityListResponse(List<ActivityResponse> activities) {
    }
}
