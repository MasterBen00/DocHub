# DocHub Flutter Integration Guide

This is the API contract for building a **native DocHub client in Flutter**. The
backend is "native-aware": send the header **`X-DocHub-Client: native`** and the
auth flow switches from browser cookies to body tokens you store on-device.

Create your Flutter project anywhere (e.g. `DocHub-Mobile/` in this repo); it only
needs to reach the backend over HTTP/WebSocket.

---

## 1. Base configuration

- **Base URL:** your backend origin, e.g. `https://api.yourdomain.com` (or
  `http://10.0.2.2:8088` for the Android emulator hitting the local compose stack).
- **Always send** `X-DocHub-Client: native` on auth calls.
- Send `Authorization: Bearer <accessToken>` on all authenticated calls.
- Store the **refresh token** in `flutter_secure_storage` (Keychain/Keystore).
- Keep the **access token** in memory; refresh it on `401`.

Recommended packages: `dio` (HTTP + interceptors), `flutter_secure_storage`,
`web_socket_channel` (WS), `app_links`/`uni_links` (magic-link deep links),
`firebase_messaging` (push), `riverpod` or `bloc` (state).

## 2. Authentication (passwordless)

### Request a magic link
```
POST /api/auth/magic-link/request
{ "email": "you@company.com" }
```
The user receives an email link `https://<app>/login/verify?token=…`. Configure
that domain as a deep link so tapping it opens your app and yields the `token`.
(In dev without email, the token is returned as `devMagicLink` in the response.)

### Verify → tokens
```
POST /api/auth/magic-link/verify        Header: X-DocHub-Client: native
{ "token": "<token from the link>" }

200 → { "accessToken": "...", "refreshToken": "...", "user": { id, email, displayName, avatarUrl } }
```
Store `refreshToken` securely; keep `accessToken` in memory.

### Refresh (on 401, or at startup)
```
POST /api/auth/refresh                  Header: X-DocHub-Client: native
{ "refreshToken": "<stored refresh token>" }

200 → { "accessToken": "...", "refreshToken": "...", "user": {...} }
```
No CSRF header is needed for native refresh (that's web-only). Use a Dio
interceptor: on `401`, refresh once and retry the original request.

### Logout
```
POST /api/auth/logout                   Header: X-DocHub-Client: native
{ "refreshToken": "<stored refresh token>" }
```
Then clear secure storage. `GET /api/auth/sessions` lists active sessions;
`POST /api/auth/logout-all` revokes them all.

## 3. Core REST API

All require `Authorization: Bearer`. JSON in/out.

| Area | Endpoints |
| --- | --- |
| Workspaces | `GET /api/workspaces` · `POST /api/workspaces` · `GET/POST /api/workspaces/{id}/members` · `GET /api/workspaces/{id}/activity` |
| Folders/Docs | `GET/POST /api/workspaces/{id}/folders` · `GET/POST /api/workspaces/{id}/documents` · `GET /api/workspaces/{id}/search?q=` |
| Document | `GET /api/documents/{id}` · `PUT /api/documents/{id}` · `POST .../archive\|restore\|duplicate\|favorite` |
| Versions | `GET /api/documents/{id}/versions` · `POST .../versions/{versionId}/restore` |
| Comments | `GET/POST /api/documents/{id}/comments` · `POST .../comments/{commentId}/resolve` |
| Images | `POST /api/documents/{id}/images` (multipart `file`) → `{ url }` |
| Profile | `GET /api/users/me` · `PUT /api/users/me` `{displayName}` · `POST /api/users/me/avatar` (multipart `file`) |
| Notifications | `GET /api/notifications` · `POST /api/notifications/{id}/read` |

Served images/avatars are at `GET /api/files/{key}` (public; no auth header needed —
load them directly in `Image.network('<base>/api/files/<key>')`).

Full, browsable API: **`GET /api/docs`** (Swagger UI) and **`GET /api/openapi`**
(OpenAPI JSON — feed it to a Dart client generator if you like).

## 4. Real-time collaborative editing

The editor syncs over one WebSocket using a tiny text protocol:

```
WS  /ws/documents/{documentId}?access_token=<accessToken>
→ send/receive  "yjs:<base64>"        Yjs document update/state
→ send/receive  "awareness:<base64>"  cursor/presence updates
```
On connect, the server replays the stored document state. The handshake is
rejected (401/403) if the token is invalid or the user isn't a workspace member.

**Two ways to do the editor in Flutter:**

1. **WebView (fastest):** embed the existing web editor with `webview_flutter`,
   pointing at `<base>/documents/{id}` and injecting the session. You reuse the
   full TipTap+Yjs editor, cursors, comments — zero CRDT work. Recommended first.
2. **Native CRDT:** use the Rust `yrs` (Yjs port) via `flutter_rust_bridge` plus a
   Flutter rich-text widget, speaking the same `yjs:`/`awareness:` frames over
   `web_socket_channel`. More work; do this only if you need a fully native editor.

For browsing/reading/commenting (no live CRDT), the REST API alone is enough —
`GET /api/documents/{id}` returns the latest plain-text `content`.

## 5. Push notifications (FCM)

1. Set up Firebase + `firebase_messaging`, obtain the device FCM token.
2. Register it after login:
   ```
   POST /api/notifications/devices
   { "token": "<fcm-device-token>", "platform": "android" | "ios" }
   ```
3. The backend sends a push on workspace events (e.g. new comment) **when the
   server is configured with `COLLABDOC_PUSH_FCM_SERVER_KEY`**. Without that key
   the registration still succeeds and is stored; no push is delivered.

## 6. Minimal Dio setup (sketch)

```dart
final dio = Dio(BaseOptions(baseUrl: baseUrl, headers: {'X-DocHub-Client': 'native'}));

dio.interceptors.add(InterceptorsWrapper(
  onRequest: (o, h) { if (accessToken != null) o.headers['Authorization'] = 'Bearer $accessToken'; h.next(o); },
  onError: (e, h) async {
    if (e.response?.statusCode == 401 && !e.requestOptions.path.contains('/auth/')) {
      final ok = await refresh();          // POST /api/auth/refresh with stored refreshToken
      if (ok) return h.resolve(await dio.fetch(e.requestOptions));
    }
    h.next(e);
  },
));
```

## 7. Notes

- The backend already enables credentialed CORS — but native apps don't need CORS;
  it's only relevant for browser frontends.
- Tokens: access token TTL is short (default 15 min); rely on the refresh
  interceptor. Refresh tokens last 30 days by default.
- Everything here is verified against the running backend except live push
  delivery (needs your FCM server key) and the native-CRDT editor option.
