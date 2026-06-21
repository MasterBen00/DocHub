package com.developer.dochubbackend.notification.application;

/** Sends a push notification to a device token. No-op when push isn't configured. */
public interface PushSender {
    void send(String deviceToken, String title, String body);
}
