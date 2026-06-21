package com.developer.dochubbackend.document.application;

import com.developer.dochubbackend.activity.infrastructure.ActivityLogEntity;
import com.developer.dochubbackend.activity.infrastructure.ActivityLogRepository;
import com.developer.dochubbackend.auth.application.AuthenticatedUser;
import com.developer.dochubbackend.comment.api.CommentDtos;
import com.developer.dochubbackend.comment.infrastructure.CommentEntity;
import com.developer.dochubbackend.comment.infrastructure.CommentRepository;
import com.developer.dochubbackend.common.storage.FileStorage;
import com.developer.dochubbackend.document.api.DocumentDtos;
import com.developer.dochubbackend.document.domain.DocumentLifecycleStatus;
import com.developer.dochubbackend.document.infrastructure.DocumentEntity;
import com.developer.dochubbackend.document.infrastructure.DocumentFavoriteEntity;
import com.developer.dochubbackend.document.infrastructure.DocumentFavoriteId;
import com.developer.dochubbackend.document.infrastructure.DocumentFavoriteRepository;
import com.developer.dochubbackend.document.infrastructure.DocumentRepository;
import com.developer.dochubbackend.document.infrastructure.DocumentVersionEntity;
import com.developer.dochubbackend.document.infrastructure.DocumentVersionRepository;
import com.developer.dochubbackend.document.infrastructure.FolderEntity;
import com.developer.dochubbackend.document.infrastructure.FolderRepository;
import com.developer.dochubbackend.notification.application.OutboundNotifications;
import com.developer.dochubbackend.notification.infrastructure.NotificationEntity;
import com.developer.dochubbackend.notification.infrastructure.NotificationRepository;
import com.developer.dochubbackend.user.infrastructure.UserEntity;
import com.developer.dochubbackend.user.infrastructure.UserRepository;
import com.developer.dochubbackend.workspace.application.WorkspaceService;
import com.developer.dochubbackend.workspace.domain.WorkspaceRole;
import com.developer.dochubbackend.workspace.infrastructure.WorkspaceEntity;
import com.developer.dochubbackend.workspace.infrastructure.WorkspaceMemberRepository;
import com.developer.dochubbackend.workspace.infrastructure.WorkspaceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Base64;
import java.util.List;
import java.util.UUID;

@Service
public class DocumentService {
    private final WorkspaceService workspaceService;
    private final WorkspaceRepository workspaces;
    private final WorkspaceMemberRepository workspaceMembers;
    private final UserRepository users;
    private final FolderRepository folders;
    private final DocumentRepository documents;
    private final DocumentFavoriteRepository favorites;
    private final DocumentVersionRepository versions;
    private final CommentRepository comments;
    private final NotificationRepository notifications;
    private final ActivityLogRepository activityLogs;
    private final FileStorage fileStorage;
    private final OutboundNotifications outboundNotifications;
    private final DocumentSearchPort searchPort;

    public DocumentService(
            WorkspaceService workspaceService,
            WorkspaceRepository workspaces,
            WorkspaceMemberRepository workspaceMembers,
            UserRepository users,
            FolderRepository folders,
            DocumentRepository documents,
            DocumentFavoriteRepository favorites,
            DocumentVersionRepository versions,
            CommentRepository comments,
            NotificationRepository notifications,
            ActivityLogRepository activityLogs,
            FileStorage fileStorage,
            OutboundNotifications outboundNotifications,
            DocumentSearchPort searchPort
    ) {
        this.workspaceService = workspaceService;
        this.workspaces = workspaces;
        this.workspaceMembers = workspaceMembers;
        this.users = users;
        this.folders = folders;
        this.documents = documents;
        this.favorites = favorites;
        this.versions = versions;
        this.comments = comments;
        this.notifications = notifications;
        this.activityLogs = activityLogs;
        this.fileStorage = fileStorage;
        this.outboundNotifications = outboundNotifications;
        this.searchPort = searchPort;
    }

