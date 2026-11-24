# GWENA HMIS — Data Flow

Status: Phase 0 draft. Each HIE call below is named as an **operation**, not an endpoint. Endpoints are
filled in from the AfyaLink docs as each module is built (see `docs/open-questions.md`).

## 1. SHA patient journey

```mermaid
sequenceDiagram
  autonumber
  actor RO as Records officer
  actor CL as Clinician
  actor CO as Claims officer
  participant G as GWENA API (+ hie-core)
  participant DB as GWENA DB (PHI encrypted)
  participant A as AfyaLink / HIE

  RO->>G: Sign in (session cookie)
  RO->>G: Search patient (one DHA ID type + number)
  G->>A: Client Registry search
  A-->>G: Result (encrypted patient data)
  G->>G: Decrypt with AfyaLink-issued key (audited)
  Note over G,DB: Not cached yet (CR-04): results go straight to the screen
  RO->>G: Check eligibility
  G->>A: Eligibility check
  A-->>G: Scheme status, limits, waiting periods
  RO->>G: Start SHA visit
  G->>A: Create visit
  A-->>G: Visit confirmation
  CL->>G: Vitals, ICD-11 diagnoses, orders
  G->>G: Flag services that need preauth
  G->>DB: Outbox: preauth request (same transaction)
  G-->>A: Submit preauth (worker, idempotent)
  A-->>G: Preauth decision (stored, gates service)
  CO->>G: Build claim at discharge
  G->>G: Assemble FHIR bundle from local cache (Organization, Practitioner, Patient)
  G->>G: Validate against Kenya eClaims IG (fails closed)
  G->>DB: Outbox: claim (same transaction)
  G-->>A: Submit claim (worker, idempotent)
  loop Scheduled
    G->>A: Poll claim status
    A-->>G: Status / rejection reason
  end
  CO->>G: Fix and resubmit rejected claim (new revision, new idempotency key)
```

## 2. Where PHI lives

| Location         | PHI?                  | Protection                                                                                               |
| ---------------- | --------------------- | -------------------------------------------------------------------------------------------------------- |
| Browser          | Displayed only        | HTTPS. No PHI in localStorage. Offline drafts (if added) must be encrypted; decision deferred to Phase 4 |
| GWENA API memory | Transient             | Never logged (redaction layers)                                                                          |
| PostgreSQL       | Yes                   | AES-256-GCM per-tenant data keys (ADR-0003); blind indexes for search                                    |
| Logs             | No                    | Redaction; paths without query strings                                                                   |
| Audit table      | Ids and outcomes only | Append-only, hash-chained                                                                                |
| AfyaLink         | Yes                   | TLS 1.2+, OAuth 2.0, official APIs only                                                                  |
| Backups          | Yes (ciphertext)      | Encrypted at rest; restore procedure in Phase 5                                                          |

## 3. Data that never leaves GWENA

Local clinical notes not required in a claim bundle, staff credentials, and internal audit detail.
What a claim bundle must contain is defined by the Kenya eClaims IG (OQ-FHIR-01, OQ-CLM-03).
