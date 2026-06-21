package com.developer.dochubbackend.notification.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class NotificationDtos {
    private NotificationDtos() {
    }

    public record NotificationResponse(UUID id, String type, String payload, boolean read, Instant createdAt) {
    }

    public record NotificationListResponse(List<NotificationResponse> notifications) {
    }

    public record RegisterDeviceRequest(String token, String platform) {
    }
}
