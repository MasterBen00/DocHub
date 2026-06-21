# Running & Configuring DocHub (all three apps)

DocHub is three apps that share one backend API:

| App | Folder | Stack | Talks to |
| --- | --- | --- | --- |
| **Backend** | `DocHub-Backend` | Java 25 / Spring Boot 4, PostgreSQL, Redis | — |
| **Web** | `DocHub-Web` | Vue 3 + Vite | Backend (REST + WebSocket) |
| **Mobile** | `dochub_app` | Flutter (Android/iOS) | Backend (REST + WebSocket) |

Auth is passwordless (magic link). Access tokens are short-lived JWTs sent as
`Authorization: Bearer …`. Refresh tokens are stored as an **httpOnly cookie**
(web) or in **secure device storage** (mobile) — you never set those by hand.

---

## 0. Fastest path — backend + web in one command

From the repo root (requires Docker):

```bash
cp .env.example .env        # optional; defaults work
docker compose up --build
```

Open **http://localhost:8088**, sign in with **`demo@dochub.local`**, and click the
on-screen dev magic link. Then run the mobile app (section 3) pointing at `:8088`.

Stop with `docker compose down` (add `-v` to wipe the database/uploads volumes).

---

## 1. Backend (`DocHub-Backend`)

### Run it for development
```bash
cd DocHub-Backend
docker compose up -d          # starts PostgreSQL (5432) + Redis (6379)
./gradlew bootRun             # API on http://localhost:8080   (Windows: .\gradlew.bat bootRun)
```
Health check: `curl http://localhost:8080/api/health` → `{"status":"ok"}`.
API docs (Swagger): http://localhost:8080/api/docs.

If port 8080 is busy: `PORT=18080 ./gradlew bootRun`.

### Configuration (environment variables)

Set these as environment variables (they override `src/main/resources/application.yml`).
In Docker Compose they're wired in `compose.yaml` / `.env`.

| Variable | Default | What it does |
| --- | --- | --- |
| `PORT` | `8080` | HTTP port |
| `COLLABDOC_DATABASE_URL` | `jdbc:postgresql://localhost:5432/collabdoc` | Postgres JDBC URL |
| `COLLABDOC_DATABASE_USERNAME` / `COLLABDOC_DATABASE_PASSWORD` | `collabdoc` / `collabdoc` | DB credentials |
| `COLLABDOC_REDIS_HOST` / `COLLABDOC_REDIS_PORT` | `localhost` / `6379` | Redis connection |
| `COLLABDOC_APP_URL` | `http://localhost:5173` | Public web URL — used to build magic links and the cookie origin |
| `COLLABDOC_AUTH_JWT_SECRET` | dev placeholder | **Token signing secret — change for any real deployment** |
| `COLLABDOC_COOKIE_SECURE` | `false` | Mark the refresh cookie `Secure` (set `true` on HTTPS) |
| `COLLABDOC_COOKIE_SAMESITE` | `Strict` | Refresh cookie SameSite (`None` for cross-origin web frontends) |
| `COLLABDOC_CORS_ORIGINS` | localhost dev origins | Allowed browser origins (comma-separated) |
| `COLLABDOC_SEED_ENABLED` | `false` (app) / `true` (compose) | Seed the demo workspace on first boot |
| `COLLABDOC_STORAGE_DIR` | `./data/uploads` | Where avatars/document images are stored on disk |
| `RESEND_API_KEY` | empty | Resend API key — enables real email for magic links + notifications |
| `RESEND_FROM_EMAIL` | `DocHub <login@dochub.local>` | From address for emails |
| `COLLABDOC_PUSH_FCM_SERVER_KEY` | empty | Firebase Cloud Messaging key — enables native push |
| `TRACING_SAMPLE_RATE` | `0.0` | OpenTelemetry trace sample rate (`>0` to enable) |
| `OTEL_EXPORTER_OTLP_ENDPOINT` | `http://localhost:4318/v1/traces` | OTLP collector endpoint for traces |

### Tokens & secrets — what to get and where

- **`COLLABDOC_AUTH_JWT_SECRET`** — any long random string (`openssl rand -hex 48`).
  Required for production; the default is public knowledge.
- **`RESEND_API_KEY` / `RESEND_FROM_EMAIL`** — from <https://resend.com> (API
  Keys; verify a sending domain). Leave blank in dev to get the on-screen link.
- **`COLLABDOC_PUSH_FCM_SERVER_KEY`** — Firebase Console → Project Settings →
  Cloud Messaging → Server key. Only needed for mobile push.
- **Access / refresh tokens** — issued automatically by the backend; never set manually.

