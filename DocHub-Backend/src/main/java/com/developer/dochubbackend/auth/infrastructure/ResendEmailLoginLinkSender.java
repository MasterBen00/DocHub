package com.developer.dochubbackend.auth.infrastructure;

import com.developer.dochubbackend.auth.application.EmailLoginLinkSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

@Component
class ResendEmailLoginLinkSender implements EmailLoginLinkSender {
    private static final Logger log = LoggerFactory.getLogger(ResendEmailLoginLinkSender.class);
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final String apiKey;
    private final String fromEmail;

    ResendEmailLoginLinkSender(@Value("${collabdoc.resend.api-key:}") String apiKey, @Value("${collabdoc.resend.from-email}") String fromEmail) {
        this.apiKey = apiKey;
        this.fromEmail = fromEmail;
    }

    @Override
    public boolean sendLoginLink(String email, String loginLink) {
        if (apiKey == null || apiKey.isBlank()) {
            log.info("Resend is not configured. Development login link for {}: {}", email, loginLink);
            return false;
        }
        String body = """
                {"from":"%s","to":["%s"],"subject":"Your CollabDoc login link","html":"<p>Use this secure link to sign in:</p><p><a href='%s'>Sign in to CollabDoc</a></p><p>This link expires soon and can only be used once.</p>"}
                """.formatted(json(fromEmail), json(email), json(loginLink));
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.resend.com/emails"))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return true;
            }
            log.warn("Resend rejected login email for {} with status {}", email, response.statusCode());
            return false;
        } catch (Exception exception) {
            log.warn("Unable to send login email to {}", email, exception);
            return false;
        }
    }

    private static String json(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
