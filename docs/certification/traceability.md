# Requirements Traceability Matrix — GWENA HMIS

Maps every DHA HMIS/HIE integration checklist item, known failure mode and security control to its
code, tests and demo script. This table is the backbone of the certification dossier.

**Priority:** 🔴 Critical · 🟠 Standard · 🟢 Advanced
**Status:** Not started · Foundation (shared plumbing in place, module not built) · In progress · Done (code + tests + demo) · Blocked (waiting on open question)

Source: DHA HMIS–SHA Integration Guide (afyalink.dha.go.ke/hmis-sha-integration-guide). The exact
version and section references are added once the guide is filed in `docs/dha/` (OQ-CERT-01).

**DHA readiness questionnaire:** every AfyaConnect readiness question is mapped in
[dha-readiness-questionnaire.md](dha-readiness-questionnaire.md). Rows marked "readiness Qnn" came from it.

**Code references:** `web: path` is a file under `apps/web/src`. `module: Class` names a Java class, e.g. `hie-core: Retry` is
`packages/hie-core/src/main/java/com/trovanahub/gwena/hie/Retry.java`. Modules: `common`, `hie-core`,
`fhir-profiles`, `api` (= `apps/api`). Tests are the same name plus `Test`.

## General

| ID     | Pri | Requirement                                                            | Phase | Code                                                                                             | Tests                              | Demo | Status     | Open Qs               |
| ------ | --- | ---------------------------------------------------------------------- | ----- | ------------------------------------------------------------------------------------------------ | ---------------------------------- | ---- | ---------- | --------------------- |
| GEN-01 | 🔴  | Use only official AfyaLink APIs                                        | 1     | `packages/hie-core` (sole HIE client); `tools/mock-afyalink` replays recorded sandbox calls only | Contract tests vs recordings       | —    | Foundation | OQ-GEN-01, OQ-CERT-01 |
| GEN-02 | 🔴  | Direct native integration with error handling, logging and scalability | 1     | `hie-core: HieErrorKind, HieException, Retry, IdempotencyKeys, port.*`; `api: logging.*`         | `RetryTest`, `IdempotencyKeysTest` | —    | Foundation | OQ-GEN-02, OQ-GEN-04  |

## Client Registry

| ID    | Pri | Requirement                                                                                               | Phase | Code                                                                                          | Tests                                   | Demo | Status      | Open Qs            |
| ----- | --- | --------------------------------------------------------------------------------------------------------- | ----- | --------------------------------------------------------------------------------------------- | --------------------------------------- | ---- | ----------- | ------------------ |
| CR-01 | 🔴  | Patient search by national ID, full name, DOB, phone and other identifiers; failed-search handling        | 1     | `web: patients/FindPatient, patients/identifiers` (UI and IG format rules; API not connected) | `web: identifiers.test, directory.test` |      | Blocked     | OQ-CR-01, OQ-CR-02 |
| CR-02 | 🔴  | Patient data decryption with AfyaLink-issued keys: secure key storage, access control, audited decryption | 1     | `hie-core: port.PatientDataDecryptor`                                                         |                                         |      | Blocked     | OQ-CR-03..05       |
| CR-03 | 🟠  | Registration with default PIN, PIN-change flow, AfyaYangu login guidance                                  | 1–2   | `web: patients/RegisterPatient, patients/patient` (form and validation; no PIN flow yet)      | `web: patient.test`                     |      | Blocked     | OQ-CR-06           |
| CR-04 | 🟠  | Local storage of CR ID, ID number, names, DOB, gender, phone to avoid repeat calls                        | 1     |                                                                                               |                                         |      | Not started | OQ-CR-10           |
| CR-05 | 🟠  | Update patient (encrypted with patient PIN), conflict handling, change tracking                           | 1–2   |                                                                                               |                                         |      | Blocked     | OQ-CR-07           |
| CR-06 | 🟠  | Dependents (spouse, children) stored and shown, registered as next of kin, privacy controls               | 1–2   |                                                                                               |                                         |      | Blocked     | OQ-CR-08           |
| CR-07 | 🟢  | Consent capture and storage linked to patient record                                                      | 4     |                                                                                               |                                         |      | Not started | OQ-CR-09           |

## Eligibility

| ID     | Pri | Requirement                                                                                                                | Phase | Code | Tests | Demo | Status  | Open Qs              |
| ------ | --- | -------------------------------------------------------------------------------------------------------------------------- | ----- | ---- | ----- | ---- | ------- | -------------------- |
| ELG-01 | 🔴  | Eligibility search with clear results, reasons and suggested fixes when ineligible                                         | 1     |      |       |      | Blocked | OQ-ELG-01, OQ-ELG-04 |
| ELG-02 | 🔴  | SHA visit ("Start Claim Visit", readiness Q08): verify eligibility, initialise visit, capture parameters, confirm creation | 1–2   |      |       |      | Blocked | OQ-ELG-02            |
| ELG-03 | 🟠  | Scheme eligibility display: status, coverage periods, limits, waiting periods (SHIF, ECCIF, PCIF, POMF, ECDF)              | 1–2   |      |       |      | Blocked | OQ-ELG-03            |

