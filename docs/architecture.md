# GWENA HMIS — Architecture

**Product:** GWENA HMIS · **Vendor:** Trovana Hub, Kenya · **Status:** Phase 0 (scaffold) · **Last updated:** 2026-11-24

## 1. Purpose and framing

GWENA is a lean Hospital Management Information System for Level 2–4 private, faith-based and
standalone facilities (clinics, pharmacies, labs). It is the **digital health solution submitted for
DHA certification** and it connects natively to the national Health Information Exchange (HIE) through
the AfyaLink API Gateway, so facilities can serve SHA patients and get claims paid.

DHA's HMIS integration guide requires integration to be **native to the HMIS**, using only official
AfyaLink APIs, with **no outside middleware, intermediaries or third-party interfaces**. GWENA therefore:

- **is** the HMIS: it owns registration, visits, clinical encounters, orders, billing, preauth and claims;
- holds every AfyaLink interaction in `packages/hie-core`, an **in-process library**. It is compiled
  into the GWENA API process and never runs as a separate service, proxy or network hop;
- is **not** a bridge between another, uncertified HMIS and the HIE. That product shape is out of scope.

`hie-core` is kept free of UI, database and framework dependencies so that Trovana Hub can later
license it as an SDK that **other HMIS vendors embed natively in their own certified systems**. Each such
vendor's HMIS would be certified in its own right (to confirm with DHA: OQ-CERT-03).

## 2. Component view

```mermaid
flowchart LR
  subgraph Facility["Facility (browser / tablet)"]
    WEB["apps/web<br/>React SPA, EN/SW,<br/>offline-tolerant shell"]
  end

  subgraph GWENA["GWENA HMIS deployment (Kenya region or on-prem)"]
    API["apps/api (Spring Boot)<br/>HMIS workflows, RBAC, audit"]
    CORE["packages/hie-core<br/>(in-process library)<br/>AfyaLink clients, FHIR builders,<br/>retry, idempotency"]
    FHIR["packages/fhir-profiles<br/>Kenya IG validation"]
    WORK["Scheduled workers (same JVM)<br/>outbox sender, claim polling,<br/>ICD-11 / catalogue sync"]
    PG[("PostgreSQL<br/>PHI app-encrypted")]
    KMS["Vault / KMS<br/>KEKs, AfyaLink secrets<br/>and decryption keys"]
  end

  subgraph DHA["DHA / SHA"]
    GW["AfyaLink API Gateway"]
    HIE["HIE registries:<br/>Client, Facility,<br/>Practitioner, Eligibility,<br/>Claims, Terminology"]
  end

  WEB -- HTTPS --> API
  API --- CORE
  WORK --- CORE
  CORE --- FHIR
  API --> PG
  WORK --> PG
  API --> KMS
  CORE -- "HTTPS, OAuth 2.0<br/>(official APIs only)" --> GW
  GW --> HIE
```

`hie-core` appears inside the GWENA boundary on purpose: there is no component between GWENA and the
AfyaLink gateway.

## 3. Repository layout

| Path                     | Responsibility                                                                                                |
| ------------------------ | ------------------------------------------------------------------------------------------------------------- |
| `pom.xml`                | Maven parent/aggregator for the backend (Java 21, Spring Boot 4.2)                                            |
| `apps/api`               | Spring Boot app: HMIS workflows, auth, RBAC, audit, JPA/Flyway persistence, adapters for `hie-core` ports     |
| `apps/web`               | React + Vite SPA (TypeScript, pnpm). Plain CSS, small bundle, English and Swahili                             |
| `packages/hie-core`      | All AfyaLink/HIE logic, plain Java. Depends only on its own ports (`com.trovanahub.gwena.hie.port`) and SLF4J |
| `packages/fhir-profiles` | Kenya FHIR IG package registry and validator, plain Java. Fails closed until IGs are loaded                   |
| `packages/common`        | Roles and PII/PHI redaction, plain Java                                                                       |
| `tools/mock-afyalink`    | Local server that replays **recorded** sandbox traffic only. Returns 501 for anything unrecorded              |
| `docs/`                  | Architecture, ADRs, open questions, certification dossier                                                     |
| `research/`              | Market-gap analysis (not part of the product)                                                                 |

### Dependency rules

- `hie-core` must not depend on `apps/*`, Spring, JPA, servlets or any HTTP client library. Its
  environment arrives through ports: `HttpTransport`, `JsonCodec`, `ClientCredentialsSource`,
  `TokenProvider`, `PatientDataDecryptor`, `AuditSink`, `OutboxStore`, `RegistryCache`, plus
  `java.time.Clock` and the SLF4J API.
- Facility context: GWENA SaaS uses one service-account token and sends `X-Facility-Id` /
  `X-Facility-Id-Type` on every AfyaLink call (`hie-core: afyalink.Facility`), taken from the
  authenticated tenant, never from request input (`docs/dha/afyalink-public-api.md` §2).
