package com.developer.dochubbackend.document.api;

import com.developer.dochubbackend.document.domain.DocumentLifecycleStatus;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class DocumentDtos {
    private DocumentDtos() {
    }

    public record FolderRequest(@NotBlank String name, UUID parentFolderId) {
    }

    public record DocumentRequest(@NotBlank String title, UUID folderId, String content) {
    }

    public record DocumentUpdateRequest(String title, UUID folderId, String content, String yjsStateBase64) {
    }

    public record FolderResponse(UUID id, UUID workspaceId, UUID parentFolderId, String name, Instant createdAt) {
    }

    public record DocumentResponse(UUID id, UUID workspaceId, UUID folderId, String title, DocumentLifecycleStatus status, String content, boolean favorite, Instant updatedAt) {
    }

    public record DocumentListResponse(List<DocumentResponse> documents) {
    }

    public record FavoriteResponse(boolean favorite) {
    }

    public record ImageUploadResponse(String url) {
    }

    public record FolderListResponse(List<FolderResponse> folders) {
    }

    public record VersionResponse(UUID id, long versionNumber, String title, String plainTextSnapshot, Instant createdAt) {
    }

    public record VersionListResponse(List<VersionResponse> versions) {
    }
}