    @Transactional(readOnly = true)
    public String uploadImage(AuthenticatedUser currentUser, UUID documentId, byte[] data, String contentType) {
        authorizedDocument(currentUser, documentId, WorkspaceRole.EDITOR);
        if (data == null || data.length == 0) {
            throw new IllegalArgumentException("Empty file");
        }
        if (contentType == null || !contentType.toLowerCase().startsWith("image/")) {
            throw new IllegalArgumentException("Only image uploads are allowed");
        }
        if (data.length > 8 * 1024 * 1024) {
            throw new IllegalArgumentException("Image must be 8 MB or smaller");
        }
        return fileStorage.store(data, contentType);
    }

    @Transactional
    public DocumentDtos.FolderResponse createFolder(AuthenticatedUser currentUser, UUID workspaceId, DocumentDtos.FolderRequest request) {
        workspaceService.requireRole(currentUser.id(), workspaceId, WorkspaceRole.EDITOR);
        UserEntity user = users.findById(currentUser.id()).orElseThrow();
        WorkspaceEntity workspace = workspaces.findById(workspaceId).orElseThrow();
        FolderEntity folder = new FolderEntity();
        folder.setWorkspace(workspace);
        folder.setParentFolder(request.parentFolderId() == null ? null : folders.findById(request.parentFolderId()).orElseThrow());
        folder.setName(request.name());
        folder.setCreatedBy(user);
        FolderEntity saved = folders.save(folder);
        log(workspace, user, "FOLDER", saved.getId(), "FOLDER_CREATED");
        return toFolder(saved);
    }

    @Transactional(readOnly = true)
    public DocumentDtos.FolderListResponse listFolders(AuthenticatedUser currentUser, UUID workspaceId) {
        workspaceService.requireRole(currentUser.id(), workspaceId, WorkspaceRole.VIEWER);
        return new DocumentDtos.FolderListResponse(folders.findByWorkspace_Id(workspaceId).stream().map(this::toFolder).toList());
    }

    @Transactional
    public DocumentDtos.DocumentResponse createDocument(AuthenticatedUser currentUser, UUID workspaceId, DocumentDtos.DocumentRequest request) {
        workspaceService.requireRole(currentUser.id(), workspaceId, WorkspaceRole.EDITOR);
        UserEntity user = users.findById(currentUser.id()).orElseThrow();
        WorkspaceEntity workspace = workspaces.findById(workspaceId).orElseThrow();
        DocumentEntity document = new DocumentEntity();
        document.setWorkspace(workspace);
        document.setFolder(request.folderId() == null ? null : folders.findById(request.folderId()).orElseThrow());
        document.setTitle(request.title());
        document.setSearchableText(request.content());
        document.setCreatedBy(user);
        document.setUpdatedBy(user);
        DocumentEntity saved = documents.save(document);
        snapshot(saved, user);
        log(workspace, user, "DOCUMENT", saved.getId(), "DOCUMENT_CREATED");
        return toDocument(saved, currentUser.id());
    }

    @Transactional(readOnly = true)
    public DocumentDtos.DocumentListResponse listDocuments(AuthenticatedUser currentUser, UUID workspaceId) {
        workspaceService.requireRole(currentUser.id(), workspaceId, WorkspaceRole.VIEWER);
        return new DocumentDtos.DocumentListResponse(documents.findByWorkspace_IdAndStatusNotOrderByUpdatedAtDesc(workspaceId, DocumentLifecycleStatus.DELETED)
                .stream().map(document -> toDocument(document, currentUser.id())).toList());
    }

    @Transactional(readOnly = true)
    public DocumentDtos.DocumentResponse getDocument(AuthenticatedUser currentUser, UUID documentId) {
        DocumentEntity document = authorizedDocument(currentUser, documentId, WorkspaceRole.VIEWER);
        return toDocument(document, currentUser.id());
    }

    @Transactional
    public DocumentDtos.DocumentResponse updateDocument(AuthenticatedUser currentUser, UUID documentId, DocumentDtos.DocumentUpdateRequest request) {
        DocumentEntity document = authorizedDocument(currentUser, documentId, WorkspaceRole.EDITOR);
        UserEntity user = users.findById(currentUser.id()).orElseThrow();
        if (request.title() != null && !request.title().isBlank()) {
            document.setTitle(request.title());
        }
        if (request.folderId() != null) {
            document.setFolder(folders.findById(request.folderId()).orElseThrow());
        }
        if (request.content() != null) {
            document.setSearchableText(request.content());
        }
        if (request.yjsStateBase64() != null && !request.yjsStateBase64().isBlank()) {
            document.setYjsState(Base64.getDecoder().decode(request.yjsStateBase64()));
        }
        document.setUpdatedBy(user);
        snapshot(document, user);
        log(document.getWorkspace(), user, "DOCUMENT", document.getId(), "DOCUMENT_UPDATED");
        return toDocument(document, currentUser.id());
    }

