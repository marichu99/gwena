# ADR-0005: Java / Spring Boot backend

**Status:** Accepted · **Date:** 2026-11-24 · **Supersedes:** [ADR-0002](0002-monorepo-and-stack.md)

## Context

Trovana Hub decided the backend will be built in Java with Spring Boot. ADR-0001 requires `hie-core` to run
in-process with the HMIS, so it must be in the same language as the backend. The NestJS/TypeScript
Phase 0 scaffold had no business logic yet and was replaced outright.

## Decision

| Area                  | Choice                                                                                                      | Notes                                                                                                                                                                                                                             |
| --------------------- | ----------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Language / runtime    | Java 21 (LTS)                                                                                               | Installed on dev machines and widely available on hosting. Java 25 LTS is an option later                                                                                                                                         |
| Framework             | Spring Boot 4.2 (Spring Framework 7, Spring Security 7)                                                     | Current stable on 2026-11-24                                                                                                                                                                                                      |
| Build                 | Maven multi-module, wrapper committed (`./mvnw`)                                                            | Root `pom.xml` aggregates `packages/common`, `packages/hie-core`, `packages/fhir-profiles`, `apps/api`                                                                                                                            |
| Persistence           | Spring Data JPA (Hibernate 7) + Flyway SQL migrations, `ddl-auto: validate`                                 | Flyway owns the schema; Hibernate only validates                                                                                                                                                                                  |
| Database              | PostgreSQL 17                                                                                               | Unchanged                                                                                                                                                                                                                         |
| Queues and scheduling | Postgres outbox + `@Scheduled` workers using `SELECT … FOR UPDATE SKIP LOCKED`; ShedLock for singleton jobs | Replaces Redis + BullMQ (Node-only). See ADR-0004                                                                                                                                                                                 |
| Token cache           | In-process cache in the `TokenProvider` adapter                                                             | One token per instance is acceptable. No Redis needed                                                                                                                                                                             |
| FHIR                  | HAPI FHIR 9.0 (R4 structures + `FhirInstanceValidator` over NPM IG packages)                                | In place: `IgPackageValidator` loads `ke.fhir.core` built by `tools/ig-build`. HAPI modules are pinned individually, **not** via `hapi-fhir-bom`, whose parent pins Spring Framework 7.0.x and breaks Spring Boot 4.2 (needs 7.1) |
| Logging               | Logback via Spring Boot structured logging with a custom redacting JSON formatter                           | JSON in every profile so no unredacted format exists                                                                                                                                                                              |
| Tests                 | JUnit 5 + AssertJ; Testcontainers (PostgreSQL) for integration tests                                        | Integration tests run against the same Postgres major version as production                                                                                                                                                       |
| Frontend              | Unchanged: React 19 + Vite + TypeScript, pnpm                                                               | The pnpm workspace now holds only `apps/web` and `tools/mock-afyalink`                                                                                                                                                            |

### Module rules

- `hie-core` has no Spring, JPA or servlet dependency. Its only third-party dependency is the SLF4J API.
  Ports are Java interfaces in `com.trovanahub.gwena.hie.port`, and `java.time.Clock` replaces a custom clock port.
- `common` and `fhir-profiles` are plain Java as well. Only `apps/api` depends on Spring.
- Java base package: `com.trovanahub.gwena`. Trovana Hub should confirm its domain before Phase 1 so the
  package and Maven `groupId` match it.

## Consequences

- Redis is no longer part of the stack, so on-prem deployments need one fewer service.
- When `hie-core` ships as an SDK, it serves JVM-based HMIS vendors. Vendors on other stacks would need a
  port of it, or a different integration arrangement that DHA accepts (OQ-CERT-03).
- `hie-core` currently inherits the Spring Boot parent POM for build configuration only. Before it ships
  as an SDK, give it its own parent so licensees don't inherit Spring's dependency management.