- `apps/web` never talks to AfyaLink. Every HIE call goes browser → GWENA API → `hie-core` → AfyaLink.
- No module adds an endpoint, field, code system or error code without a source in `docs/dha/`.
  Unknowns are marked `TODO(DHA-SPEC)` and listed in `docs/open-questions.md`.

## 4. Key mechanisms

### 4.1 Authentication to AfyaLink

OAuth 2.0 bearer tokens obtained by a `TokenProvider` adapter. Tokens are cached in memory until shortly
before expiry. On a 401 the cache entry is invalidated and the call is retried once. Client credentials
live in the vault. Grant type, scopes and whether credentials are per vendor or per facility are not
yet known (OQ-AUTH-01..04).

### 4.2 Error handling and retries

Every HIE response is classified into an `HieError` kind (`transport`, `unavailable`, `rate_limited`,
`auth`, `not_found`, `validation`, `conflict`, `unknown`). Only `transport`, `unavailable` and
`rate_limited` are retried, using exponential backoff with full jitter and honouring `Retry-After`.
Validation and not-found errors go straight back to the user with a reason and a suggested fix.

### 4.3 Offline tolerance: the outbox

State-changing HIE operations (claim submission, preauth, patient update) are written to the
`outbox_message` table **in the same database transaction** as the business change. Scheduled workers
in the API process claim due rows with `SELECT … FOR UPDATE SKIP LOCKED` and send them when
AfyaLink is reachable.

- The idempotency key is `sha256(tenant, operation, business key)`, unique in the database, so a retry
  after a crash or an offline period can never create a second claim.
- After the retry budget is spent, the message is moved to `DEAD_LETTER` and shown on an operator screen
  for review and replay. Nothing is dropped silently.
- Reads (patient search, eligibility) are synchronous and cannot be queued. While offline the UI says so
  and falls back to locally cached registry data where that is safe.

### 4.4 PHI protection

PHI columns are application-encrypted with AES-256-GCM. Each tenant has its own data key, which is
wrapped by a key-encryption key held in the vault/KMS (ADR-0003). Identifiers that must be searchable
(national ID, phone) also get a keyed HMAC "blind index". Postgres never sees plaintext PHI or the keys.
AfyaLink-issued patient decryption keys are vault-held, used only through `PatientDataDecryptor`, and
every decryption is audited.

### 4.5 Audit

An append-only `audit_event` table records who, what, when, where (source IP) and outcome for every PHI
read, write, decryption and HIE call. Events are hash-chained per tenant for tamper evidence. The
application database role has no UPDATE/DELETE on the table (Phase 4).

### 4.6 Logging and observability

Structured JSON logs in every profile through a custom Spring Boot formatter
(`RedactingJsonLogFormatter`), which runs `common: Redactor` over the message, MDC values and stack
traces. Request logs record the path only, never the query string or headers, and every request gets
an `X-Request-Id`. Actuator serves the probes at `/actuator/health/liveness` and
`/actuator/health/readiness`. Each facility gets an HIE status dashboard (call success rate, latency,
outbox depth, dead letters, last successful sync) in Phase 4.

## 5. Tenancy and deployment

| Mode    | Shape                                                                                                  | Notes                                                      |
| ------- | ------------------------------------------------------------------------------------------------------ | ---------------------------------------------------------- |
| SaaS    | Multi-tenant: one tenant per facility or facility group, `tenantId` on every row, per-tenant data keys | Hosted in a Kenyan region (provider to confirm, OQ-OPS-02) |
| On-prem | Single tenant, Docker Compose / single VM                                                              | For facilities that need local hosting. Same images        |

Both modes are the same certified software. Whether DHA certifies once per product version or per
deployment is an open question (OQ-CERT-02).

## 6. Facility workflow scope

Registration and triage → eligibility and SHA visit → consultation (vitals, ICD-11 diagnosis, notes) →
orders (lab, imaging, pharmacy, procedures) → preauth where flagged → billing (SHA / cash / private
insurance) → discharge → claim build, submit, poll, resubmit. Plus basic pharmacy inventory and reports
(daily visits, claims pipeline, rejection reasons).

See `docs/data-flow.md` for the PHI flow across this journey.

## 7. Decisions

| ADR                                          | Decision                                                                                             |
| -------------------------------------------- | ---------------------------------------------------------------------------------------------------- |
| [0001](adr/0001-native-integration-core.md)  | HIE logic is an in-process library (`hie-core`), not a service                                       |
| [0002](adr/0002-monorepo-and-stack.md)       | _Superseded by 0005_ (Node/NestJS stack)                                                             |
| [0003](adr/0003-phi-encryption.md)           | Application-level envelope encryption for PHI, with blind indexes                                    |
| [0004](adr/0004-outbox-and-queues.md)        | Transactional outbox in Postgres (SKIP LOCKED workers) for offline tolerance and exactly-once intent |
| [0005](adr/0005-java-spring-boot-backend.md) | Java 21 + Spring Boot 4.2 backend, Maven multi-module; HAPI FHIR; no Redis                           |
