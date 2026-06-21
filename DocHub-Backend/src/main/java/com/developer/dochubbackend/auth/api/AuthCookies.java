package com.developer.dochubbackend.auth.api;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Reads and writes the httpOnly refresh-token cookie. The refresh token never
 * touches JavaScript: it is set as an httpOnly, SameSite-protected cookie scoped
 * to {@code /api/auth}, which mitigates both XSS token theft and CSRF.
 */
@Component
public class AuthCookies {
    private final String name;
    private final boolean secure;
    private final String sameSite;
    private final long refreshDays;

    public AuthCookies(
            @Value("${collabdoc.auth.cookie.name}") String name,
            @Value("${collabdoc.auth.cookie.secure}") boolean secure,
            @Value("${collabdoc.auth.cookie.same-site}") String sameSite,
            @Value("${collabdoc.auth.refresh-token-expiration-days}") long refreshDays
    ) {
        this.name = name;
        this.secure = secure;
        this.sameSite = sameSite;
        this.refreshDays = refreshDays;
    }

    public void write(HttpServletResponse response, String refreshToken) {
        ResponseCookie cookie = ResponseCookie.from(name, refreshToken)
                .httpOnly(true)
                .secure(secure)
                .sameSite(sameSite)
                .path("/api/auth")
                .maxAge(Duration.ofDays(refreshDays))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    public void clear(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(name, "")
                .httpOnly(true)
                .secure(secure)
                .sameSite(sameSite)
                .path("/api/auth")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    public String read(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if (name.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
