package com.developer.dochubbackend.collaboration.api;

import com.developer.dochubbackend.auth.application.AuthenticatedUser;
import com.developer.dochubbackend.auth.application.TokenService;
import com.developer.dochubbackend.document.infrastructure.DocumentEntity;
import com.developer.dochubbackend.document.infrastructure.DocumentRepository;
import com.developer.dochubbackend.workspace.infrastructure.WorkspaceMemberRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.net.URI;
import java.util.Map;
import java.util.UUID;

/**
 * Authenticates and authorizes the collaboration WebSocket handshake. Browsers
 * cannot send an Authorization header when opening a WebSocket, so the access
 * token is supplied as the {@code access_token} query parameter. The handshake
 * is rejected unless the token is valid AND the user is a member of the
 * document's workspace.
 */
@Component
class DocumentHandshakeInterceptor implements HandshakeInterceptor {
    static final String USER_ID = "userId";
    static final String USER_EMAIL = "userEmail";

    private final TokenService tokenService;
    private final DocumentRepository documents;
    private final WorkspaceMemberRepository members;

    DocumentHandshakeInterceptor(TokenService tokenService, DocumentRepository documents, WorkspaceMemberRepository members) {
        this.tokenService = tokenService;
        this.documents = documents;
        this.members = members;
    }

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        String token = queryParam(request.getURI(), "access_token");
        if (token == null || token.isBlank()) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }

        AuthenticatedUser user;
        try {
            user = tokenService.verifyAccessToken(token);
        } catch (RuntimeException invalid) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }

        // Authorize: the user must be a member of the document's workspace.
        UUID documentId = documentId(request.getURI());
        DocumentEntity document = documentId == null ? null : documents.findById(documentId).orElse(null);
        if (document == null) {
            response.setStatusCode(HttpStatus.NOT_FOUND);
            return false;
        }
        boolean member = members
                .findByIdWorkspaceIdAndIdUserId(document.getWorkspace().getId(), user.id())
                .isPresent();
        if (!member) {
            response.setStatusCode(HttpStatus.FORBIDDEN);
            return false;
        }

        attributes.put(USER_ID, user.id().toString());
        attributes.put(USER_EMAIL, user.email());
        return true;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
        // no-op
    }

    private static UUID documentId(URI uri) {
        String path = uri.getPath();
        if (path == null) return null;
        String last = path.substring(path.lastIndexOf('/') + 1);
        try {
            return UUID.fromString(last);
        } catch (IllegalArgumentException notUuid) {
            return null;
        }
    }

    private static String queryParam(URI uri, String name) {
        String query = uri.getQuery();
        if (query == null) return null;
        for (String pair : query.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0 && pair.substring(0, eq).equals(name)) {
                return java.net.URLDecoder.decode(pair.substring(eq + 1), java.nio.charset.StandardCharsets.UTF_8);
            }
        }
        return null;
    }
}
