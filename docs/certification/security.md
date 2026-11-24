# Security and Privacy Controls — GWENA HMIS

**Status:** Phase 0 skeleton. Each section is completed with implementation detail and evidence as its
phase lands. Control ids match `traceability.md` (SEC-xx).

Legal basis: Digital Health Act 2023 and its regulations (Health Information Management Procedures, Data
Exchange Component, e-Health Applications), and the Data Protection Act 2019.

## 1. Transport security (SEC-01)

- TLS 1.2+ for browser ↔ GWENA and GWENA ↔ AfyaLink. HTTP is only allowed for localhost development;
  configuration validation refuses a non-HTTPS AfyaLink URL in production.
- HSTS and security headers (Spring Security defaults) on the API.
- _To add:_ TLS termination design per deployment mode, cipher policy, certificate management.

## 2. AfyaLink credentials and tokens (SEC-02)

- OAuth 2.0 client credentials are held in the vault/KMS, never in code, images, `.env` files in
  production, or logs.
- Tokens come from `POST /tenants/token` with `client_id` and `client_secret` (DHA public docs). They are
  cached in memory until 30 s before expiry (5 min when AfyaLink gives no positive `expires_in`) and
  invalidated on a 401, after which the call is retried once with a new token (`AfyaLinkTokenProvider`).
- Credentials reach GWENA only as `AFYALINK_CLIENT_ID` / `AFYALINK_CLIENT_SECRET` environment variables:
  the gitignored `.env` locally, an encrypted environment or vault injection in deployments. Neither the
  credentials record nor the properties record prints them, the log redactor masks `*secret*` and
  `*token*` keys, and error messages never include them.
- _Pending:_ grant type, request encoding, refresh and revocation (OQ-AUTH-01, OQ-AUTH-03, OQ-AUTH-05);
  mTLS or IP allowlisting (OQ-AUTH-04).

## 3. Encryption at rest and key management (SEC-03)

- AES-256-GCM application-level encryption for PHI columns, with a per-tenant data key wrapped by a
  KMS/vault key-encryption key (ADR-0003). HMAC blind indexes for searchable identifiers.
- Volume/disk encryption and encrypted backups as a second layer.
- AfyaLink-issued patient decryption keys are stored in the vault and used only through
  `PatientDataDecryptor`. Every use is audited.
- _To add:_ key rotation runbook (KEK rotation without data rewrite; DEK rotation with background
  re-encryption), key compromise procedure.

## 4. Access control (SEC-04, SEC-05)

- Roles: records officer, clinician, pharmacist, lab, cashier, claims officer, admin.
- Phase 0 posture: deny by default. Only the health probes are reachable without authentication, and
  no default user exists (`SecurityConfig`).
- _To add:_ permission matrix (role × action), break-glass access procedure.
- MFA (TOTP) is required for admin and for any remote/off-premises access.
- Session timeout and lockout policy: _to define_.

### Permission matrix (draft, to be completed in Phase 2)

| Capability                 | Records | Clinician  | Pharmacist | Lab         | Cashier  | Claims       | Admin |
| -------------------------- | ------- | ---------- | ---------- | ----------- | -------- | ------------ | ----- |
| Patient search / register  | ✔       | ✔ (search) | search     | search      | search   | search       | —     |
| Eligibility / SHA visit    | ✔       | —          | —          | —           | ✔ (view) | ✔ (view)     | —     |
| Clinical notes / diagnoses | —       | ✔          | view meds  | view orders | —        | view (claim) | —     |
| Dispense / stock           | —       | —          | ✔          | —           | —        | —            | —     |
| Billing                    | —       | —          | —          | —           | ✔        | view         | —     |
| Preauth / claims           | —       | request    | —          | —           | —        | ✔            | —     |
| Users, keys, configuration | —       | —          | —          | —           | —        | —            | ✔     |

Admins administer the system but do not get clinical data access by default.

## 5. Audit trail (SEC-06, SEC-07)

- Every PHI read, write, decryption and HIE call records: actor, role, tenant, action, resource,
  outcome, correlation id, source IP and time. Aligned with IHE ATNA concepts.
- Append-only: the application role has INSERT/SELECT only. A trigger blocks UPDATE/DELETE. Each event
  carries `hash = H(prevHash ‖ event)` per tenant for tamper evidence.
- _To add:_ audit export for regulators, retention period (OQ-GEN-06, OQ-LEGAL-01).

## 6. Logging and redaction (SEC-09)

- JSON structured logs in every profile (`RedactingJsonLogFormatter`). `common: Redactor` runs on the
  message, MDC values and stack traces: sensitive keys are
  replaced, and free text is scanned for phone numbers, emails, ID-like digit runs and bearer tokens.
- Request logs keep the path only; query strings (which may carry identifiers) are dropped. Request
  headers are never logged.
- Every request gets a GWENA-generated UUID (`requestId`), which is logged unredacted for correlation and
  returned in `X-Request-Id`. A caller's own `X-Request-Id` is never adopted: it is logged separately as
  `clientRequestId` and redacted like any other value, so it can't be used to put an identifier into the
  logs.
- No `System.out` / `printStackTrace` in backend code (enforced in code review now, by a static check
  later). The web app has a `no-console` lint rule.
- API error responses never include messages or stack traces (`server.error.include-*: never`).
- Evidence: `RedactorTest`, `RedactingJsonLogFormatterTest`, `ApiIntegrationTest`; boot check on 2026-11-24 found no token or ID in the
  request log for `GET /api/x?nationalId=…` with a bearer header.

## 7. Consent, data subject rights, retention (SEC-08)

- _To add (Phase 4):_ consent capture model, patient data export, correction workflow, retention and
  archiving per the regulations (OQ-LEGAL-01), ODPC registration (OQ-LEGAL-03).

## 8. Data residency (SEC-10)

- SaaS hosted in a Kenyan region; on-prem single-tenant deployment available (OQ-LEGAL-02, OQ-OPS-02).

## 9. Secure development

- Dependency versions managed by the Spring Boot BOM (backend) and the pnpm lockfile (web); the Maven
  enforcer checks dependency convergence. CI builds and tests both on every change.
- _To add:_ dependency vulnerability scanning, SAST, secret scanning, release signing.

## 10. Incident response and backup/restore

- _To add (Phase 5):_ `incident-response.md`, `backup-restore.md`.
