# DocHub

**A production-grade, real-time collaborative document workspace** — a focused blend
of Google Docs, Notion, and Confluence. Write rich documents, edit them together
live (CRDT-backed, with cursors and presence), comment on specific passages,
organize them in workspaces and folders, search, and roll back to any version.

Built with **Java 25 / Spring Boot 4**, **Vue 3 + TypeScript**, **PostgreSQL**,
**Redis**, and **Yjs**. Passwordless auth. Dark, keyboard-driven UI. One command
to run.

![Dashboard](docs/screenshots/dashboard.png)

---

## Table of contents

- [Features](#features)
- [Screenshots](#screenshots)
- [Tech stack](#tech-stack)
- [Quick start (one command)](#quick-start-one-command)
- [Using the app](#using-the-app)
- [Local development](#local-development)
- [Tests](#tests)
- [Configuration](#configuration)
- [Production checklist](#production-checklist)
- [Deployment](#deployment)
  - [Generic VPS (Docker)](#deploy-on-a-vps-docker--any-cloud-vm)
  - [AWS](#deploy-on-aws)
  - [Azure](#deploy-on-azure)
  - [Vercel (frontend) + backend host](#deploy-on-vercel-frontend--separate-backend)
  - [Kubernetes](#deploy-on-kubernetes)
- [Project structure](#project-structure)
- [Documentation](#documentation)

---

## Features

- **Passwordless authentication** — email magic links. Short-lived JWT access
  tokens held only in memory; refresh tokens in `httpOnly` + `SameSite` cookies;
  CSRF protection; session listing and revoke (including "sign out everywhere").
- **Workspaces & RBAC** — Owner / Admin / Editor / Viewer roles with enforced
  permissions and member invites.
- **Documents & folders** — nested folders, favorites, archive / restore /
  duplicate.
- **Real-time collaborative editor** — TipTap rich text bound to a **Yjs CRDT**:
  conflict-free concurrent editing, **live remote cursors and presence avatars**,
  headings outline, slash-free formatting toolbar.
- **Anchored comments** — select any passage and comment on it; the comment shows
  the quoted text and jumps you back to it. Threaded replies and resolve.
- **Rich editing** — formatting toolbar, **slash (`/`) command menu**, and
  **image upload** from your device.
- **Version history** — automatic snapshots with one-click restore.
- **Full-text search** across a workspace, plus a **⌘K command palette** for
  instant navigation and document creation.
- **Profiles** — editable display name and **avatar upload**.
- **Notifications** — in-app inbox + activity feed, with optional **email**
  (Resend) and **push** (FCM) delivery.
- **Modern UI** — dark-first, dense, keyboard-driven, built with Tailwind CSS v4 +
  shadcn-vue and the Geist typeface.
- **Mobile-ready API** — native-client auth mode for a [Flutter app](docs/FLUTTER_INTEGRATION.md).
- **Operable** — OpenAPI/Swagger docs, optional OpenTelemetry tracing, and a
  pluggable search backend.

## Screenshots

| Passwordless sign-in | Dashboard |
| --- | --- |
| ![Login](docs/screenshots/login.png) | ![Dashboard](docs/screenshots/dashboard.png) |

| Collaborative editor + anchored comments | Command palette (⌘K) |
| --- | --- |
| ![Editor](docs/screenshots/editor.png) | ![Command palette](docs/screenshots/command-palette.png) |

| Slash command menu | Profile & settings |
| --- | --- |
| ![Slash menu](docs/screenshots/editor-slash.png) | ![Settings](docs/screenshots/settings.png) |

| Workspace explorer |
| --- |
| ![Workspace](docs/screenshots/workspace.png) |

## Tech stack

| Layer | Technology |
| --- | --- |
| Frontend | Vue 3, TypeScript, Vite, Pinia, Vue Router, Tailwind CSS v4, shadcn-vue (reka-ui), TipTap v3, Yjs |
| Backend | Java 25, Spring Boot 4, Spring Security, Spring WebSocket, Spring Data JPA, Flyway, Gradle |
| Data | PostgreSQL (system of record), Redis (presence, rate limiting, sessions) |
| Realtime | Yjs CRDT over a WebSocket (`yjs:` updates + `awareness:` presence) |
| Infra | Docker, Docker Compose, nginx (single-origin reverse proxy), Kubernetes manifests, GitHub Actions CI |

---

## Quick start (one command)

**Requirements:** Docker (with Compose). Nothing else.

```bash
git clone <your-repo-url> dochub && cd dochub
cp .env.example .env        # optional — defaults work out of the box
docker compose up --build
```

Open **http://localhost:8088** and sign in with **`demo@dochub.local`**.

> Running each app individually for development, plus the full env-var/token
> reference, is in **[docs/RUNNING.md](docs/RUNNING.md)**. The mobile app lives in
> [`dochub_app/`](dochub_app/README.md).

Email isn't configured by default, so the magic link is shown **on screen** —
click it to enter a seeded demo workspace ("Acme Product Team") with sample
documents. Any other email works too and creates a fresh personal workspace.

Stop and remove everything with `docker compose down` (add `-v` to also delete
the database volume).

> 💡 **See collaboration live:** open the same document in two browser windows
> (or share the URL) and watch edits and cursors sync in real time.

## Using the app

1. **Sign in** — enter your email, click the magic link. No password.
2. **Create a document** — the `+ New document` button or `⌘K → New document`.
3. **Write** — use the toolbar for headings, lists, quotes, code, links, and
   images. The outline on the left tracks your headings.
4. **Collaborate** — share the document URL with a workspace member. You'll see
   their cursor and avatar; edits merge with no conflicts.
5. **Comment on a passage** — select text, then type in the Comments panel; the
   comment is anchored to that text. Reply in threads and resolve when done.
6. **Organize** — create folders, favorite documents (★), archive/duplicate from
   the card menu, and switch workspaces from the sidebar.
7. **Version history** — the clock icon in the editor lists snapshots; restore any.
8. **Find anything** — `⌘K` (or `Ctrl+K`) opens the command palette; full-text
   search lives in the Workspace view.
9. **Manage your account** — Settings shows your active sessions; revoke a single
   one or sign out everywhere.

## Local development

Run the apps with hot reload against Dockerized infrastructure:

```bash
# 1. Postgres + Redis
cd DocHub-Backend && docker compose up -d

# 2. Backend (http://localhost:8080)
./gradlew bootRun                 # Windows: .\gradlew.bat bootRun

# 3. Frontend (http://localhost:5173)
cd ../DocHub-Web && pnpm install && pnpm dev
```

The Vite dev server proxies `/api` and `/ws` to the backend, so the browser talks
to a **single origin** (no CORS headaches). Point it at a non-default backend port
via `VITE_DEV_API_TARGET` in `DocHub-Web/.env.local`:

```bash
# DocHub-Web/.env.local
VITE_API_BASE_URL=
VITE_DEV_API_TARGET=http://localhost:18080
```

If port `8080` is taken: `PORT=18080 ./gradlew bootRun`.
If you see `Connection to localhost:5432 refused`, start the DB stack first
(`cd DocHub-Backend && docker compose up -d`).

## Tests

```bash
cd DocHub-Backend && ./gradlew test     # JUnit + Testcontainers (real Postgres + Redis)
cd DocHub-Web && pnpm test:unit         # Vitest
cd DocHub-Web && pnpm test:e2e          # Playwright
```

The backend integration suite covers the magic-link auth flow, cookie refresh +
CSRF, RBAC enforcement, document lifecycle, search, version restore, and comments.

## Configuration

Everything has safe local defaults. Key environment variables (see `.env.example`):

| Variable | Default | Purpose |
| --- | --- | --- |
| `WEB_PORT` | `8088` | Host port for the web app |
| `PUBLIC_URL` | `http://localhost:8088` | Public origin — drives magic links and the cookie/CORS origin |
| `POSTGRES_PASSWORD` | `collabdoc` | Database password |
| `JWT_SECRET` | dev placeholder | **Token signing secret — must be changed for production** |
| `COOKIE_SECURE` | `false` | Mark the refresh cookie `Secure` (set `true` on HTTPS) |
| `SEED` | `true` | Seed the demo workspace on first boot |
| `RESEND_API_KEY` / `RESEND_FROM_EMAIL` | empty | Real email delivery for magic links + notifications (else the dev link is shown) |
| `FCM_SERVER_KEY` | empty | Firebase Cloud Messaging key for native push (else no-op) |
| `TRACING_SAMPLE_RATE` / `OTEL_EXPORTER_OTLP_ENDPOINT` | `0.0` | OpenTelemetry trace sampling + OTLP collector endpoint |

Uploaded avatars and document images are stored on a Docker volume
(`dochub-uploads`); point `COLLABDOC_STORAGE_DIR` elsewhere or swap in an
S3-backed `FileStorage` for cloud deployments.

Cross-origin deployments (frontend and API on different domains) also use
`COLLABDOC_CORS_ORIGINS` and `COLLABDOC_COOKIE_SAMESITE` — see
[Vercel deployment](#deploy-on-vercel-frontend--separate-backend).

## Production checklist

The defaults are tuned for a frictionless local run, **not** for public exposure.
Before deploying anywhere reachable:

- [ ] **`JWT_SECRET`** — set a long, random, unique value. The default
      (`dev-only-change-this-secret-for-production`) is public knowledge; leaving
      it lets anyone forge access tokens and impersonate users.
- [ ] **`COOKIE_SECURE=true`** and serve over **HTTPS** so the refresh cookie is
      only sent over TLS (it is already `httpOnly` + `SameSite`).
- [ ] **`POSTGRES_PASSWORD`** — strong password; prefer a managed database with
      automated backups.
- [ ] **`SEED=false`** — disable demo-data seeding.
- [ ] **`PUBLIC_URL`** — your real HTTPS origin.
- [ ] **Email** — configure `RESEND_API_KEY` / `RESEND_FROM_EMAIL` so the dev
      magic link is no longer surfaced in API responses.

## Mobile (Flutter)

The backend is native-client-aware: send the header `X-DocHub-Client: native` and
the auth flow returns the refresh token in the body (for secure on-device storage)
instead of a cookie — no CSRF needed. Everything else (workspaces, documents,
comments, search, versions, profile/avatar, image upload, notifications) is the
same REST API, and realtime editing uses the same WebSocket protocol.

See **[docs/FLUTTER_INTEGRATION.md](docs/FLUTTER_INTEGRATION.md)** for the full
contract: deep-link magic-link login, the Dio refresh interceptor, the
`yjs:`/`awareness:` WebSocket protocol (with WebView vs native-CRDT editor
options), and FCM push registration.

---

## Deployment

DocHub is two containers (`backend`, `web`) plus PostgreSQL and Redis. The `web`
container (nginx) serves the SPA **and reverse-proxies `/api` and `/ws` to the
backend**, so the whole app is one origin — no CORS, and the refresh cookie stays
same-site. Every target below follows the same shape.

> **Build & push images first** (most non-Compose targets need them in a registry):
> ```bash
> docker build -t <registry>/dochub-backend:<tag> ./DocHub-Backend
> docker build -t <registry>/dochub-web:<tag> ./DocHub-Web
> docker push <registry>/dochub-backend:<tag>
> docker push <registry>/dochub-web:<tag>
> ```

### Deploy on a VPS (Docker) — any cloud VM

The simplest production-like deploy (DigitalOcean, Hetzner, Linode, a bare EC2,
etc.). On a VM with Docker installed:

```bash
git clone <your-repo-url> dochub && cd dochub
cat > .env <<'EOF'
WEB_PORT=8088
PUBLIC_URL=https://docs.yourdomain.com
POSTGRES_PASSWORD=$(openssl rand -hex 16)
JWT_SECRET=$(openssl rand -hex 48)
COOKIE_SECURE=true
SEED=false
RESEND_API_KEY=...           # your Resend key
RESEND_FROM_EMAIL=DocHub <login@yourdomain.com>
EOF
docker compose up --build -d
```

Put TLS in front of the `web` container. Easiest is **Caddy** (automatic Let's
Encrypt):

```caddyfile
# /etc/caddy/Caddyfile
docs.yourdomain.com {
    reverse_proxy localhost:8088
}
```

Caddy terminates HTTPS and forwards to nginx, which already proxies `/api` and
`/ws`. Point your domain's DNS A record at the VM and you're live. (nginx/Traefik
work too — just ensure WebSocket upgrade headers are passed through for `/ws`.)

### Deploy on AWS

Two common paths:

**A. ECS on Fargate (managed containers) — recommended**

1. Push both images to **Amazon ECR**.
2. **RDS for PostgreSQL** (15+) and **ElastiCache for Redis** in your VPC.
3. Create an ECS service per image:
   - `backend` task → set `COLLABDOC_DATABASE_URL`,
     `COLLABDOC_DATABASE_USERNAME/PASSWORD`, `COLLABDOC_REDIS_HOST/PORT`,
     `COLLABDOC_AUTH_JWT_SECRET`, `COLLABDOC_APP_URL`, `COLLABDOC_COOKIE_SECURE=true`
     (pull secrets from **AWS Secrets Manager**). Container port `8080`.
   - `web` task → container port `80`. Set the backend Service hostname so
     nginx's `proxy_pass` resolves it (in the same task/namespace name it
     `backend`, or override `nginx.conf` via a config mount / rebuild).
4. Front the `web` service with an **Application Load Balancer** + **ACM**
   certificate. **Enable sticky sessions / and allow WebSocket** on the ALB
   (ALBs support WS natively; set an idle timeout ≥ 1 hour for `/ws`).
5. Point Route 53 at the ALB.

**B. EKS** — use the manifests in [`deploy/k8s`](deploy/k8s) (see
[Kubernetes](#deploy-on-kubernetes)).

> For horizontal scaling of multiple backend replicas, add Redis pub/sub fan-out
> for WebSocket messages (tracked in `docs/BACKLOG.md`). A single backend task
> scales vertically without it.

### Deploy on Azure

**Azure Container Apps (managed, recommended):**

1. Push images to **Azure Container Registry**.
2. Provision **Azure Database for PostgreSQL — Flexible Server** and **Azure
   Cache for Redis**.
3. Create two Container Apps (`backend`, `web`) in the same environment:
   - `backend`: ingress **internal**, target port `8080`, env wired to the
     managed Postgres/Redis; secrets (`COLLABDOC_AUTH_JWT_SECRET`, DB password)
     from Container Apps secrets or Key Vault. Name the app `backend` so nginx
     resolves it.
   - `web`: ingress **external**, target port `80`. Container Apps ingress
     supports HTTP/2 and **WebSockets**; bind a custom domain + managed cert.
4. Set `COLLABDOC_APP_URL` to the web app's public URL and `COLLABDOC_COOKIE_SECURE=true`.

**AKS** — use the [`deploy/k8s`](deploy/k8s) manifests.

### Deploy on Vercel (frontend) + separate backend

Vercel is ideal for the Vue SPA, but the **Spring backend cannot run on Vercel** —
it needs a long-lived process and persistent WebSocket connections, which don't
fit Vercel's serverless model. So split it:

1. **Backend** → host on a VPS, AWS, Azure, Fly.io, or Render (any option above),
   exposed at e.g. `https://api.yourdomain.com`.
2. **Frontend** → import `DocHub-Web` into Vercel. Set the build:
   - **Build command:** `pnpm build` · **Output:** `dist` · **Install:** `pnpm install`
   - **Environment variable:** `VITE_API_BASE_URL=https://api.yourdomain.com`
3. Because the frontend and API are now on **different origins**, configure the
   backend for cross-site auth:
   - `COLLABDOC_CORS_ORIGINS=https://your-app.vercel.app`
   - `COLLABDOC_COOKIE_SAMESITE=None` and `COLLABDOC_COOKIE_SECURE=true`
     (required for the refresh cookie to be sent cross-site over HTTPS)
   - `COLLABDOC_APP_URL=https://your-app.vercel.app`

   The app reads `VITE_API_BASE_URL` for both REST (`/api`) and WebSocket
   (`wss://api.yourdomain.com/ws`), and the backend already supports
   credentialed CORS.

> Prefer a single origin where possible (the Docker/VPS/cloud paths above) — it
> avoids cross-site cookies entirely and is simpler to secure.

### Deploy on Kubernetes

Template manifests live in [`deploy/k8s`](deploy/k8s) with a step-by-step guide in
[`deploy/README.md`](deploy/README.md). They cover namespace, config/secrets,
Postgres, Redis, backend, web, and an ingress with TLS.

> ⚠️ The Kubernetes manifests are a reviewed starting point but have **not** been
> applied to a live cluster — treat them as a template and review sizing,
> storage classes, and ingress annotations for your environment. The verified
> path is Docker Compose.

A GitHub Actions CI workflow ([`.github/workflows/ci.yml`](.github/workflows/ci.yml))
builds and tests both apps and builds the images on every push/PR.

---

## Project structure

```
DocHub/
├── DocHub-Backend/        # Spring Boot API (hexagonal modules by feature)
│   ├── src/main/java/.../{auth,workspace,document,comment,notification,
│   │                       activity,collaboration,platform,common,config}
│   └── compose.yaml       # local Postgres + Redis
├── DocHub-Web/            # Vue 3 SPA (feature folders, Pinia, Vue Router)
│   └── src/{views,components,features,stores,composables,lib}
├── deploy/k8s/            # Kubernetes manifests (template)
├── docs/                  # architecture, database, API, decisions, progress
├── .github/workflows/     # CI
└── compose.yaml           # full stack: postgres + redis + backend + web
```

## Documentation

**Guides**
- [`docs/RUNNING.md`](docs/RUNNING.md) — **run & configure all three apps** (env vars, tokens, ports)
- [`docs/FLUTTER_INTEGRATION.md`](docs/FLUTTER_INTEGRATION.md) — building a native Flutter client
- [`deploy/README.md`](deploy/README.md) — Kubernetes manifests & deployment
- [`DocHub-Web/README.md`](DocHub-Web/README.md) · [`dochub_app/README.md`](dochub_app/README.md) — web & mobile app readmes

**Reference**
- [`docs/PROJECT_OVERVIEW.md`](docs/PROJECT_OVERVIEW.md) — product overview
- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — system, security, and scaling architecture
- [`docs/DATABASE.md`](docs/DATABASE.md) — ER diagram and schema
- [`docs/API_REFERENCE.md`](docs/API_REFERENCE.md) — REST + WebSocket reference
- [`docs/DECISIONS.md`](docs/DECISIONS.md) — architecture decision records

**Project status & process**
- [`docs/PROGRESS.md`](docs/PROGRESS.md) — what's built (status)
- [`docs/BACKLOG.md`](docs/BACKLOG.md) — what's done and what's next
- [`docs/AI_CONTEXT.md`](docs/AI_CONTEXT.md) — handoff context for engineers/AI assistants
- [`docs/SESSION_LOG.md`](docs/SESSION_LOG.md) — change log
- [`docs/superpowers/specs/2026-06-20-dochub-completion-design.md`](docs/superpowers/specs/2026-06-20-dochub-completion-design.md) — completion design spec
- [`docs/superpowers/plans/2026-06-20-dochub-completion.md`](docs/superpowers/plans/2026-06-20-dochub-completion.md) — implementation plan
