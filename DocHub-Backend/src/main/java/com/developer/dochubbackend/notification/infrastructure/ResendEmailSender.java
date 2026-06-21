package com.developer.dochubbackend.notification.infrastructure;

import com.developer.dochubbackend.notification.application.EmailSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/** Resend-backed email sender. Logs and returns when no API key is configured. */
@Component
class ResendEmailSender implements EmailSender {
    private static final Logger log = LoggerFactory.getLogger(ResendEmailSender.class);
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final String apiKey;
    private final String fromEmail;

    ResendEmailSender(@Value("${collabdoc.resend.api-key:}") String apiKey,
                      @Value("${collabdoc.resend.from-email}") String fromEmail) {
        this.apiKey = apiKey;
        this.fromEmail = fromEmail;
    }

    @Override
    public void send(String to, String subject, String html) {
        if (apiKey == null || apiKey.isBlank()) {
            log.debug("Email not configured; skipping '{}' to {}", subject, to);
            return;
        }
        String body = "{\"from\":\"%s\",\"to\":[\"%s\"],\"subject\":\"%s\",\"html\":\"%s\"}"
                .formatted(json(fromEmail), json(to), json(subject), json(html));
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.resend.com/emails"))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 300) {
                log.warn("Resend rejected notification email to {} (status {})", to, response.statusCode());
            }
        } catch (Exception e) {
            log.warn("Unable to send notification email to {}", to, e);
        }
    }

    private static String json(String value) {
        return value == null ? "" : value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
