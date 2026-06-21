# CollabDoc Architecture

## System Architecture

CollabDoc is split into a Spring Boot API and a Vue SPA. PostgreSQL is the system of record. Redis supports session state, rate limiting, online status, collaboration presence, and future WebSocket fan-out. The frontend communicates with the backend through REST for durable workflows and WebSocket channels for collaborative editing.

## Backend Architecture

The backend follows hexagonal architecture with DDD-oriented module boundaries:

- `common`: shared API responses, exceptions, infrastructure-neutral helpers.
- `config`: Spring configuration for security, OpenAPI, and infrastructure.
- `platform`: non-domain platform endpoints such as health and capability summary.
- `workspace`: workspace domain concepts and future workspace application ports.
- `document`: document domain concepts and future document application ports.

Future modules should follow this internal shape:

- `domain`: entities, value objects, domain events, policies.
- `application`: use cases, command/query handlers, ports.
- `infrastructure`: JPA adapters, Redis adapters, email providers, external clients.
- `api`: REST/WebSocket controllers and request/response models.

## Frontend Architecture

The frontend is a Vue 3 TypeScript application with feature-based folders:

- `src/lib/api`: shared API client utilities.
- `src/features/*`: feature API clients, types, and future components/composables.
- `src/stores`: Pinia stores for cross-route state.
- `src/views`: route-level screens.

The current UI is an operational SaaS shell, not a landing page. It includes dashboard, workspace explorer, document editor placeholder, notifications, and settings.

## Collaboration Architecture

The implemented collaboration model exposes document-scoped WebSockets and reserves the browser editor for Yjs CRDT documents:

1. TipTap binds editor state to a Yjs document in the browser.
2. The browser connects to a document WebSocket channel.
3. Incremental Yjs updates are sent as base64 payloads prefixed with `yjs:`.
4. The backend broadcasts updates to connected collaborators and stores the latest update/state in PostgreSQL.
5. Redis tracks document presence using `presence:document:{documentId}` keys.
6. Document snapshots are written to `document_versions` for version history and restore.

Operational Transform is intentionally avoided because CRDTs make offline edits, reconnects, and concurrent mutation handling simpler and safer.

## Security Architecture

Authentication is passwordless-only:

- Users request login with email.
- Backend generates a high-entropy one-time token.
- Only a hash of the token is stored in PostgreSQL.
- Resend delivers the magic link.
- Tokens expire and are single-use.
- Successful verification issues a short-lived access token and refresh-token-backed session.
- Sessions can be revoked individually or globally.
- Redis rate limiting limits repeated magic-link requests.
- Login audit events record request, rejection, and authentication outcomes.

RBAC is workspace-scoped with Owner, Admin, Editor, and Viewer roles. CSRF protection strategy will depend on final token transport; the preferred production model is refresh tokens in secure, httpOnly cookies with SameSite protection and access tokens held in memory.

## Deployment Architecture

Local development uses Docker Compose for PostgreSQL and Redis. Future production deployment should use:

- Containerized backend and frontend.
- Managed PostgreSQL with PITR backups.
- Managed Redis or Redis-compatible cache.
- Kubernetes or ECS for horizontal API/WebSocket scaling.
- Ingress with TLS termination.
- Secrets managed outside source control.

## Scaling Strategy

- REST API scales horizontally behind a load balancer.
- WebSocket nodes use Redis pub/sub or streams for cross-node collaboration fan-out.
- Presence uses Redis keys with TTLs.
- Search starts with PostgreSQL full-text indexes and later moves to OpenSearch.
- Version history uses snapshot intervals plus compacted CRDT state to avoid unbounded replay costs.
