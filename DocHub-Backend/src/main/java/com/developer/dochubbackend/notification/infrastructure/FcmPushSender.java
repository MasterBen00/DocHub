package com.developer.dochubbackend.notification.infrastructure;

import com.developer.dochubbackend.notification.application.PushSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * Firebase Cloud Messaging push sender (legacy HTTP API). No-op unless
 * {@code COLLABDOC_FCM_SERVER_KEY} is configured. Used by native clients
 * (the Flutter app registers its FCM device token via /api/notifications/devices).
 */
@Component
class FcmPushSender implements PushSender {
    private static final Logger log = LoggerFactory.getLogger(FcmPushSender.class);
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final String serverKey;

    FcmPushSender(@Value("${collabdoc.push.fcm-server-key:}") String serverKey) {
        this.serverKey = serverKey;
    }

    @Override
    public void send(String deviceToken, String title, String body) {
        if (serverKey == null || serverKey.isBlank()) {
            log.debug("Push not configured; skipping '{}' to device", title);
            return;
        }
        String payload = "{\"to\":\"%s\",\"notification\":{\"title\":\"%s\",\"body\":\"%s\"}}"
                .formatted(json(deviceToken), json(title), json(body));
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create("https://fcm.googleapis.com/fcm/send"))
                    .header("Authorization", "key=" + serverKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 300) {
                log.warn("FCM rejected push (status {})", response.statusCode());
            }
        } catch (Exception e) {
            log.warn("Unable to send push notification", e);
        }
    }

    private static String json(String value) {
        return value == null ? "" : value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
