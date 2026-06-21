# AI Context

CollabDoc is a SaaS collaborative document editor being built in phases. The current date of this work session is 2026-06-20.

## Current Goal

Build a portfolio-grade application with Java 25/Spring Boot 4 backend and Vue 3/TypeScript frontend. The app must support passwordless authentication, workspaces, nested folders, documents, real-time Yjs collaboration, comments, notifications, version history, search, audit logs, and production-ready documentation.

## Current Folder Structure

- `DocHub-Backend`: Spring Boot backend project.
- `DocHub-Web`: Vue frontend project.
- `docs`: required project documentation and handoff files.

## Backend State

The backend is a Gradle Spring Boot project using the existing Gradle 9.5.1 wrapper. The Java package remains `com.developer.dochubbackend`.

Important backend files:

- `build.gradle`: Java 25, Spring Boot 4.1.0, Spring Security, WebMVC, WebSocket, JPA, Redis, Flyway, PostgreSQL, Lombok, MapStruct, springdoc.
- `settings.gradle`: Gradle root project name. It must stay `DocHub-Backend` to match the backend folder name.
- `src/main/resources/application.yml`: environment-driven configuration for PostgreSQL, Redis, OpenAPI, and auth settings.
- `compose.yaml`: local PostgreSQL and Redis.
- PostgreSQL uses the Postgres 18-compatible volume mount at `/var/lib/postgresql`.
- `Dockerfile`: backend container build.
- `.env.example`: local backend environment variable template.
- `src/main/resources/db/migration/V1__initial_collabdoc_schema.sql`: initial schema.
- `common/api/ApiErrorResponse.java`: standard error envelope.
- `common/api/PageResponse.java`: pagination envelope.
- `common/web/GlobalExceptionHandler.java`: validation and unexpected error handling.
- `config/SecurityConfig.java`: currently permits health/platform/openapi/docs and requires auth for everything else.
- `config/OpenApiConfig.java`: API metadata.
- `platform/api/PlatformController.java`: public `/api/health` and `/api/platform`.
- `src/test/java/com/developer/dochubbackend/platform/api/PlatformControllerTest.java`: narrow Phase 1 unit test that does not require PostgreSQL.

Backend architectural convention:

- Use DDD/hexagonal modules by feature.
- Put domain concepts in `feature/domain`.
- Put use cases and ports in `feature/application`.
- Put adapters in `feature/infrastructure`.
- Put REST/WebSocket controllers in `feature/api`.
- Keep JPA entities out of domain objects unless there is a clear, intentional exception.

## Frontend State

The frontend was the default Vue starter. It now has a CollabDoc application shell with route-level views.

Important frontend files:

- `src/App.vue`: sidebar shell and navigation.
- `src/router/index.ts`: dashboard, workspace, document editor, notifications, settings.
- `src/views/DashboardView.vue`: main workspace dashboard.
- `src/views/WorkspaceView.vue`: folder/member placeholder screen.
- `src/views/DocumentEditorView.vue`: TipTap + Yjs collaborative editor (toolbar, outline, presence, comments, version history).
- `src/features/collaboration/YjsWebsocketProvider.ts`: custom Yjs provider over the `yjs:`/`awareness:` WebSocket protocol.
- `src/components/ui/*`: shadcn-vue components. `src/components/layout/*`: app shell, sidebar, ⌘K command palette.
- Stack now includes Tailwind CSS v4, shadcn-vue (reka-ui), TipTap v3, and Yjs. Auth uses an in-memory access token + httpOnly refresh cookie.
- `src/views/NotificationsView.vue`: notification inbox placeholder.
- `src/views/SettingsView.vue`: profile/session placeholder.
- `src/stores/workspace.ts`: initial Pinia workspace store.
- `src/lib/api/http.ts`: minimal fetch wrapper.
- `src/features/platform`: platform API/types.

Frontend convention:

- Use feature-based folders under `src/features`.
- Keep route screens in `src/views`.
- Keep reusable API helpers in `src/lib/api`.
- Prefer Composition API and typed stores/composables.
- UI should feel like a dense, useful SaaS workspace, not a marketing site.

## Completed Features

- Phase 1 foundation started.
- Documentation system initialized.
- Backend Gradle build descriptor added.
- Initial schema for auth, workspaces, documents, versions, comments, notifications, and activity logs added.
- Docker Compose for PostgreSQL and Redis added.
- Baseline REST endpoints and OpenAPI config added.
- Frontend shell and main app routes added.
- Dockerfiles added for backend and frontend.
- Passwordless auth implemented with magic links, hashed tokens, JWT access tokens, refresh sessions, logout, logout-all, session listing, Redis rate limiting, audit logging, and Resend/dev-link email adapter.
- Workspaces and workspace members implemented with RBAC.
- Folders, documents, favorites, archive/restore/duplicate, versions, comments, notifications, activity, and search implemented.
- WebSocket collaboration endpoint implemented at `/ws/documents/{documentId}` with Redis presence and Yjs payload persistence hook.
- Frontend login, magic-link verification, route guard, workspace/document loading, document editing, notifications, and settings sessions are wired to APIs.

## Pending Features

The five major completion items are done (see `PROGRESS.md`). Remaining depth work:

1. Anchored (text-range) comments — backend stores `anchorJson`; UI uses
   document-level threads for now.
2. WebSocket document-level membership authorization (handshake authenticates
   the user via `access_token` query param; per-document membership is enforced
   on REST but not yet on the socket).
3. Redis pub/sub fan-out for multi-node WebSocket scaling.
4. Verify the Kubernetes manifests against a real cluster.

## Known Issues

- Seeded sample documents open empty in the editor (their card previews come from
  the `searchableText` field; the seed does not populate Yjs binary state).
  User-created documents persist content normally.
- Comment anchors use absolute ProseMirror positions captured at comment time;
  under heavy concurrent editing they can drift (no Yjs relative-position mapping
  yet). The quoted snippet is always preserved.
- K8s manifests under `deploy/k8s` are unverified in a live cluster.

## Verification Status

- Frontend `pnpm build`: passed.
- Frontend `pnpm test:unit -- --run`: passed.
- Frontend `pnpm test:e2e`: passed after installing Playwright browsers.
- Backend `.\gradlew.bat test`: passed.
- Backend `docker build -t dochub-backend:phase1 .`: passed.
- Backend `PORT=18080 .\gradlew.bat bootRun` with local Docker Compose PostgreSQL/Redis: passed; `/api/health` returned `ok`.
- Backend smoke flow passed: magic-link request, magic-link verification, workspace list, document create, document read.
- Backend `docker build -t dochub-backend:phase10 .`: passed.
- Frontend `docker build -t dochub-web:phase10 .`: passed after adding `DocHub-Web/.dockerignore`.

## Technical Debt

- Default Vue starter files still exist in `src/components` and old `HomeView.vue` / `AboutView.vue`; they are not routed and can be removed in a cleanup task.
- The initial user request text mentioned Maven, but the user later corrected the project to Gradle. Keep Gradle unless the user changes direction again.
- If backend startup fails with `Connection to localhost:5432 refused`, run `docker compose up -d` from `DocHub-Backend`.
- If backend startup fails because port `8080` is already in use, set `PORT`, for example `$env:PORT='18080'`.
