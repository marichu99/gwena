# ADR-0001: HIE integration is an in-process library inside the certified HMIS

**Status:** Accepted · **Date:** 2026-11-24

## Context

DHA's HMIS integration guide requires integration to be native to the HMIS, using official AfyaLink APIs
only, with no outside middleware, intermediaries or third-party interfaces. Certification applies to the
solution the facility uses. Trovana Hub also wants to license its integration work to other HMIS vendors
later.

## Decision

- GWENA is a full (lean) HMIS, and that HMIS is what gets certified.
- All AfyaLink logic lives in `packages/hie-core`, linked into the GWENA API and worker processes. It
  never runs as a separate service, sidecar, proxy or gateway.
- `hie-core` depends only on its own port interfaces, with no framework, database or UI imports, so it
  can be shipped as an SDK that another vendor embeds natively in their own HMIS.

## Consequences

- GWENA must implement real facility workflows, not only integration screens.
- An "integration bridge for uncertified HMIS" product is ruled out.
- Licensing `hie-core` requires each licensee's HMIS to be certified on its own merits (OQ-CERT-03).
- If DHA guidance contradicts this framing, work stops and the decision is revisited (OQ-CERT-01).
