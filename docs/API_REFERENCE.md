# DocHub-Backend API Reference

## Current Endpoints

### GET `/api/health`

Public health probe for the application surface.

Response:

```json
{
  "status": "ok",
  "checkedAt": "2026-06-20T14:00:00Z"
}
```

### GET `/api/platform`

Public platform summary used by the frontend and smoke tests.

Response:

```json
{
  "product": "CollabDoc",
  "version": "0.1.0",
  "phase": "Phase 1 architecture foundation",
  "modules": ["passwordless-auth", "workspaces", "documents", "collaboration"]
}
```

### GET `/api/openapi`

OpenAPI JSON document.

### GET `/api/docs`

Swagger UI.

## Authentication

- `POST /api/auth/magic-link/request`
- `POST /api/auth/magic-link/verify` — returns `{ accessToken, user }` and sets
  the refresh token as an httpOnly/SameSite cookie (`dochub_refresh`).
- `POST /api/auth/refresh` — reads the refresh cookie; requires the
  `X-DocHub-Request` header (CSRF defense); returns a new `{ accessToken, user }`.
- `POST /api/auth/logout` — reads the refresh cookie, revokes the session, clears
  the cookie; requires the `X-DocHub-Request` header.
- `POST /api/auth/logout-all`
- `GET /api/auth/sessions`

Notes:

- The access token is a short-lived Bearer JWT (sent in the `Authorization`
  header, held in memory by the SPA). The refresh token is **never** exposed to
  JavaScript — it lives only in the httpOnly cookie.
- Magic-link request responses include `devMagicLink` when Resend is not
  configured.
- Unauthenticated requests to protected endpoints return `401` so the SPA can
  silently refresh and retry.

## Workspaces

- `GET /api/workspaces`
- `POST /api/workspaces`
- `GET /api/workspaces/{workspaceId}/members`
- `POST /api/workspaces/{workspaceId}/members`
- `GET /api/workspaces/{workspaceId}/activity`

## Documents

- `GET /api/workspaces/{workspaceId}/folders`
- `POST /api/workspaces/{workspaceId}/folders`
- `GET /api/workspaces/{workspaceId}/documents`
- `POST /api/workspaces/{workspaceId}/documents`
- `GET /api/workspaces/{workspaceId}/search?q=term`
- `GET /api/documents/{documentId}`
- `PUT /api/documents/{documentId}`
- `POST /api/documents/{documentId}/archive`
- `POST /api/documents/{documentId}/restore`
- `POST /api/documents/{documentId}/duplicate`
- `POST /api/documents/{documentId}/favorite`

## Versions

- `GET /api/documents/{documentId}/versions`
- `POST /api/documents/{documentId}/versions/{versionId}/restore`

## Comments

- `GET /api/documents/{documentId}/comments`
- `POST /api/documents/{documentId}/comments`
- `POST /api/documents/{documentId}/comments/{commentId}/resolve`

## Notifications

- `GET /api/notifications`
- `POST /api/notifications/{notificationId}/read`

## Collaboration

- `WS /ws/documents/{documentId}?access_token=<jwt>`

The handshake is authenticated by validating the `access_token` query parameter
(browsers cannot set an Authorization header on a WebSocket). Messages:

- `yjs:<base64>` — Yjs document update/state; persisted and broadcast to peers.
  On connect, the server replays the stored state to the new client.
- `awareness:<base64>` — cursor/presence updates; broadcast to peers (not persisted).

## Future Endpoint Groups

- Avatar upload.
- OpenSearch-backed search.
- Push/email notification preferences.

## Error Response Shape

```json
{
  "timestamp": "2026-06-20T14:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Request validation failed",
  "path": "/api/example",
  "validationErrors": {
    "email": "must be a well-formed email address"
  }
}
```
