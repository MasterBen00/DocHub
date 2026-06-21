# DocHub Completion Implementation Plan

> **For agentic workers:** Use superpowers:executing-plans to implement this plan
> phase-by-phase. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Take DocHub from ~78% to a complete, modern, self-hostable collaborative
document app: modern Linear/Vercel UI, TipTap+Yjs realtime editor, real comments,
cookie-based auth hardening, Testcontainers tests, and one-command Docker Compose.

**Architecture:** Vue 3 + Tailwind v4 + shadcn-vue frontend; Spring Boot hexagonal
backend; Postgres (source of truth) + Redis (presence/sessions). Yjs CRDT over the
existing `yjs:` base64 WebSocket protocol.

**Tech Stack:** Vue 3, TypeScript, Vite, Pinia, Tailwind CSS v4, shadcn-vue/reka-ui,
TipTap v2, Yjs; Java 25, Spring Boot 4, Spring Security, JPA, Redis, Flyway,
Testcontainers; Docker Compose.

---

## Phase 0 — Foundation & cleanup (frontend)

**Files:**
- Delete: `src/components/HelloWorld.vue`, `TheWelcome.vue`, `WelcomeItem.vue`,
  `components/__tests__/HelloWorld.spec.ts`, `components/icons/*`,
  `stores/counter.ts`, `views/HomeView.vue`, `views/AboutView.vue`
- Modify: `package.json` (deps), `vite.config.ts` (tailwind plugin, path alias for shadcn),
  `src/assets/main.css` (Tailwind + theme tokens), `src/main.ts`
- Create: `components.json` (shadcn-vue), `src/lib/utils.ts` (cn helper),
  `src/assets/base.css` → replaced by tokens

- [ ] Install deps: `tailwindcss @tailwindcss/vite`, shadcn-vue init (reka-ui, class-variance-authority, clsx, tailwind-merge, lucide-vue-next), `@vueuse/core`
- [ ] Add `@tailwindcss/vite` to `vite.config.ts` plugins
- [ ] Replace `src/assets/main.css` with `@import "tailwindcss"` + dark-first CSS variable theme (Linear/Vercel palette: near-black bg, zinc surfaces, indigo/violet accent, subtle borders)
- [ ] Delete starter cruft files; remove their imports/routes
- [ ] `pnpm build && pnpm type-check` → green

## Phase 1 — Modern UI (frontend)

**Files:**
- Create: `src/components/ui/*` (shadcn: button, input, dialog, dropdown-menu,
  command, avatar, badge, skeleton, sonner/toast, tooltip, separator, scroll-area)
- Create: `src/components/layout/AppSidebar.vue`, `AppTopbar.vue`, `CommandPalette.vue`
- Create: `src/components/common/EmptyState.vue`, `LoadingState.vue`, `ErrorState.vue`
- Rewrite: `src/App.vue`, all `src/views/*.vue`

- [ ] Generate shadcn-vue components listed above
- [ ] Build `AppSidebar` (workspaces switcher, folder tree, favorites, nav) + `AppTopbar` (search trigger, notifications bell, user menu)
- [ ] Build `CommandPalette` (⌘K) using shadcn command: navigate, create doc, jump to doc, search
- [ ] Rewrite `App.vue` to compose shell + `<RouterView>` with auth-gated layout
- [ ] Rewrite each view with shadcn components + skeleton/empty/error states + sonner toasts
- [ ] Update `e2e/vue.spec.ts` to match new UI
- [ ] `pnpm build`, `pnpm test:e2e` → green

## Phase 2 — TipTap + Yjs editor (frontend + small backend)

**Files:**
- Install: `@tiptap/vue-3 @tiptap/starter-kit @tiptap/extension-collaboration @tiptap/extension-collaboration-cursor @tiptap/extension-placeholder @tiptap/extension-table* @tiptap/extension-image yjs`
- Create: `src/features/collaboration/YjsWebsocketProvider.ts`, `src/features/collaboration/useCollaborativeDoc.ts`
- Create: `src/components/editor/DocumentEditor.vue`, `EditorToolbar.vue`, `EditorOutline.vue`, `PresenceAvatars.vue`
- Rewrite: `src/views/DocumentEditorView.vue`
- Modify backend: `DocumentCollaborationHandler.java` (broadcast `awareness:` msgs), `DocumentService` (recompute searchableText)

- [ ] `YjsWebsocketProvider`: connect to `/ws/documents/{id}`, send Y.encodeStateAsUpdate on open, encode updates `yjs:`+base64, decode incoming, send/recv `awareness:`+JSON for cursors
- [ ] `DocumentEditor.vue`: TipTap with StarterKit (no history), Collaboration(ydoc), CollaborationCursor(provider+user), tables/code/image/placeholder
- [ ] `EditorToolbar` (marks/blocks), slash command menu, `EditorOutline` from headings, `PresenceAvatars` from awareness
- [ ] Backend: broadcast `awareness:` to peers without persisting; on `yjs:` keep persisting state and update `searchableText` from extracted text
- [ ] Verify: two tabs editing one doc converge; remote cursors visible

