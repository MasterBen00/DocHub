package com.developer.dochubbackend.comment.api;

import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class CommentDtos {
    private CommentDtos() {
    }

    public record CommentRequest(UUID parentCommentId, String anchorJson, @NotBlank String body) {
    }

    public record CommentResponse(UUID id, UUID parentCommentId, UUID authorId, String authorName, String anchorJson, String body, String status, Instant createdAt) {
    }

    public record CommentListResponse(List<CommentResponse> comments) {
    }
}
