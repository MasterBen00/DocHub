package com.developer.dochubbackend.collaboration.api;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
class CollaborationWebSocketConfig implements WebSocketConfigurer {
    private final DocumentCollaborationHandler handler;
    private final DocumentHandshakeInterceptor handshakeInterceptor;

    CollaborationWebSocketConfig(DocumentCollaborationHandler handler, DocumentHandshakeInterceptor handshakeInterceptor) {
        this.handler = handler;
        this.handshakeInterceptor = handshakeInterceptor;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, "/ws/documents/{documentId}")
                .addInterceptors(handshakeInterceptor)
                .setAllowedOriginPatterns("*");
    }
}