### Tests
```bash
./gradlew test     # JUnit + Testcontainers (spins up real Postgres + Redis via Docker)
```

---

## 2. Web app (`DocHub-Web`)

### Run it for development
```bash
cd DocHub-Web
pnpm install
pnpm dev           # http://localhost:5173
```
The Vite dev server **proxies `/api` and `/ws` to the backend**, so the browser
uses a single origin (no CORS, cookies just work).

### Configuration

Create `DocHub-Web/.env.local` (git-ignored):

| Variable | Default | What it does |
| --- | --- | --- |
| `VITE_API_BASE_URL` | empty (same-origin via proxy) | Backend origin. Leave empty for the proxy; set to a full URL for a cross-origin/cloud backend |
| `VITE_DEV_API_TARGET` | `http://localhost:8080` | Where the dev proxy forwards `/api` and `/ws` |

Example for a backend on port 18080:
```bash
# DocHub-Web/.env.local
VITE_API_BASE_URL=
VITE_DEV_API_TARGET=http://localhost:18080
```

Production builds (`pnpm build`) use `.env.production` (`VITE_API_BASE_URL=` →
same-origin; nginx proxies in the container).

### Tests
```bash
pnpm test:unit      # Vitest
pnpm test:e2e       # Playwright
```

---

## 3. Mobile app (`dochub_app`)

Requires the [Flutter SDK](https://docs.flutter.dev/get-started/install) and an
Android emulator / iOS simulator (or a physical device).

### Run it
```bash
cd dochub_app
flutter pub get

# Android emulator → reaches the host's backend via 10.0.2.2 (this is the default)
flutter run

# iOS simulator / desktop → host is localhost
flutter run --dart-define=API_BASE_URL=http://localhost:8088

# Physical device or remote backend
flutter run --dart-define=API_BASE_URL=https://api.yourdomain.com
```

Sign in with `demo@dochub.local` → **Send magic link → Continue to DocHub**
(dev mode signs you in without email).

### Configuration (compile-time `--dart-define`)

| Define | Default | What it does |
| --- | --- | --- |
| `API_BASE_URL` | `http://10.0.2.2:8088` | Backend origin (REST + WebSocket) |
| `WEB_BASE_URL` | = `API_BASE_URL` | Web origin for the embedded collaborative editor |

> **Why `10.0.2.2`?** That's how the Android emulator reaches your computer's
> `localhost`. iOS simulators use `localhost` directly; physical devices need
> your machine's LAN IP or a deployed backend.

### Tokens & auth on mobile
- Mobile uses **native auth mode** automatically (`X-DocHub-Client: native`
  header). The refresh token is returned in the response body and stored in the
  device keystore (`flutter_secure_storage`); the access token stays in memory.
  Nothing to configure.
- **Push (optional):** add Firebase to the app and set the backend's
  `COLLABDOC_PUSH_FCM_SERVER_KEY`. See `dochub_app/README.md` → "push".

### Tests & build
```bash
flutter analyze     # static analysis
flutter test        # unit tests
flutter build apk --debug          # Android debug build
flutter build ios --debug          # iOS (requires macOS + Xcode)
```

---

## 4. How the apps connect (auth & headers, at a glance)

| Concern | Web | Mobile |
| --- | --- | --- |
| Access token | in memory, `Authorization: Bearer` | in memory, `Authorization: Bearer` |
| Refresh token | httpOnly cookie (`dochub_refresh`) | secure storage; sent in request body |
| Client mode header | — | `X-DocHub-Client: native` |
| CSRF header (cookie calls) | `X-DocHub-Request: 1` | not needed (no cookie) |
| WebSocket auth | `?access_token=<jwt>` | `?access_token=<jwt>` |

All of the above is handled by the apps automatically — you only ever set the
**server-side** env vars in section 1.

---

## 5. Troubleshooting

- **`Connection refused :5432`** — start the DB: `cd DocHub-Backend && docker compose up -d`.
- **Port 8080 in use** — run the backend on another port (`PORT=18080 …`) and set
  `VITE_DEV_API_TARGET` / `API_BASE_URL` accordingly.
- **Mobile can't reach the backend** — Android emulator must use `10.0.2.2`, not
  `localhost`; a physical device needs your LAN IP or a deployed URL.
- **Login email never arrives** — that's expected without `RESEND_API_KEY`; use
  the on-screen dev magic link.
- **Cross-origin web deploy (e.g. Vercel)** — set `COLLABDOC_CORS_ORIGINS`,
  `COLLABDOC_COOKIE_SAMESITE=None`, `COLLABDOC_COOKIE_SECURE=true` on the backend
  and `VITE_API_BASE_URL` on the frontend (see the root `README.md`).
