package com.developer.dochubbackend.auth.application;

import com.developer.dochubbackend.auth.api.AuthDtos;
import com.developer.dochubbackend.auth.infrastructure.AuthSessionEntity;
import com.developer.dochubbackend.auth.infrastructure.AuthSessionRepository;
import com.developer.dochubbackend.auth.infrastructure.LoginAuditEventEntity;
import com.developer.dochubbackend.auth.infrastructure.LoginAuditEventRepository;
import com.developer.dochubbackend.auth.infrastructure.MagicLinkEntity;
import com.developer.dochubbackend.auth.infrastructure.MagicLinkRepository;
import com.developer.dochubbackend.user.infrastructure.UserEntity;
import com.developer.dochubbackend.user.infrastructure.UserRepository;
import com.developer.dochubbackend.workspace.application.WorkspaceService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
public class AuthService {
    private final UserRepository users;
    private final MagicLinkRepository magicLinks;
    private final AuthSessionRepository sessions;
    private final LoginAuditEventRepository auditEvents;
    private final TokenService tokens;
    private final EmailLoginLinkSender emailSender;
    private final StringRedisTemplate redis;
    private final WorkspaceService workspaceService;
    private final String appUrl;
    private final long magicLinkMinutes;
    private final long accessMinutes;
    private final long refreshDays;

    public AuthService(
            UserRepository users,
            MagicLinkRepository magicLinks,
            AuthSessionRepository sessions,
            LoginAuditEventRepository auditEvents,
            TokenService tokens,
            EmailLoginLinkSender emailSender,
            StringRedisTemplate redis,
            WorkspaceService workspaceService,
            @Value("${collabdoc.app-url}") String appUrl,
            @Value("${collabdoc.auth.magic-link-expiration-minutes}") long magicLinkMinutes,
            @Value("${collabdoc.auth.access-token-expiration-minutes}") long accessMinutes,
            @Value("${collabdoc.auth.refresh-token-expiration-days}") long refreshDays
    ) {
        this.users = users;
        this.magicLinks = magicLinks;
        this.sessions = sessions;
        this.auditEvents = auditEvents;
        this.tokens = tokens;
        this.emailSender = emailSender;
        this.redis = redis;
        this.workspaceService = workspaceService;
        this.appUrl = appUrl;
        this.magicLinkMinutes = magicLinkMinutes;
        this.accessMinutes = accessMinutes;
        this.refreshDays = refreshDays;
    }

