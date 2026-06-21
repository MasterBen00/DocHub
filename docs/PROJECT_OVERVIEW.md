# CollabDoc Project Overview

CollabDoc is a portfolio-grade SaaS workspace for real-time collaborative document editing. It is inspired by Google Docs, Notion, and Confluence, with a narrower first product surface: passwordless access, workspaces, folders, rich documents, comments, notifications, version history, and search.

## Product Goals

- Let users create, organize, share, and collaboratively edit documents.
- Make real-time collaboration the core differentiator through Yjs-backed CRDT synchronization.
- Demonstrate senior engineering practices: clean architecture, DDD boundaries, secure authentication, auditability, and cloud-native deployment readiness.
- Keep documentation current enough for future engineers and AI assistants to continue without reconstructing context.

## Tech Stack

- Backend: Java 25, Spring Boot 4.x, Spring Security, Spring WebSocket, Spring Data JPA, PostgreSQL, Redis, Flyway, Gradle, Lombok, MapStruct, OpenAPI, Docker.
- Frontend: Vue 3, TypeScript, Vite, Pinia, Vue Router. Tailwind CSS, Shadcn Vue, TipTap, and Yjs are planned for the next frontend implementation phases.
- Infrastructure: Docker Compose for local PostgreSQL and Redis; future target is AWS and Kubernetes.

## Current Implementation

- Backend Gradle project created in `DocHub-Backend`.
- Initial PostgreSQL schema exists as Flyway migration `V1__initial_collabdoc_schema.sql`.
- Backend has health and platform summary endpoints, OpenAPI configuration, baseline security, and global exception handling.
- Frontend has a CollabDoc app shell with dashboard, workspace, editor, notifications, and settings routes.
- Documentation system has been initialized under `docs/`.

## Non-Functional Requirements

- Security: passwordless-only authentication, hashed one-time tokens, session revocation, audit logging, RBAC, secure token handling.
- Scalability: Redis-backed presence/session state, WebSocket scaling path, event-driven notification/activity flows.
- Maintainability: hexagonal backend boundaries, feature-based frontend folders, migration-driven schema evolution.
- Observability: Spring Actuator, structured audit/event tables, future metrics/tracing integration.
