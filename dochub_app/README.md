# DocHub — Flutter app

Native Android & iOS client for [DocHub](../README.md). Talks to the same backend
as the web app via the native auth mode (`X-DocHub-Client: native`).

## Features

- Passwordless sign-in (magic link; one-tap in dev mode).
- Workspace switcher + document list with filter, favorites, archive/duplicate.
- Document view with a full **collaborative editor** (embedded web editor) with
  rich text + real-time collaboration.
- Threaded **comments** (add, **reply**, resolve).
- **Notifications** inbox with unread badge.
- **Profile** (edit display name, **upload avatar**, sign out).
- Magic-link **deep links** (`dochub://` scheme) + branded splash.

Verified here: `flutter analyze` (clean), `flutter test` (11 passing), and
`flutter build apk --debug` (builds). A live device/emulator run and iOS build
(needs macOS) are your step.

## Architecture

Feature-first, with Riverpod + go_router + Dio:

```
lib/
├── core/            config, theme, secure storage, Dio (auth interceptor), router
├── features/
│   ├── auth/        magic-link login, deep links, token/session controller
│   ├── workspaces/  workspace model + repository
│   ├── documents/   list/home controller, document view, WebView editor
│   ├── comments/    comment thread + actions
│   ├── notifications/
│   └── profile/
├── shared/widgets/  avatar, async-value view
├── app.dart         MaterialApp.router + deep-link handling
└── main.dart        ProviderScope entry
```

- **Auth:** access token in memory, refresh token in `flutter_secure_storage`.
  A Dio interceptor adds the bearer token and refreshes once on `401`.
- **Editor:** the collaborative editor is the web editor in a `WebView`,
  authenticated by injecting the refresh-token cookie (single-origin deploys).
- **State:** Riverpod `AsyncNotifier`/`FutureProvider`; no code-gen required.

## Run it

1. Start the backend (from the repo root): `docker compose up --build`.
2. Point the app at your backend and run:

```bash
flutter pub get

# Android emulator (reaches the host's compose stack via 10.0.2.2 — the default)
flutter run

# iOS simulator / desktop (host is localhost)
flutter run --dart-define=API_BASE_URL=http://localhost:8088

# A real device or remote backend
flutter run --dart-define=API_BASE_URL=https://api.yourdomain.com
```

In dev (no email configured), tap **Send magic link → Continue to DocHub** to
sign in instantly. Use `demo@dochub.local` to see the seeded workspace.

> On Windows, building plugin-based apps requires **Developer Mode** (symlink
> support): run `start ms-settings:developers` and enable it, or build on macOS/Linux.

## Configuration

| Define | Default | Purpose |
| --- | --- | --- |
| `API_BASE_URL` | `http://10.0.2.2:8088` | Backend origin (REST + WebSocket) |
| `WEB_BASE_URL` | = `API_BASE_URL` | Web app origin for the embedded editor |

Cleartext HTTP is allowed only for local dev hosts (Android
`network_security_config.xml`, iOS `NSAllowsLocalNetworking`). Production uses HTTPS.

## Optional: push notifications & magic-link deep links

- **Push (FCM):** add Firebase (`flutter pub add firebase_core firebase_messaging`,
  `google-services.json` / `GoogleService-Info.plist`), obtain the device token,
  and call `NotificationRepository.registerDevice(token, platform)` after login.
  The backend sends pushes when `FCM_SERVER_KEY` is configured.
- **Deep links:** the app already parses `?token=` from incoming links
  (`app_links`). To open email magic links directly in the app, add an Android
  `intent-filter` / iOS associated-domains entry for your domain. Until then, dev
  mode's one-tap sign-in covers local use.

See [../docs/FLUTTER_INTEGRATION.md](../docs/FLUTTER_INTEGRATION.md) for the full
backend API contract.
