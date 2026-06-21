package com.developer.dochubbackend.collaboration.api;

import com.developer.dochubbackend.document.infrastructure.DocumentRepository;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.time.Duration;
import java.util.Base64;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
class DocumentCollaborationHandler extends TextWebSocketHandler {
    private final DocumentRepository documents;
    private final StringRedisTemplate redis;
    private final ConcurrentHashMap<UUID, Set<WebSocketSession>> sessionsByDocument = new ConcurrentHashMap<>();

    DocumentCollaborationHandler(DocumentRepository documents, StringRedisTemplate redis) {
        this.documents = documents;
        this.redis = redis;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws IOException {
        UUID documentId = documentId(session);
        sessionsByDocument.computeIfAbsent(documentId, ignored -> ConcurrentHashMap.newKeySet()).add(session);
        redis.opsForSet().add("presence:document:" + documentId, session.getId());
        redis.expire("presence:document:" + documentId, Duration.ofMinutes(5));

        // Replay the persisted CRDT state so a freshly connected client converges
        // even when it is the only one online.
        documents.findById(documentId).ifPresent(document -> {
            byte[] state = document.getYjsState();
            if (state != null && state.length > 0 && session.isOpen()) {
                try {
                    session.sendMessage(new TextMessage("yjs:" + Base64.getEncoder().encodeToString(state)));
                } catch (IOException ignored) {
                    // client may have closed during replay; reconnect will retry
                }
            }
        });
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
        UUID documentId = documentId(session);
        String payload = message.getPayload();
        if (payload.startsWith("yjs:")) {
            byte[] update = Base64.getDecoder().decode(payload.substring(4));
            documents.findById(documentId).ifPresent(document -> {
                document.setYjsState(update);
                documents.save(document);
            });
        }
        for (WebSocketSession peer : sessionsByDocument.getOrDefault(documentId, Set.of())) {
            if (peer.isOpen() && !peer.getId().equals(session.getId())) {
                peer.sendMessage(message);
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        UUID documentId = documentId(session);
        Set<WebSocketSession> sessions = sessionsByDocument.get(documentId);
        if (sessions != null) {
            sessions.remove(session);
        }
        redis.opsForSet().remove("presence:document:" + documentId, session.getId());
    }

    private UUID documentId(WebSocketSession session) {
        String path = session.getUri() == null ? "" : session.getUri().getPath();
        String value = path.substring(path.lastIndexOf('/') + 1);
        return UUID.fromString(value);
    }
}
