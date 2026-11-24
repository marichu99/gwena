# ADR-0003: Application-level envelope encryption for PHI

**Status:** Accepted (implementation Phase 4; schema follows it from Phase 1) · **Date:** 2026-11-24

## Context

PHI (identifiers and clinical data) must be encrypted at rest with a key rotation procedure. Options:
disk encryption only; Postgres `pgcrypto`; or application-level encryption.

## Decision

- Encrypt PHI fields in the application with AES-256-GCM before they reach Postgres. Store them as
  `Bytes` columns suffixed `Enc`, including a key-version header.
- Each tenant has its own data encryption key (DEK). DEKs are stored wrapped by a key-encryption key
  (KEK) held in a vault/KMS that runs in Kenya or on the on-prem host.
- Searchable identifiers (national ID, phone, CR ID) also store an HMAC-SHA256 blind index with a
  separate per-tenant key, for exact-match lookup.
- Disk/volume and backup encryption remain as a second layer.

## Why not pgcrypto

With pgcrypto, keys and plaintext pass through SQL statements and can surface in database logs, query
stats and replicas. Application-level encryption keeps keys and plaintext out of the database entirely.

## Consequences

- No SQL `LIKE`/range queries on encrypted fields. Name search uses normalised blind-index tokens or
  goes to the Client Registry.
- KEK rotation re-wraps DEKs only. DEK rotation needs a background re-encryption job (runbook in Phase 4).