    @Transactional
    public DocumentDtos.DocumentResponse archive(AuthenticatedUser currentUser, UUID documentId) {
        DocumentEntity document = authorizedDocument(currentUser, documentId, WorkspaceRole.EDITOR);
        document.archive();
        return toDocument(document, currentUser.id());
    }

    @Transactional
    public DocumentDtos.DocumentResponse restore(AuthenticatedUser currentUser, UUID documentId) {
        DocumentEntity document = authorizedDocument(currentUser, documentId, WorkspaceRole.EDITOR);
        document.restore();
        return toDocument(document, currentUser.id());
    }

    @Transactional
    public DocumentDtos.DocumentResponse duplicate(AuthenticatedUser currentUser, UUID documentId) {
        DocumentEntity source = authorizedDocument(currentUser, documentId, WorkspaceRole.EDITOR);
        UserEntity user = users.findById(currentUser.id()).orElseThrow();
        DocumentEntity copy = new DocumentEntity();
        copy.setWorkspace(source.getWorkspace());
        copy.setFolder(source.getFolder());
        copy.setTitle(source.getTitle() + " Copy");
        copy.setSearchableText(source.getSearchableText());
        copy.setYjsState(source.getYjsState());
        copy.setCreatedBy(user);
        copy.setUpdatedBy(user);
        documents.save(copy);
        snapshot(copy, user);
        return toDocument(copy, currentUser.id());
    }

    @Transactional
    public boolean toggleFavorite(AuthenticatedUser currentUser, UUID documentId) {
        authorizedDocument(currentUser, documentId, WorkspaceRole.VIEWER);
        DocumentFavoriteId id = new DocumentFavoriteId(documentId, currentUser.id());
        if (favorites.existsById(id)) {
            favorites.deleteById(id);
            return false;
        }
        favorites.save(new DocumentFavoriteEntity(id));
        return true;
    }

    @Transactional(readOnly = true)
    public DocumentDtos.DocumentListResponse search(AuthenticatedUser currentUser, UUID workspaceId, String query) {
        workspaceService.requireRole(currentUser.id(), workspaceId, WorkspaceRole.VIEWER);
        return new DocumentDtos.DocumentListResponse(searchPort.search(workspaceId, query)
                .stream().map(document -> toDocument(document, currentUser.id())).toList());
    }

    @Transactional(readOnly = true)
    public DocumentDtos.VersionListResponse versions(AuthenticatedUser currentUser, UUID documentId) {
        authorizedDocument(currentUser, documentId, WorkspaceRole.VIEWER);
        return new DocumentDtos.VersionListResponse(versions.findByDocument_IdOrderByVersionNumberDesc(documentId).stream()
                .map(version -> new DocumentDtos.VersionResponse(version.getId(), version.getVersionNumber(), version.getTitle(), version.getPlainTextSnapshot(), version.getCreatedAt()))
                .toList());
    }

    @Transactional
    public DocumentDtos.DocumentResponse restoreVersion(AuthenticatedUser currentUser, UUID documentId, UUID versionId) {
        DocumentEntity document = authorizedDocument(currentUser, documentId, WorkspaceRole.EDITOR);
        DocumentVersionEntity version = versions.findById(versionId).orElseThrow();
        document.setTitle(version.getTitle());
        document.setSearchableText(version.getPlainTextSnapshot());
        document.setYjsState(version.getYjsState());
        return toDocument(document, currentUser.id());
    }

    @Transactional
    public CommentDtos.CommentResponse addComment(AuthenticatedUser currentUser, UUID documentId, CommentDtos.CommentRequest request) {
        DocumentEntity document = authorizedDocument(currentUser, documentId, WorkspaceRole.VIEWER);
        UserEntity user = users.findById(currentUser.id()).orElseThrow();
        CommentEntity comment = new CommentEntity();
        comment.setDocument(document);
        comment.setParentComment(request.parentCommentId() == null ? null : comments.findById(request.parentCommentId()).orElseThrow());
        comment.setAuthor(user);
        comment.setAnchorJson(request.anchorJson());
        comment.setBody(request.body());
        comments.save(comment);
        notifyWorkspace(document, user, "COMMENT_ADDED", "{\"documentId\":\"" + documentId + "\"}");
        return toComment(comment);
    }

