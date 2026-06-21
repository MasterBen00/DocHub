package com.developer.dochubbackend.auth.api;

import com.developer.dochubbackend.auth.application.AuthService;
import com.developer.dochubbackend.auth.application.AuthenticatedUser;
import com.developer.dochubbackend.common.security.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Auth supports two client styles:
 *
 * <ul>
 *   <li><b>Web</b> (default): the refresh token is stored in an httpOnly cookie;
 *       state-changing auth calls require the {@code X-DocHub-Request} header (CSRF).</li>
 *   <li><b>Native</b> (Flutter/mobile, header {@code X-DocHub-Client: native}): the
 *       refresh token is returned in the body for storage in secure device storage,
 *       and refresh/logout accept it in the body. No cookie/CSRF needed — native
 *       apps are not subject to the browser's ambient-credential CSRF risk.</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/auth")
class AuthController {
    private static final String CSRF_HEADER = "X-DocHub-Request";
    private static final String CLIENT_HEADER = "X-DocHub-Client";

    private final AuthService authService;
    private final AuthCookies cookies;

    AuthController(AuthService authService, AuthCookies cookies) {
        this.authService = authService;
        this.cookies = cookies;
    }

    @PostMapping("/magic-link/request")
    AuthDtos.RequestMagicLinkResponse requestMagicLink(@Valid @RequestBody AuthDtos.RequestMagicLinkRequest request, HttpServletRequest servletRequest) {
        return authService.requestMagicLink(request.email(), servletRequest.getHeader("User-Agent"));
    }

    @PostMapping("/magic-link/verify")
    AuthDtos.TokenResponse verifyMagicLink(@Valid @RequestBody AuthDtos.VerifyMagicLinkRequest request,
                                           HttpServletRequest servletRequest, HttpServletResponse servletResponse) {
        AuthDtos.TokenResponse tokens = authService.verifyMagicLink(request.token(), servletRequest.getHeader("User-Agent"));
        return finishLogin(tokens, servletRequest, servletResponse);
    }

    @PostMapping("/refresh")
    AuthDtos.TokenResponse refresh(@RequestBody(required = false) AuthDtos.RefreshTokenRequest body,
                                   HttpServletRequest servletRequest, HttpServletResponse servletResponse) {
        boolean native_ = isNative(servletRequest);
        String refreshToken;
        if (native_ && body != null && body.refreshToken() != null && !body.refreshToken().isBlank()) {
            refreshToken = body.refreshToken(); // native: token from body, no CSRF header required
        } else {
            requireCsrfHeader(servletRequest); // web: cookie-based, CSRF-protected
            refreshToken = cookies.read(servletRequest);
        }
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "No refresh session");
        }
        AuthDtos.TokenResponse tokens = authService.refresh(refreshToken, servletRequest.getHeader("User-Agent"));
        if (native_) {
            return tokens; // includes refreshToken for the device to keep
        }
        cookies.write(servletResponse, tokens.refreshToken()); // slide cookie expiry
        return withoutRefreshToken(tokens);
    }

    @PostMapping("/logout")
    ResponseEntity<Void> logout(@RequestBody(required = false) AuthDtos.RefreshTokenRequest body,
                                HttpServletRequest servletRequest, HttpServletResponse servletResponse) {
        String refreshToken;
        if (isNative(servletRequest) && body != null && body.refreshToken() != null && !body.refreshToken().isBlank()) {
            refreshToken = body.refreshToken();
        } else {
            requireCsrfHeader(servletRequest);
            refreshToken = cookies.read(servletRequest);
        }
        if (refreshToken != null && !refreshToken.isBlank()) {
            authService.logout(refreshToken);
        }
        cookies.clear(servletResponse);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/logout-all")
    ResponseEntity<Void> logoutAll(HttpServletResponse servletResponse) {
        authService.logoutAll(CurrentUser.require());
        cookies.clear(servletResponse);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/sessions")
    AuthDtos.SessionsResponse sessions() {
        AuthenticatedUser currentUser = CurrentUser.require();
        return authService.activeSessions(currentUser);
    }

    private AuthDtos.TokenResponse finishLogin(AuthDtos.TokenResponse tokens, HttpServletRequest request, HttpServletResponse response) {
        if (isNative(request)) {
            return tokens; // refresh token delivered in the body for secure device storage
        }
        cookies.write(response, tokens.refreshToken());
        return withoutRefreshToken(tokens);
    }

    private boolean isNative(HttpServletRequest request) {
        return "native".equalsIgnoreCase(request.getHeader(CLIENT_HEADER));
    }

    private AuthDtos.TokenResponse withoutRefreshToken(AuthDtos.TokenResponse tokens) {
        return new AuthDtos.TokenResponse(tokens.accessToken(), null, tokens.user());
    }

    private void requireCsrfHeader(HttpServletRequest request) {
        String header = request.getHeader(CSRF_HEADER);
        if (header == null || header.isBlank()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Missing CSRF header");
        }
    }
}
