# CollabDoc Database

## ER Diagram

```mermaid
erDiagram
    users ||--o{ auth_sessions : owns
    users ||--o{ login_magic_links : requests
    users ||--o{ login_audit_events : records
    users ||--o{ workspaces : owns
    users ||--o{ workspace_members : joins
    workspaces ||--o{ workspace_members : has
    workspaces ||--o{ folders : contains
    folders ||--o{ folders : nests
    workspaces ||--o{ documents : contains
    folders ||--o{ documents : groups
    documents ||--o{ document_versions : snapshots
    documents ||--o{ comments : discusses
    comments ||--o{ comments : replies
    users ||--o{ notifications : receives
    workspaces ||--o{ activity_logs : records
```

## Tables

- `users`: identity profile for passwordless accounts.
- `login_magic_links`: hashed one-time login tokens with expiry and consumption tracking.
- `auth_sessions`: refresh-token-backed sessions with revocation support.
- `login_audit_events`: audit trail for login requests and verification outcomes.
- `workspaces`: workspace root owned by a user.
- `workspace_members`: workspace RBAC membership.
- `folders`: nested folder hierarchy within a workspace.
- `documents`: durable document metadata and compacted Yjs state.
- `document_favorites`: user-document favorite relationship.
- `document_versions`: snapshot history for restore workflows.
- `comments`: threaded comments anchored to document ranges.
- `notifications`: in-app notification inbox.
- `activity_logs`: workspace audit and activity feed.

## Index Strategy

- Unique indexes protect email, slugs, token hashes, and refresh token hashes.
- Membership and workspace indexes support common authorization checks.
- Document indexes optimize workspace listing and folder filtering.
- PostgreSQL full-text GIN index on `documents.searchable_text` provides initial search.
- Notification and activity indexes optimize newest-first feeds.

## Migration History

- `V1__initial_collabdoc_schema.sql`: initial platform schema for authentication, workspaces, documents, comments, notifications, versions, and audit logs.

## Current Runtime Validation

Flyway is wired through Spring Boot's Flyway integration module and Hibernate validates the schema after migrations. Binary document state uses PostgreSQL `bytea`.
