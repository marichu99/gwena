# ADR-0004: Transactional outbox for outbound HIE calls

**Status:** Accepted (implementation Phase 3–4) · **Date:** 2026-11-24

## Context

Facility connectivity is unreliable and some facility networks block AfyaLink. A claim must never be
lost, and must never be submitted twice.

## Decision

- State-changing HIE calls (claim, preauth, patient update, visit close) are recorded as an
  `outbox_message` row in the same database transaction as the business change.
- Each row has a unique idempotency key: `sha256(tenantId, operation, businessKey)`, where the business
  key includes the claim revision.
- Scheduled workers in the API process claim due rows with `SELECT … FOR UPDATE SKIP LOCKED`, so several
  instances can run safely without a separate broker, and send them through `hie-core` with retry and
  backoff.
- After the retry budget is spent, a row moves to `DEAD_LETTER` and shows on an operator screen for
  inspection and replay.
- If AfyaLink supports server-side de-duplication (OQ-GEN-05), the key is also sent to AfyaLink.

## Consequences

- Postgres is the only source of truth and the only queue, so there is no broker to run, back up or lose.
- Periodic singleton jobs (claim status polling, ICD-11 and catalogue sync) use ShedLock so only one
  instance runs each job at a time.
- The UI must show "queued / sending / sent / failed" states for these operations.
