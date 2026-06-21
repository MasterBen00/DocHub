package com.developer.dochubbackend.auth.application;

import java.util.UUID;

public record AuthenticatedUser(UUID id, String email) {
}
