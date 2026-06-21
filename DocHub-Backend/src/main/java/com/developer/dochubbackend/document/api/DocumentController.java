package com.developer.dochubbackend.document.api;

import com.developer.dochubbackend.comment.api.CommentDtos;
import com.developer.dochubbackend.common.security.CurrentUser;
import com.developer.dochubbackend.document.application.DocumentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.UUID;

@RestController
@RequestMapping("/api")
class DocumentController {
    private final DocumentService documents;

    DocumentController(DocumentService documents) {
        this.documents = documents;
    }

    @GetMapping("/workspaces/{workspaceId}/folders")
    DocumentDtos.FolderListResponse folders(@PathVariable UUID workspaceId) {
        return documents.listFolders(CurrentUser.require(), workspaceId);
    }

    @PostMapping("/workspaces/{workspaceId}/folders")
    DocumentDtos.FolderResponse createFolder(@PathVariable UUID workspaceId, @Valid @RequestBody DocumentDtos.FolderRequest request) {
        return documents.createFolder(CurrentUser.require(), workspaceId, request);
    }

    @GetMapping("/workspaces/{workspaceId}/documents")
    DocumentDtos.DocumentListResponse list(@PathVariable UUID workspaceId) {
        return documents.listDocuments(CurrentUser.require(), workspaceId);
    }

    @PostMapping("/workspaces/{workspaceId}/documents")
    DocumentDtos.DocumentResponse create(@PathVariable UUID workspaceId, @Valid @RequestBody DocumentDtos.DocumentRequest request) {
        return documents.createDocument(CurrentUser.require(), workspaceId, request);
    }

    @GetMapping("/workspaces/{workspaceId}/search")
    DocumentDtos.DocumentListResponse search(@PathVariable UUID workspaceId, @RequestParam String q) {
        return documents.search(CurrentUser.require(), workspaceId, q);
    }

    @GetMapping("/documents/{documentId}")
    DocumentDtos.DocumentResponse get(@PathVariable UUID documentId) {
        return documents.getDocument(CurrentUser.require(), documentId);
    }

    @PutMapping("/documents/{documentId}")
    DocumentDtos.DocumentResponse update(@PathVariable UUID documentId, @RequestBody DocumentDtos.DocumentUpdateRequest request) {
        return documents.updateDocument(CurrentUser.require(), documentId, request);
    }

    @PostMapping("/documents/{documentId}/archive")
    DocumentDtos.DocumentResponse archive(@PathVariable UUID documentId) {
        return documents.archive(CurrentUser.require(), documentId);
    }

    @PostMapping("/documents/{documentId}/restore")
    DocumentDtos.DocumentResponse restore(@PathVariable UUID documentId) {
        return documents.restore(CurrentUser.require(), documentId);
    }

    @PostMapping("/documents/{documentId}/duplicate")
    DocumentDtos.DocumentResponse duplicate(@PathVariable UUID documentId) {
        return documents.duplicate(CurrentUser.require(), documentId);
    }

    @PostMapping("/documents/{documentId}/favorite")
    DocumentDtos.FavoriteResponse favorite(@PathVariable UUID documentId) {
        boolean favorite = documents.toggleFavorite(CurrentUser.require(), documentId);
        return new DocumentDtos.FavoriteResponse(favorite);
    }

    @PostMapping("/documents/{documentId}/images")
    DocumentDtos.ImageUploadResponse uploadImage(@PathVariable UUID documentId, @RequestParam("file") MultipartFile file) {
        try {
            String url = documents.uploadImage(CurrentUser.require(), documentId, file.getBytes(), file.getContentType());
            return new DocumentDtos.ImageUploadResponse(url);
        } catch (IOException e) {
            throw new UncheckedIOException("Unable to read upload", e);
        }
    }

    @GetMapping("/documents/{documentId}/versions")
    DocumentDtos.VersionListResponse versions(@PathVariable UUID documentId) {
        return documents.versions(CurrentUser.require(), documentId);
    }

    @PostMapping("/documents/{documentId}/versions/{versionId}/restore")
    DocumentDtos.DocumentResponse restoreVersion(@PathVariable UUID documentId, @PathVariable UUID versionId) {
        return documents.restoreVersion(CurrentUser.require(), documentId, versionId);
    }

    @GetMapping("/documents/{documentId}/comments")
    CommentDtos.CommentListResponse comments(@PathVariable UUID documentId) {
        return documents.comments(CurrentUser.require(), documentId);
    }

    @PostMapping("/documents/{documentId}/comments")
    CommentDtos.CommentResponse comment(@PathVariable UUID documentId, @Valid @RequestBody CommentDtos.CommentRequest request) {
        return documents.addComment(CurrentUser.require(), documentId, request);
    }

    @PostMapping("/documents/{documentId}/comments/{commentId}/resolve")
    CommentDtos.CommentResponse resolveComment(@PathVariable UUID documentId, @PathVariable UUID commentId) {
        return documents.resolveComment(CurrentUser.require(), documentId, commentId);
    }
}
