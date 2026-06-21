# Architecture Decisions

## 2026-06-20

Decision:
Use Gradle as the backend build system.

Reason:
The existing project scaffold and user correction specify Gradle as the intended backend build system. Gradle 9.5.1 wrapper is already present and works well with Java 25.

Alternatives Considered:
Maven. Rejected after user correction.

## 2026-06-20

Decision:
Use PostgreSQL as the durable source of truth and Redis as ephemeral collaboration/session infrastructure.

Reason:
PostgreSQL handles transactional workspace/document/auth data well, while Redis is a better fit for TTL-based presence, rate limits, and WebSocket fan-out.

Alternatives Considered:
Store presence in PostgreSQL. Rejected due to high churn and unnecessary write load.

## 2026-06-20

Decision:
Use Yjs CRDT synchronization for collaboration.

Reason:
Yjs is mature, widely adopted, and integrates well with TipTap.

Alternatives Considered:
Manual Operational Transform. Rejected because it is higher risk and harder to evolve correctly.

## 2026-06-20

Decision:
Authentication is passwordless-only.

Reason:
The product requirement explicitly removes username/password login and asks for magic links, JWT access tokens, refresh tokens, Resend email, replay protection, and session revocation.

Alternatives Considered:
Hybrid password and passwordless login. Rejected because it expands attack surface and violates the requirement.
