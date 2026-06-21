package com.developer.dochubbackend.notification.api;

import com.developer.dochubbackend.common.security.CurrentUser;
import com.developer.dochubbackend.notification.application.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
class NotificationController {
    private final NotificationService notifications;

    NotificationController(NotificationService notifications) {
        this.notifications = notifications;
    }

    @GetMapping
    NotificationDtos.NotificationListResponse list() {
        return notifications.list(CurrentUser.require());
    }

    @PostMapping("/{notificationId}/read")
    ResponseEntity<Void> markRead(@PathVariable UUID notificationId) {
        notifications.markRead(CurrentUser.require(), notificationId);
        return ResponseEntity.noContent().build();
    }

    /** Native clients (Flutter/FCM) register their device token for push. */
    @PostMapping("/devices")
    ResponseEntity<Void> registerDevice(@RequestBody NotificationDtos.RegisterDeviceRequest request) {
        notifications.registerDevice(CurrentUser.require(), request.token(), request.platform());
        return ResponseEntity.noContent().build();
    }
}
