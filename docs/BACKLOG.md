# Backlog

## Done (2026-06-21 completion sprint)

- ✅ Integration tests for auth, authorization, persistence (Testcontainers).
- ✅ TipTap + Yjs editor with live cursors/presence.
- ✅ Refresh tokens in httpOnly cookies; access token in memory; CSRF header.
- ✅ Authorization tests for workspace/document/comment endpoints.
- ✅ Tailwind CSS v4 + shadcn-vue; full modern redesign.
- ✅ Frontend loading/empty/error states + toasts.
- ✅ One-command Docker Compose + demo seed data.
- ✅ Kubernetes manifests + CI (best-effort).
- ✅ Anchored (text-range) comments using the stored `anchorJson`.
- ✅ WebSocket document-level membership authorization on the handshake.
- ✅ Favorite toggle (add + remove), returning the new state.
- ✅ Comprehensive README with screenshots + cloud deploy guides.
- ✅ Native (mobile) auth mode + Flutter integration guide.
- ✅ Editable profile + avatar upload (file storage abstraction).
- ✅ Editor image upload + slash (`/`) command menu.
- ✅ Email (Resend) + push (FCM) notification channels + device registration.
- ✅ OpenAPI enrichment, OpenTelemetry tracing (opt-in), search abstraction.

## P1 Important

- Build the Flutter client (contract ready — see `docs/FLUTTER_INTEGRATION.md`).
- Redis pub/sub fan-out for multi-node WebSocket scaling.
- Seed sample documents with real Yjs content (currently open empty in the editor).
- CRDT-stable comment anchors (Yjs relative positions).

## Verified-but-needs-credentials / extension points

- **Push delivery** — device registration + FCM sender are wired; actual delivery
  needs `FCM_SERVER_KEY`.
- **Email delivery** — wired via Resend; needs `RESEND_API_KEY` to actually send.
- **OpenSearch** — `DocumentSearchPort` makes search swappable; only the Postgres
  implementation ships. A real OpenSearch impl needs a cluster + indexing pipeline.
- **Distributed tracing** — exports only when a sample rate + OTLP collector are set.
- **Kubernetes manifests** — unverified in a live cluster.

## P2 Nice To Have

- OpenSearch integration (Postgres FTS is the current implementation).
- Distributed tracing.
- Avatar upload storage abstraction.
- Email/push notification adapters beyond in-app + Resend.
- TipTap slash-command menu and image upload (vs. URL).
