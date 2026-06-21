package com.developer.dochubbackend.notification.application;

import com.developer.dochubbackend.auth.application.AuthenticatedUser;
import com.developer.dochubbackend.notification.api.NotificationDtos;
import com.developer.dochubbackend.notification.infrastructure.DeviceTokenEntity;
import com.developer.dochubbackend.notification.infrastructure.DeviceTokenRepository;
import com.developer.dochubbackend.notification.infrastructure.NotificationEntity;
import com.developer.dochubbackend.notification.infrastructure.NotificationRepository;
import com.developer.dochubbackend.user.infrastructure.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class NotificationService {
    private final NotificationRepository notifications;
    private final DeviceTokenRepository deviceTokens;
    private final UserRepository users;

    public NotificationService(NotificationRepository notifications, DeviceTokenRepository deviceTokens, UserRepository users) {
        this.notifications = notifications;
        this.deviceTokens = deviceTokens;
        this.users = users;
    }

    /** Idempotently registers a native push device token for the current user. */
    @Transactional
    public void registerDevice(AuthenticatedUser user, String token, String platform) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Device token is required");
        }
        DeviceTokenEntity entity = deviceTokens.findByToken(token).orElseGet(DeviceTokenEntity::new);
        entity.setUser(users.findById(user.id()).orElseThrow());
        entity.setToken(token);
        entity.setPlatform(platform == null || platform.isBlank() ? "unknown" : platform);
        deviceTokens.save(entity);
    }

    @Transactional(readOnly = true)
    public NotificationDtos.NotificationListResponse list(AuthenticatedUser user) {
        return new NotificationDtos.NotificationListResponse(notifications.findTop50ByRecipient_IdOrderByCreatedAtDesc(user.id()).stream()
                .map(this::toResponse)
                .toList());
    }

    @Transactional
    public void markRead(AuthenticatedUser user, UUID notificationId) {
        NotificationEntity notification = notifications.findById(notificationId).orElseThrow();
        if (!notification.getRecipient().getId().equals(user.id())) {
            throw new IllegalArgumentException("Notification access denied");
        }
        notification.markRead();
    }

    private NotificationDtos.NotificationResponse toResponse(NotificationEntity notification) {
        return new NotificationDtos.NotificationResponse(notification.getId(), notification.getType(), notification.getPayload(), notification.getReadAt() != null, notification.getCreatedAt());
    }
}
