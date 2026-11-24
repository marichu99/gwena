# ADR-0002: Monorepo and stack

**Status:** Superseded by [ADR-0005](0005-java-spring-boot-backend.md) (backend moved to Java / Spring Boot) · **Date:** 2026-11-24

## Decision

| Area        | Choice                                                            | Notes                                                                                      |
| ----------- | ----------------------------------------------------------------- | ------------------------------------------------------------------------------------------ |
| Monorepo    | pnpm workspaces + Turborepo                                       | Strict dependency isolation (pnpm) helps keep `hie-core` free of host deps                 |
| Language    | TypeScript **6.0**                                                | TS 7 is out, but typescript-eslint supports < 6.1 only. Revisit when it does               |
| API         | NestJS 12, Express platform                                       | As specified                                                                               |
| ORM         | Prisma **7.10** (`prisma-client` generator, `@prisma/adapter-pg`) | npm `latest` was an 8.0 RC on 2026-11-24; stable line pinned                               |
| Queues      | Redis + BullMQ                                                    | Added in Phase 3 with the outbox workers                                                   |
| Web         | React 19 + Vite 8, plain CSS, i18next                             | Vite instead of CRA (deprecated). No UI kit, to keep the bundle small for low-spec devices |
| Tests       | Vitest everywhere; `unplugin-swc` for Nest decorator metadata     | One runner across packages                                                                 |
| Logging     | pino via nestjs-pino with layered redaction                       |                                                                                            |
| Local infra | Docker Compose: Postgres 17, Redis 7, mock AfyaLink               | Postgres on host port 55432                                                                |

## Consequences

- Contributors need Node ≥ 22.12 and pnpm 9 (`npx pnpm@9.15.0` works without a global install).
- Prisma 7 does not read `.env` automatically. `prisma.config.ts` loads the repo-root `.env` in development.
