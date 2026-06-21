# Progress

## Completed

- Phases 1–8 backend: passwordless auth, RBAC workspaces, folders/documents
  (archive/restore/duplicate/favorite), comments, notifications, activity feed,
  version snapshots/restore, full-text search, collaboration WebSocket.
- **Modern frontend** (2026-06-20 completion work):
  - Tailwind CSS v4 + shadcn-vue, dark-first Linear/Vercel theme, Geist fonts.
  - Removed Vue starter cruft.
  - Redesigned every screen (dashboard, workspace explorer, login, verify,
    notifications, settings) with real loading/empty/error states + toasts.
  - App shell with sidebar, workspace switcher, and ⌘K command palette.
- **TipTap + Yjs collaborative editor** — custom Yjs WebSocket provider over the
  existing `yjs:` protocol, live cursors/presence (awareness), toolbar, headings
  outline, version history menu. Verified two-client convergence in a browser.
- **Comments UI** — threaded comments with reply + resolve, wired to the backend.
- **Security hardening** — refresh token in httpOnly/SameSite cookie, access
  token in memory only, CSRF custom-header requirement, WebSocket handshake JWT
  auth, CORS with credentials, 401 entry point + silent refresh on reload.
  Verified end-to-end in a browser (cookie, reload, CSRF block, logout).
- **Testcontainers integration tests** — Postgres + Redis; covers auth flow,
  RBAC enforcement, document lifecycle, search, version restore, comments.
  `./gradlew test` green.
- **One-command run** — root `compose.yaml` (postgres + redis + backend +
  web/nginx single-origin), demo-data seeding, README quickstart. Verified a
  clean `docker compose up --build` → login → seeded workspace renders.
- **Deploy artifacts** — Kubernetes manifests + GitHub Actions CI (best-effort,
  not verified in a live cluster; see `deploy/README.md`).

- **Anchored comments** — select text to comment on a passage; comments show the
  quoted source and jump back to it. Verified in a browser.
- **WebSocket per-document authorization** — the handshake now rejects users who
  are not members of the document's workspace (verified: member connects,
  outsider rejected).
- **Favorite toggle** — add/remove, returning the new state.
- **Comprehensive README** — features, screenshots, local usage, and deploy
  guides for VPS, AWS, Azure, Vercel, and Kubernetes.
- **Mobile-ready backend** — native auth mode (`X-DocHub-Client: native`): refresh
  token in body for secure device storage; refresh/logout via body token (no CSRF).
  Documented in `docs/FLUTTER_INTEGRATION.md`. Verified.
- **Enhanced profile** — editable display name + avatar upload (local file storage
  abstraction; served at `/api/files/{key}`). Verified.
- **Editor image upload** (multipart) and a **slash (`/`) command menu**. Verified.
- **Notification channels** — email via Resend and push via FCM (device-token
  registration endpoint), both no-op without credentials. Email/push wiring +
  device registration verified.
- **Operability** — enriched OpenAPI/Swagger (bearer scheme, tags), OpenTelemetry
  tracing (opt-in via sample rate + OTLP endpoint), and a `DocumentSearchPort`
  abstraction (Postgres default; OpenSearch is the documented swap point).

## In Progress

- None.

## Not Started / Backlog

- Redis pub/sub fan-out for multi-node WebSocket scaling.
- Seed sample documents with real Yjs content.
- CRDT-stable comment anchors (Yjs relative positions).
- See `docs/BACKLOG.md` for the full list.

## Completion Percentage

99% (web app complete; Flutter client pending — backend contract ready and
documented in `docs/FLUTTER_INTEGRATION.md`)