    @Transactional(readOnly = true)
    public CommentDtos.CommentListResponse comments(AuthenticatedUser currentUser, UUID documentId) {
        authorizedDocument(currentUser, documentId, WorkspaceRole.VIEWER);
        return new CommentDtos.CommentListResponse(comments.findByDocument_IdOrderByCreatedAtAsc(documentId).stream().map(this::toComment).toList());
    }

    @Transactional
    public CommentDtos.CommentResponse resolveComment(AuthenticatedUser currentUser, UUID documentId, UUID commentId) {
        authorizedDocument(currentUser, documentId, WorkspaceRole.EDITOR);
        CommentEntity comment = comments.findById(commentId).orElseThrow();
        comment.resolve();
        return toComment(comment);
    }

    private DocumentEntity authorizedDocument(AuthenticatedUser currentUser, UUID documentId, WorkspaceRole role) {
        DocumentEntity document = documents.findById(documentId).orElseThrow();
        workspaceService.requireRole(currentUser.id(), document.getWorkspace().getId(), role);
        return document;
    }

    private void snapshot(DocumentEntity document, UserEntity user) {
        long next = versions.findFirstByDocument_IdOrderByVersionNumberDesc(document.getId()).map(DocumentVersionEntity::getVersionNumber).orElse(0L) + 1;
        DocumentVersionEntity version = new DocumentVersionEntity();
        version.setDocument(document);
        version.setVersionNumber(next);
        version.setTitle(document.getTitle());
        version.setYjsState(document.getYjsState());
        version.setPlainTextSnapshot(document.getSearchableText());
        version.setCreatedBy(user);
        versions.save(version);
    }

    private void notifyWorkspace(DocumentEntity document, UserEntity actor, String type, String payload) {
        workspaceMembers.findByIdWorkspaceId(document.getWorkspace().getId()).stream()
                .filter(member -> !member.getUser().getId().equals(actor.getId()))
                .forEach(member -> {
                    NotificationEntity notification = new NotificationEntity();
                    notification.setRecipient(member.getUser());
                    notification.setWorkspace(document.getWorkspace());
                    notification.setDocument(document);
                    notification.setType(type);
                    notification.setPayload(payload);
                    notifications.save(notification);
                    // Fan out to email + push (async, best-effort, no-op if unconfigured).
                    outboundNotifications.dispatch(member.getUser().getId(), member.getUser().getEmail(), type, document.getId().toString());
                });
    }

    private void log(WorkspaceEntity workspace, UserEntity actor, String entityType, UUID entityId, String action) {
        ActivityLogEntity log = new ActivityLogEntity();
        log.setWorkspace(workspace);
        log.setActor(actor);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setAction(action);
        activityLogs.save(log);
    }

    private DocumentDtos.FolderResponse toFolder(FolderEntity folder) {
        return new DocumentDtos.FolderResponse(folder.getId(), folder.getWorkspace().getId(), folder.getParentFolder() == null ? null : folder.getParentFolder().getId(), folder.getName(), folder.getCreatedAt());
    }

    private DocumentDtos.DocumentResponse toDocument(DocumentEntity document, UUID userId) {
        boolean favorite = favorites.existsById(new DocumentFavoriteId(document.getId(), userId));
        return new DocumentDtos.DocumentResponse(document.getId(), document.getWorkspace().getId(), document.getFolder() == null ? null : document.getFolder().getId(), document.getTitle(), document.getStatus(), document.getSearchableText(), favorite, document.getUpdatedAt());
    }

    private CommentDtos.CommentResponse toComment(CommentEntity comment) {
        return new CommentDtos.CommentResponse(comment.getId(), comment.getParentComment() == null ? null : comment.getParentComment().getId(), comment.getAuthor().getId(), comment.getAuthor().getDisplayName(), comment.getAnchorJson(), comment.getBody(), comment.getStatus(), comment.getCreatedAt());
    }
}
