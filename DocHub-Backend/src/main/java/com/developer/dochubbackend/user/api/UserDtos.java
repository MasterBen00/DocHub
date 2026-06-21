package com.developer.dochubbackend.user.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public final class UserDtos {
    private UserDtos() {
    }

    public record ProfileResponse(UUID id, String email, String displayName, String avatarUrl) {
    }

    public record UpdateProfileRequest(@NotBlank @Size(max = 160) String displayName) {
    }
}
