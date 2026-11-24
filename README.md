# GWENA HMIS

**by Trovana Hub, Kenya**

A lean, DHA-certifiable Hospital Management Information System for Level 2–4 facilities, with native
integration to Kenya's Health Information Exchange through the AfyaLink API Gateway. It covers SHA
eligibility, visits, preauthorization and claims.

> Status: **Phase 0 — scaffold.** No AfyaLink module is implemented yet. See
> [`docs/open-questions.md`](docs/open-questions.md) for what is needed from DHA.

## Layout

```
pom.xml                Maven parent for the backend (Java 21, Spring Boot 4.2)
apps/api               Spring Boot API: HMIS workflows, RBAC, audit, JPA + Flyway on PostgreSQL
apps/web               React + Vite web app (TypeScript, English / Kiswahili)
packages/hie-core      All AfyaLink/HIE integration logic: plain Java, in-process (future SDK)
packages/fhir-profiles Kenya FHIR IG registry + validator (fails closed until IGs are loaded)
packages/common        Roles, PII/PHI redaction
tools/mock-afyalink    Replays recorded sandbox traffic for local dev and contract tests
docs/                  Architecture, ADRs, open questions, certification dossier
research/              Market-gap analysis (not part of the product)
```

## Getting started

Requires JDK 21+, Docker, Node ≥ 22.12 and pnpm 9 (`npm i -g pnpm@9`, or prefix with `npx pnpm@9.15.0`).

```bash
pnpm infra:up                                   # Postgres :55432, mock AfyaLink :4010

# Backend
./mvnw verify                                   # build + all tests (integration tests use Testcontainers)
./mvnw install -DskipTests                      # once, so apps/api can find the sibling modules
./mvnw -pl apps/api spring-boot:run             # API on :8080 with the `dev` profile; Flyway migrates on start

# Frontend
pnpm install
pnpm dev                                        # web on :5173, proxies /api to :8080
pnpm --filter @gwena/web dev:sample             # same, with fictional sample patients
```

### Run the built app locally (Docker only)

```bash
pnpm app:up      # builds and starts Postgres, mock AfyaLink, API and web; open http://localhost:8088
pnpm app:logs    # follow API and web logs
pnpm app:down    # stop (database data is kept in the pgdata volume)
```

Details in [docs/deployment-local.md](docs/deployment-local.md).

Health probes: `GET /actuator/health/liveness`, `GET /actuator/health/readiness`. Every other endpoint is
denied until staff authentication lands in Phase 2.

## Ground rules

1. **Native integration only.** HIE logic lives in `packages/hie-core` and runs inside the GWENA JVM.
   It is never a separate service (ADR-0001).
2. **No invented specs.** Endpoints, fields, code systems and error codes come from DHA documents in
   `docs/dha/`. Anything unknown is marked `TODO(DHA-SPEC)` and listed in `docs/open-questions.md`.
3. **No PHI in logs, tests or fixtures.** Logs go through the redacting JSON formatter. Recordings must
   be scrubbed.
4. Every checklist item is traced in `docs/certification/traceability.md`.
