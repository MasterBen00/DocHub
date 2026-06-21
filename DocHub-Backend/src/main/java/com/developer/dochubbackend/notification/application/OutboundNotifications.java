package com.developer.dochubbackend.notification.application;

import com.developer.dochubbackend.notification.infrastructure.DeviceTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Fans an in-app notification out to external channels (email + push), best-effort
 * and asynchronously so it never blocks the originating request. Each channel
 * no-ops when it isn't configured (no Resend key / no FCM key).
 */
@Service
public class OutboundNotifications {
    private final EmailSender email;
    private final PushSender push;
    private final DeviceTokenRepository deviceTokens;
    private final String appUrl;

    public OutboundNotifications(EmailSender email, PushSender push, DeviceTokenRepository deviceTokens,
                                 @Value("${collabdoc.app-url}") String appUrl) {
        this.email = email;
        this.push = push;
        this.deviceTokens = deviceTokens;
        this.appUrl = appUrl;
    }

    @Async
    public void dispatch(UUID recipientId, String recipientEmail, String type, String documentId) {
        String title = titleFor(type);
        String body = "Open DocHub to see what's new.";
        String html = "<p>" + title + "</p><p><a href=\"" + appUrl + "/documents/" + documentId + "\">View in DocHub</a></p>";

        if (recipientEmail != null && !recipientEmail.isBlank()) {
            email.send(recipientEmail, "DocHub: " + title, html);
        }
        deviceTokens.findByUser_Id(recipientId).forEach(device -> push.send(device.getToken(), "DocHub", title));
    }

    private String titleFor(String type) {
        return switch (type) {
            case "COMMENT_ADDED" -> "New comment on a document you collaborate on";
            case "DOCUMENT_UPDATED" -> "A document was updated";
            default -> "New activity in your workspace";
        };
    }
}
