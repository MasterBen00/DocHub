package com.developer.dochubbackend.comment.infrastructure;

import com.developer.dochubbackend.document.infrastructure.DocumentEntity;
import com.developer.dochubbackend.user.infrastructure.UserEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "comments")
public class CommentEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "document_id")
    private DocumentEntity document;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_comment_id")
    private CommentEntity parentComment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id")
    private UserEntity author;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "anchor_json", nullable = false)
    private String anchorJson = "{}";

    @Column(nullable = false)
    private String body;

    @Column(nullable = false, length = 24)
    private String status = "OPEN";

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public UUID getId() { return id; }
    public DocumentEntity getDocument() { return document; }
    public void setDocument(DocumentEntity document) { this.document = document; }
    public CommentEntity getParentComment() { return parentComment; }
    public void setParentComment(CommentEntity parentComment) { this.parentComment = parentComment; }
    public UserEntity getAuthor() { return author; }
    public void setAuthor(UserEntity author) { this.author = author; }
    public String getAnchorJson() { return anchorJson; }
    public void setAnchorJson(String anchorJson) { this.anchorJson = anchorJson == null || anchorJson.isBlank() ? "{}" : anchorJson; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; this.updatedAt = Instant.now(); }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public void resolve() { this.status = "RESOLVED"; this.resolvedAt = Instant.now(); this.updatedAt = Instant.now(); }
    public void reopen() { this.status = "OPEN"; this.resolvedAt = null; this.updatedAt = Instant.now(); }
}