## Facility Registry

| ID    | Pri | Requirement                                                                    | Phase | Code                        | Tests | Demo | Status     | Open Qs            |
| ----- | --- | ------------------------------------------------------------------------------ | ----- | --------------------------- | ----- | ---- | ---------- | ------------------ |
| FR-01 | 🔴  | Search facilities by code, name, location, level                               | 1     |                             |       |      | Blocked    | OQ-FR-01, OQ-FR-02 |
| FR-02 | 🟠  | Cache facility details; populate FHIR `Organization` in claims from local data | 1, 3  | `V1__init.sql` (`facility`) |       |      | Foundation | OQ-FR-01           |

## Health Worker (Practitioner) Registry

| ID     | Pri | Requirement                                                                                  | Phase | Code | Tests | Demo | Status      | Open Qs   |
| ------ | --- | -------------------------------------------------------------------------------------------- | ----- | ---- | ----- | ---- | ----------- | --------- |
| HWR-01 | 🔴  | Search by ID number and registration number                                                  | 1     |      |       |      | Blocked     | OQ-HWR-01 |
| HWR-02 | 🟠  | Cache names, licence/registration numbers, specialisation; populate `Practitioner` in claims | 1, 3  |      |       |      | Not started | OQ-HWR-02 |

## Claims

| ID     | Pri | Requirement                                                                                                                        | Phase | Code                                                                                                                                           | Tests                                                                          | Demo | Status      | Open Qs                           |
| ------ | --- | ---------------------------------------------------------------------------------------------------------------------------------- | ----- | ---------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------ | ---- | ----------- | --------------------------------- |
| CLM-01 | 🔴  | SHA codes mapping: local catalogue, versioning, validation before submission                                                       | 3     |                                                                                                                                                |                                                                                |      | Blocked     | OQ-CLM-01                         |
| CLM-02 | 🔴  | Flag services needing preauth; block provision until approved                                                                      | 3     |                                                                                                                                                |                                                                                |      | Blocked     | OQ-CLM-02                         |
| CLM-03 | 🔴  | Submit preauth, store response, proceed based on status                                                                            | 3     |                                                                                                                                                |                                                                                |      | Blocked     | OQ-CLM-03                         |
| CLM-04 | 🔴  | ICD-11 search: local cache with scheduled sync plus live API fallback                                                              | 3     |                                                                                                                                                |                                                                                |      | Blocked     | OQ-TERM-01                        |
| CLM-05 | 🔴  | Claim bundle with services, primary/secondary ICD-11 diagnoses, procedures, medications, clinical data from licensed practitioners | 3     | `fhir-profiles: IgPackageValidator` (HAPI 9, Kenya Core `ke.fhir.core` bundled; fails closed on unknown profile or bad JSON); `tools/ig-build` | `IgPackageValidatorTest` (incl. all IG examples), `NotConfiguredValidatorTest` |      | Foundation  | OQ-CLM-03, OQ-TERM-02, OQ-FHIR-01 |
| CLM-06 | 🔴  | Poll claim status on schedule; show status; resubmit rejected claims                                                               | 3     |                                                                                                                                                |                                                                                |      | Blocked     | OQ-CLM-04, OQ-CLM-05              |
| CLM-07 | 🟠  | SHA-payable amount vs patient co-pay; partial payments                                                                             | 3     |                                                                                                                                                |                                                                                |      | Blocked     | OQ-CLM-06                         |
| CLM-08 | 🟠  | Assemble registries data into bundle from local cache                                                                              | 3     |                                                                                                                                                |                                                                                |      | Not started | —                                 |
| CLM-09 | 🟠  | Validate, submit, store claim ID, show status                                                                                      | 3     | `hie-core: IdempotencyKeys`; `outbox_message` table                                                                                            | `IdempotencyKeysTest`                                                          |      | Foundation  | OQ-GEN-05                         |
| CLM-10 | 🔴  | Preauth use cases: General, Surgical, Renal, Optical, Oncology, Imaging (readiness Q09)                                            | 3     |                                                                                                                                                |                                                                                |      | Blocked     | OQ-CLM-08                         |
| CLM-11 | 🔴  | Preauth forms auto-populated from the clinician's captured clinical data; no manual re-entry by billing (readiness Q10)            | 3     |                                                                                                                                                |                                                                                |      | Not started | OQ-CLM-03                         |
| CLM-12 | 🔴  | Elective preauth booking; link the approved preauth to the claim on the day of the visit (readiness Q11)                           | 3     |                                                                                                                                                |                                                                                |      | Blocked     | OQ-CLM-09                         |
| CLM-13 | 🔴  | Care scenarios: Outpatient, Inpatient, ECCIF known patient, ECCIF unknown patient (readiness Q12)                                  | 2–3   |                                                                                                                                                |                                                                                |      | Blocked     | OQ-CLM-10                         |
| CLM-14 | 🔴  | Required clinical documents attached automatically to preauths and claims (readiness Q15)                                          | 3     |                                                                                                                                                |                                                                                |      | Blocked     | OQ-CLM-11                         |
| CLM-15 | 🟠  | Cancellation of claims and of preauths (readiness Q16)                                                                             | 3     |                                                                                                                                                |                                                                                |      | Blocked     | OQ-CLM-12                         |

