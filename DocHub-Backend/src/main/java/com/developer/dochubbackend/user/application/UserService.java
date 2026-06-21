package com.developer.dochubbackend.user.application;

import com.developer.dochubbackend.auth.application.AuthenticatedUser;
import com.developer.dochubbackend.common.storage.FileStorage;
import com.developer.dochubbackend.user.api.UserDtos;
import com.developer.dochubbackend.user.infrastructure.UserEntity;
import com.developer.dochubbackend.user.infrastructure.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.Set;

@Service
public class UserService {
    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of("image/png", "image/jpeg", "image/gif", "image/webp");
    private static final long MAX_AVATAR_BYTES = 2 * 1024 * 1024; // 2 MB

    private final UserRepository users;
    private final FileStorage storage;

    public UserService(UserRepository users, FileStorage storage) {
        this.users = users;
        this.storage = storage;
    }

    @Transactional(readOnly = true)
    public UserDtos.ProfileResponse me(AuthenticatedUser currentUser) {
        return toProfile(load(currentUser));
    }

    @Transactional
    public UserDtos.ProfileResponse updateProfile(AuthenticatedUser currentUser, UserDtos.UpdateProfileRequest request) {
        UserEntity user = load(currentUser);
        user.setDisplayName(request.displayName().trim());
        user.markUpdated();
        return toProfile(user);
    }

    @Transactional
    public UserDtos.ProfileResponse updateAvatar(AuthenticatedUser currentUser, byte[] data, String contentType) {
        if (data == null || data.length == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Empty file");
        }
        if (data.length > MAX_AVATAR_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Avatar must be 2 MB or smaller");
        }
        if (contentType == null || !ALLOWED_IMAGE_TYPES.contains(contentType.toLowerCase())) {
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Avatar must be a PNG, JPEG, GIF, or WebP image");
        }
        UserEntity user = load(currentUser);
        user.setAvatarUrl(storage.store(data, contentType));
        user.markUpdated();
        return toProfile(user);
    }

    private UserEntity load(AuthenticatedUser currentUser) {
        return users.findById(currentUser.id())
                .orElseThrow(() -> new AccessDeniedException("Unknown user"));
    }

    private UserDtos.ProfileResponse toProfile(UserEntity user) {
        return new UserDtos.ProfileResponse(user.getId(), user.getEmail(), user.getDisplayName(), user.getAvatarUrl());
    }
}