    @Transactional
    public AuthDtos.RequestMagicLinkResponse requestMagicLink(String email, String userAgent) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        enforceRateLimit(normalizedEmail);
        String rawToken = tokens.randomToken();
        String link = appUrl + "/login/verify?token=" + rawToken;
        MagicLinkEntity magicLink = new MagicLinkEntity();
        magicLink.setEmail(normalizedEmail);
        magicLink.setUser(users.findByEmailIgnoreCase(normalizedEmail).orElse(null));
        magicLink.setTokenHash(tokens.sha256(rawToken));
        magicLink.setExpiresAt(Instant.now().plus(Duration.ofMinutes(magicLinkMinutes)));
        magicLink.setUserAgent(userAgent);
        magicLinks.save(magicLink);
        audit(normalizedEmail, magicLink.getUser(), "REQUESTED", null, userAgent);
        boolean sent = emailSender.sendLoginLink(normalizedEmail, link);
        return new AuthDtos.RequestMagicLinkResponse("Check your email for a secure login link.", sent ? null : link);
    }

    @Transactional
    public AuthDtos.TokenResponse verifyMagicLink(String rawToken, String userAgent) {
        MagicLinkEntity magicLink = magicLinks.findByTokenHash(tokens.sha256(rawToken))
                .orElseThrow(() -> new IllegalArgumentException("Invalid magic link"));
        if (magicLink.getConsumedAt() != null) {
            audit(magicLink.getEmail(), magicLink.getUser(), "REJECTED", "Token already used", userAgent);
            throw new IllegalArgumentException("Magic link already used");
        }
        if (magicLink.getExpiresAt().isBefore(Instant.now())) {
            audit(magicLink.getEmail(), magicLink.getUser(), "REJECTED", "Token expired", userAgent);
            throw new IllegalArgumentException("Magic link expired");
        }
        UserEntity user = users.findByEmailIgnoreCase(magicLink.getEmail()).orElseGet(() -> createUser(magicLink.getEmail()));
        magicLink.setUser(user);
        magicLink.consume();
        audit(user.getEmail(), user, "AUTHENTICATED", null, userAgent);
        workspaceService.ensurePersonalWorkspace(user);
        return issueTokens(user, userAgent);
    }

    @Transactional
    public AuthDtos.TokenResponse refresh(String refreshToken, String userAgent) {
        AuthSessionEntity session = sessions.findByRefreshTokenHash(tokens.sha256(refreshToken))
                .orElseThrow(() -> new IllegalArgumentException("Invalid refresh token"));
        if (session.getRevokedAt() != null || session.getExpiresAt().isBefore(Instant.now()) || session.getUser().isDisabled()) {
            throw new IllegalArgumentException("Refresh token is no longer active");
        }
        session.touch();
        session.setUserAgent(userAgent);
        return new AuthDtos.TokenResponse(
                tokens.createAccessToken(session.getUser().getId(), session.getUser().getEmail(), Instant.now().plus(Duration.ofMinutes(accessMinutes))),
                refreshToken,
                toUserResponse(session.getUser())
        );
    }

    @Transactional(readOnly = true)
    public AuthDtos.SessionsResponse activeSessions(AuthenticatedUser currentUser) {
        List<AuthDtos.SessionResponse> response = sessions.findByUserIdAndRevokedAtIsNullAndExpiresAtAfter(currentUser.id(), Instant.now()).stream()
                .map(session -> new AuthDtos.SessionResponse(session.getId(), session.getDeviceLabel(), session.getCreatedAt(), session.getLastSeenAt(), session.getExpiresAt()))
                .toList();
        return new AuthDtos.SessionsResponse(response);
    }

    @Transactional
    public void logout(String refreshToken) {
        sessions.findByRefreshTokenHash(tokens.sha256(refreshToken)).ifPresent(AuthSessionEntity::revoke);
    }

    @Transactional
    public void logoutAll(AuthenticatedUser currentUser) {
        sessions.findByUserIdAndRevokedAtIsNullAndExpiresAtAfter(currentUser.id(), Instant.now()).forEach(AuthSessionEntity::revoke);
    }

    private UserEntity createUser(String email) {
        UserEntity user = new UserEntity();
        user.setEmail(email);
        user.setDisplayName(email.substring(0, email.indexOf('@')));
        return users.save(user);
    }

    private AuthDtos.TokenResponse issueTokens(UserEntity user, String userAgent) {
        String refreshToken = tokens.randomToken();
        AuthSessionEntity session = new AuthSessionEntity();
        session.setUser(user);
        session.setRefreshTokenHash(tokens.sha256(refreshToken));
        session.setExpiresAt(Instant.now().plus(Duration.ofDays(refreshDays)));
        session.setUserAgent(userAgent);
        sessions.save(session);
        String accessToken = tokens.createAccessToken(user.getId(), user.getEmail(), Instant.now().plus(Duration.ofMinutes(accessMinutes)));
        return new AuthDtos.TokenResponse(accessToken, refreshToken, toUserResponse(user));
    }

    private AuthDtos.UserResponse toUserResponse(UserEntity user) {
        return new AuthDtos.UserResponse(user.getId(), user.getEmail(), user.getDisplayName(), user.getAvatarUrl());
    }

    private void audit(String email, UserEntity user, String outcome, String reason, String userAgent) {
        LoginAuditEventEntity event = new LoginAuditEventEntity();
        event.setEmail(email);
        event.setUser(user);
        event.setOutcome(outcome);
        event.setReason(reason);
        event.setUserAgent(userAgent);
        auditEvents.save(event);
    }

    private void enforceRateLimit(String email) {
        String key = "auth:magic-link:" + email;
        Long count = redis.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redis.expire(key, Duration.ofMinutes(15));
        }
        if (count != null && count > 5) {
            throw new IllegalArgumentException("Too many login attempts. Try again later.");
        }
    }
}
