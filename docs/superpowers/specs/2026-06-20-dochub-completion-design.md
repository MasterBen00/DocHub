# DocHub Completion — Design Spec

Date: 2026-06-20
Status: Approved
Owner: Baniamin Shams

## Goal

Take DocHub (CollabDoc) from ~78% to a **complete, modern, self-hostable
collaborative document app that people can actually use**. Close the five known
gaps and finish the product surface so a fresh `docker compose up` yields a
working, secure, good-looking app with seed data.

## Decisions (locked)

- **Deploy target:** self-host via Docker Compose (one command). K8s/AWS are
  best-effort artifacts only, not verified in a live cluster.
- **Aesthetic:** Linear/Vercel — dark-first, dense, keyboard-driven, subtle
  motion. Built on **Tailwind CSS v4 + shadcn-vue**.
- **Auth UX:** dev-link mode by default (magic link returned in response/UI),
  Resend-ready by dropping in an API key.
- **Yjs transport:** thin custom Yjs provider matching the existing `yjs:`
  base64 text protocol on `/ws/documents/{id}`. Awareness rides the same socket
  with an `awareness:` prefix. No swap to standard `y-websocket` backend.
- **CSRF:** SameSite=Strict refresh cookie + custom-header requirement on
  state-changing requests (standard SPA pattern), not a Spring CSRF-token
  endpoint.

## Ground truth (verified in code, 2026-06-20)

- Backend is genuinely implemented: auth, workspace, document, notification,
  activity, collaboration Java classes exist. (AI_CONTEXT.md "Known Issues"
  claiming "no auth/entities" is stale and wrong.)
- `DocumentEntity` already stores `yjsState` (bytea) + `searchableText`
  separately — schema is Yjs-ready. Editor work is mostly frontend + hardening.
- WebSocket handler (`DocumentCollaborationHandler`) persists/broadcasts `yjs:`
  updates but has **no auth on the handshake**.
- **No `CommentController`/`CommentService`** exists — only `CommentEntity`,
  `CommentRepository`, `CommentDtos`. The editor shows hardcoded fake comments.
- Frontend access token lives in `localStorage` (XSS-exposed); refresh token is
  passed in the request body.
- Frontend has no Tailwind/TipTap/Yjs; editor is a `<textarea>`. Vue starter
  cruft still present (`HelloWorld`, `TheWelcome`, `WelcomeItem`, `icons/*`,
  `counter.ts`, `HomeView`, `AboutView`, `HelloWorld.spec.ts`).

## Phase plan

Each phase ends in a working, verified state before the next begins.

### Phase 0 — Foundation & cleanup (frontend)
- Delete Vue starter cruft listed above and unroute it.
- Install Tailwind CSS v4 + shadcn-vue (reka-ui), configure dark-first theme
  tokens (background/foreground/muted/accent/border/ring), typography scale,
  radius, subtle motion.
- Base layout primitives + theme provider.
- Verify: `pnpm build` + `pnpm type-check`.

### Phase 1 — Modern UI (frontend)
- App shell: collapsible sidebar (workspaces, folders, favorites), top bar,
  **⌘K command palette** (navigate, create doc, search).
- Redesign screens with shadcn-vue: Dashboard, Workspace explorer (folder tree
  + document list/grid), Login, Magic-link verify, Notifications, Settings
  (profile + sessions).
- Real loading skeletons, empty states, error states, toast notifications.
- Verify: `pnpm build`, `pnpm test:e2e` (update specs).

### Phase 2 — TipTap + Yjs editor (frontend + small backend)
- Install TipTap v2 + StarterKit, tables, code block, image, placeholder,
  collaboration + collaboration-cursor extensions; Yjs.
- Thin custom Yjs provider: encode/decode updates as `yjs:`+base64 over the
  existing socket; sync step on connect; broadcast incremental updates.
- Awareness over `awareness:`+JSON for live cursors/presence avatars.
- Editor toolbar, slash commands, outline derived from headings.
- On save/update, recompute `searchableText` from doc text for search.
- Backend: broadcast `awareness:` messages to peers (no persistence).
- Verify: two browser tabs edit the same doc and converge; cursors visible.

### Phase 3 — Real comments (backend + frontend)
- Add `CommentService` (create, list, resolve, threaded replies) and
  `CommentController` matching the documented endpoints.
- Replace hardcoded comment panel with live anchored comments + resolve/reply.
- Notifications fired on new comment (reuse NotificationService).
- Verify: integration test (added in Phase 5) + manual.

### Phase 4 — Security hardening (backend + frontend)
- Refresh token issued as **httpOnly, Secure, SameSite=Strict cookie**;
  `/api/auth/refresh` and `/logout` read the cookie (body kept as fallback for
  transition, then removed).
- Access token returned in body, held **in memory only** (drop localStorage).
- CSRF: require a custom header (e.g. `X-DocHub-Request`) on state-changing
  endpoints when authenticated by cookie; SameSite=Strict as defense in depth.
- **WebSocket JWT auth:** handshake interceptor validates access token (query
  param or cookie); reject unauthenticated/unauthorized doc access.
- CORS `allowCredentials=true` with explicit origins.
- Frontend http client: `credentials: 'include'`, in-memory token, silent
  refresh + retry once on 401.
- Verify: integration tests for cookie refresh, CSRF rejection, WS auth.

### Phase 5 — Testcontainers integration tests (backend)
- Testcontainers Postgres + Redis base test config.
- Integration coverage: magic-link auth round-trip, workspace RBAC enforcement,
  document CRUD + archive/restore/duplicate, comments, search, version restore.
- Verify: `./gradlew test` green with containers.

### Phase 6 — One-command runnable (infra)
- Root `compose.yaml`: Postgres + Redis + backend + frontend (nginx) wired
  together with healthchecks and depends_on.
- **Seed data** on first boot: demo user, workspace, folders, sample documents
  (with Yjs content), so the app is usable immediately.
- Root `.env.example`, README quickstart (dev-link login walkthrough),
  Resend-ready instructions.
- Verify: clean `docker compose up` → log in via dev link → edit a seeded doc.

### Phase 7 — K8s/AWS artifacts (best-effort, unverifiable)
- Helm chart or raw K8s manifests (deployments, services, ingress, secrets,
  configmaps) + a CI workflow (build/test/image push).
- Clearly labeled "not verified in a live cluster."

## Cross-cutting

- Keep backend hexagonal module conventions; keep frontend feature-folder
  conventions.
- Update `docs/*` (PROGRESS, AI_CONTEXT, API_REFERENCE, SESSION_LOG) as phases
  land; fix the stale "no auth/entities" contradiction in AI_CONTEXT.md.
- TDD where it fits (backend services, comment logic); manual multi-tab smoke
  for realtime editing.

## Out of scope (YAGNI for now)

- OpenSearch (Postgres FTS stays).
- Email/push notification adapters beyond in-app + Resend.
- Avatar upload storage.
- Distributed tracing.
