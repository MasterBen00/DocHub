package com.developer.dochubbackend.notification.application;

/** Sends transactional notification emails. No-op when email isn't configured. */
public interface EmailSender {
    void send(String to, String subject, String html);
}
