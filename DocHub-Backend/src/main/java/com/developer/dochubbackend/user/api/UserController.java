package com.developer.dochubbackend.user.api;

import com.developer.dochubbackend.common.security.CurrentUser;
import com.developer.dochubbackend.user.application.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;

@RestController
@RequestMapping("/api/users")
class UserController {
    private final UserService users;

    UserController(UserService users) {
        this.users = users;
    }

    @GetMapping("/me")
    UserDtos.ProfileResponse me() {
        return users.me(CurrentUser.require());
    }

    @PutMapping("/me")
    UserDtos.ProfileResponse update(@Valid @RequestBody UserDtos.UpdateProfileRequest request) {
        return users.updateProfile(CurrentUser.require(), request);
    }

    @PostMapping("/me/avatar")
    UserDtos.ProfileResponse uploadAvatar(@RequestParam("file") MultipartFile file) {
        try {
            return users.updateAvatar(CurrentUser.require(), file.getBytes(), file.getContentType());
        } catch (IOException e) {
            throw new UncheckedIOException("Unable to read upload", e);
        }
    }
}
