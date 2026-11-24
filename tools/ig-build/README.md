# Kenya FHIR IG package build

Builds the Kenya FHIR Implementation Guide packages (`package.tgz` in the standard FHIR NPM format) that
GWENA's validator loads from `packages/fhir-profiles/src/main/resources/ig-packages/`.

```bash
tools/ig-build/build-igs.sh      # needs git, node (npx) and network access to GitHub, npm and packages.fhir.org
```

## Why we build them ourselves

On 2026-11-24 no published package existed for the Kenya IGs: `fhir.dha.go.ke/core/package.tgz` returned
404, the packages were not in the FHIR package registry, and the hosted IG sites did not respond. The FSH
sources are public on GitHub (IntelliSOFT-Consulting), so we build from a **pinned commit**.

These packages are **unofficial**. Each carries an `x-build` block in its `package.json` recording the
source repo, commit and builder, and `IgPackages.java` marks them `official = false`. When DHA publishes
packages, replace these with the official files and record that in `docs/open-questions.md` (OQ-FHIR-01).

## How it works

1. Reads `igs.conf` (repo, commit, package id, version).
2. Extracts that commit with `git archive`. Nothing from the upstream repo is executed.
3. Runs SUSHI (pinned version, set in `build-igs.sh`) to turn FSH into FHIR JSON.
4. `assemble-package.mjs` lays the JSON out as a FHIR NPM package: conformance resources in `package/`,
   examples in `package/example/`, plus `package.json` and `.index.json` files.
5. Writes a deterministic tarball. Rebuilding the same commit gives the same SHA-256.

This uses SUSHI only, not the full HL7 IG Publisher. StructureDefinitions therefore carry differentials
without pre-computed snapshots; the HAPI validator generates snapshots at load time.

## Current packages

| Package        | Version | Source                                              | SHA-256                                                            |
| -------------- | ------- | --------------------------------------------------- | ------------------------------------------------------------------ |
| `ke.fhir.core` | 1.0.0   | `IntelliSOFT-Consulting/Kenya-core-FHIR-IG@8682a6a` | `4c4045c0be1d9eaefd0142885dc5695d992b6d0c98d352e8d013bed9d4e54afc` |

To bump a version: change the commit in `igs.conf`, rerun the script, run `./mvnw verify` (the validator
tests re-check every IG example), and update this table.