## Phase 3 — Real comments (backend + frontend)

**Files:**
- Create: `comment/application/CommentService.java`, `comment/api/CommentController.java`
- Modify: `CommentDtos.java` as needed; `NotificationService` call on new comment
- Create frontend: `src/features/comments/comments.api.ts`, `src/components/editor/CommentsPanel.vue`
- Modify: `DocumentEditorView.vue` to use real comments

- [ ] `CommentService`: list (threaded), create (with optional anchor + parent), resolve; authorization via workspace membership
- [ ] `CommentController`: GET/POST `/api/documents/{id}/comments`, POST `.../{commentId}/resolve`
- [ ] Fire notification to document collaborators on new comment
- [ ] Frontend `comments.api.ts` + `CommentsPanel.vue` (list, add, reply, resolve)
- [ ] Verify via Phase 5 integration test + manual

## Phase 4 — Security hardening (backend + frontend)

**Files:**
- Modify: `AuthController.java`, `AuthService.java`, `AuthDtos.java`, `SecurityConfig.java`
- Create: `common/security/CookieProperties.java`, `common/security/CsrfHeaderFilter.java`
- Modify: WS config to add handshake JWT interceptor (`CollaborationWebSocketConfig.java`)
- Modify frontend: `src/lib/api/http.ts`, `src/stores/auth.ts`, `auth.api.ts`

- [ ] Issue refresh token as `Set-Cookie` httpOnly/Secure/SameSite=Strict (path `/api/auth`); `/refresh` + `/logout` read cookie
- [ ] Return access token in body only; frontend holds it in memory (drop localStorage for tokens)
- [ ] CSRF: require `X-DocHub-Request: 1` header on authenticated state-changing endpoints (filter), set by http client
- [ ] CORS `allowCredentials=true`, explicit origins from config
- [ ] WS handshake interceptor: validate access token (query `?access_token=` or cookie), attach user, authorize document access
- [ ] Frontend http client: `credentials:'include'`, attach CSRF header, silent refresh + single retry on 401
- [ ] Verify: integration tests for cookie refresh, CSRF 403, WS auth reject

## Phase 5 — Testcontainers integration tests (backend)

**Files:**
- Modify: `build.gradle` (testcontainers BOM, junit-jupiter, postgresql, spring-boot-testcontainers)
- Create: `src/test/java/.../support/IntegrationTest.java` (base: `@SpringBootTest`, `@Testcontainers`, Postgres+Redis containers, dynamic properties)
- Create: integration tests for auth, workspace RBAC, document, comment, search, version

- [ ] Base `IntegrationTest` with shared Postgres + Redis containers + `@DynamicPropertySource`
- [ ] `AuthFlowIntegrationTest`: request magic link (dev), verify, refresh via cookie, sessions, logout
- [ ] `WorkspaceRbacIntegrationTest`: role enforcement (Viewer cannot invite, etc.)
- [ ] `DocumentIntegrationTest`: create/get/update/archive/restore/duplicate/favorite
- [ ] `CommentIntegrationTest`, `SearchIntegrationTest`, `VersionRestoreIntegrationTest`
- [ ] `./gradlew test` green

## Phase 6 — One-command runnable (infra)

**Files:**
- Create: root `compose.yaml`, root `.env.example`
- Create: `DocHub-Backend/.../config/DevSeedRunner.java` (profile `seed`) or Flyway `R__seed.sql` (dev only)
- Modify: root `README.md`, `DocHub-Web/.env` handling (`VITE_API_BASE_URL`), nginx proxy for `/api` + `/ws`

- [ ] Root `compose.yaml`: postgres, redis, backend (build), web (build, nginx) with healthchecks + depends_on
- [ ] Nginx proxies `/api` and `/ws` to backend so the web origin is single-origin (simplifies cookies/CORS)
- [ ] Seed demo user + workspace + folders + sample docs (with Yjs state) on first boot (idempotent)
- [ ] README quickstart: `docker compose up`, open app, dev-link login walkthrough, Resend key instructions
- [ ] Verify: clean `docker compose up` → login via dev link → edit a seeded doc

## Phase 7 — K8s/AWS artifacts (best-effort, unverifiable)

**Files:**
- Create: `deploy/k8s/*.yaml` (namespace, postgres, redis, backend, web, ingress, secrets, configmap)
- Create: `.github/workflows/ci.yml` (build+test backend & frontend, build images)

- [ ] K8s manifests with resource limits, probes, ingress TLS placeholder
- [ ] CI workflow building/testing both projects
- [ ] README "Cloud deploy" section labeled NOT verified in a live cluster

---

## Self-review notes

- Spec coverage: all 5 gaps + "complete app" + "modern UI" mapped to phases 0–7.
- CSRF header name (`X-DocHub-Request`) consistent between filter (P4) and http client (P4).
- Yjs `yjs:`/`awareness:` prefixes consistent between provider (P2) and backend (P2/P4).
- Single-origin via nginx (P6) intentionally simplifies the cookie/CORS work from P4.