## Advanced

| ID     | Pri | Requirement                                                                      | Phase | Code | Tests | Demo | Status      | Open Qs   |
| ------ | --- | -------------------------------------------------------------------------------- | ----- | ---- | ----- | ---- | ----------- | --------- |
| ADV-01 | 🟢  | Facility-level context: adapt UI and workflows to KEPH level                     | 5     |      |       |      | Not started | OQ-FR-02  |
| ADV-02 | 🟢  | Filter services by facility level; block unavailable services; referral workflow | 5     |      |       |      | Not started | OQ-CLM-02 |

## Known failure modes

| ID    | Failure mode                                                                            | Handling (planned)                                                                                                               | Phase | Tests | Status              | Open Qs               |
| ----- | --------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------- | ----- | ----- | ------------------- | --------------------- |
| FM-01 | Facility level mismatch between HIE and provider record (e.g. "LEVEL 3A" vs "LEVEL 3B") | Store `hie_level` and `local_level` verbatim, never normalise silently; warn on mismatch; level-gated services use the HIE value | 1     |       | Foundation (schema) | OQ-FR-02, OQ-FR-03    |
| FM-02 | Provider (practitioner) not found in HIE                                                | Block claim attribution to that practitioner; clear message with the regulator lookup steps; audit                               | 1     |       | Not started         | OQ-HWR-03             |
| FM-03 | Benefit package mapping gaps                                                            | Pre-submission check flags unmapped services; claims officer worklist; never submit unmapped lines silently                      | 3     |       | Not started         | OQ-CLM-07             |
| FM-04 | Facility network blocks AfyaLink                                                        | Startup and periodic connectivity probe; HIE status dashboard; outbox keeps state changes; install guide lists egress rules      | 1, 4  |       | Not started         | OQ-OPS-01, OQ-AUTH-04 |

## Security and compliance

| ID     | Control                                                                            | Phase | Code                                                                                         | Tests                                                                                                          | Status      |
| ------ | ---------------------------------------------------------------------------------- | ----- | -------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------- | ----------- |
| SEC-01 | TLS 1.2+ everywhere; HTTPS only outside local dev                                  | 4     | `api: config.ProductionGuards` (rejects non-HTTPS AfyaLink URL in production)                | `ProductionGuardsTest`                                                                                         | Foundation  |
| SEC-02 | OAuth 2.0 tokens with caching and refresh; secrets in vault, never in code or logs | 1     | `hie-core: port.TokenProvider`                                                               |                                                                                                                | Foundation  |
| SEC-03 | Encryption at rest for PHI; key rotation procedure                                 | 4     | ADR-0003; `*_enc` columns in `V1__init.sql`                                                  |                                                                                                                | Foundation  |
| SEC-04 | RBAC with least privilege (7 roles)                                                | 2     | `common: Role`; `app_user_role` table; `api: security.SecurityConfig` (deny by default)      |                                                                                                                | Foundation  |
| SEC-05 | MFA for admin and remote access                                                    | 4     | `common: Role.MFA_REQUIRED`; `app_user.mfa_*`                                                |                                                                                                                | Foundation  |
| SEC-06 | Audit of every read, write, decryption and HIE call (who/what/when/where/outcome)  | 4     | `audit_event` table; `hie-core: port.AuditSink`                                              |                                                                                                                | Foundation  |
| SEC-07 | Audit immutability (append-only, hash chain, no UPDATE/DELETE grants)              | 4     |                                                                                              |                                                                                                                | Not started |
| SEC-08 | Consent, data subject access/export, retention and archiving                       | 4     |                                                                                              |                                                                                                                | Not started |
| SEC-09 | PII redaction in logs and error messages                                           | 0     | `common: Redactor`; `api: logging.RedactingJsonLogFormatter`, `logging.RequestLoggingFilter` | `RedactorTest` (incl. CR/HH IDs), `RedactingJsonLogFormatterTest`, `ApiIntegrationTest`; boot check 2026-11-24 | In progress |
| SEC-10 | Data residency: deployable in Kenya (cloud region or on-prem)                      | 5     | `docker-compose.yml` (dev); deployment guide later                                           |                                                                                                                | Not started |
