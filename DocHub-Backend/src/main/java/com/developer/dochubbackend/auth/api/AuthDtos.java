package com.developer.dochubbackend.auth.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AuthDtos {
    private AuthDtos() {
    }

    public record RequestMagicLinkRequest(@Email @NotBlank String email) {
    }

    public record RequestMagicLinkResponse(String message, String devMagicLink) {
    }

    public record VerifyMagicLinkRequest(@NotBlank String token) {
    }

    public record TokenResponse(String accessToken, String refreshToken, UserResponse user) {
    }

    public record RefreshTokenRequest(@NotBlank String refreshToken) {
    }

    public record UserResponse(UUID id, String email, String displayName, String avatarUrl) {
    }

    public record SessionResponse(UUID id, String deviceLabel, Instant createdAt, Instant lastSeenAt, Instant expiresAt) {
    }

    public record SessionsResponse(List<SessionResponse> sessions) {
    }
}
