# Source register

Every external specification GWENA is built from, with the exact version used. "Official" means published
by DHA/SHA through an official channel; anything else must be confirmed with DHA before certification.

| Source                                                                                                     | What it is                                                                                                                           | Version used                                                                                                            | Official?                                                                   | Retrieved  | Notes                                                                                                                                                                                                                                           |
| ---------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------ | ----------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------- | ---------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| AfyaConnect developer portal (`afyaconnect.dha.go.ke`)                                                     | DHA portal for registering integrating apps, issuing sandbox credentials (consumer key/secret) and running a readiness questionnaire | App "GWENA HMIS Integration" registered 2026-11-24 in the SANDBOX domain: pending approval, 1 tenant, 12 API categories | **Yes** (DHA)                                                               | 2026-11-24 | Credentials are only shown after approval. The readiness questionnaire has 8 steps and 17 questions (11 required): onboarding, registries, eligibility and patient verification, visits and preauth, claims, additional info, review and submit |
| [Kenya-core-FHIR-IG](https://github.com/IntelliSOFT-Consulting/Kenya-core-FHIR-IG)                         | Kenya Core FHIR IG, FSH sources. Package `ke.fhir.core`, canonical `https://fhir.dha.go.ke/core`                                     | commit `8682a6a` (2026-09-08), config version 1.0.0                                                                     | **No** (repo describes itself as a draft; DHA named as publisher in config) | 2026-11-24 | Built into `ke.fhir.core-1.0.0.tgz` by `tools/ig-build`. Findings below                                                                                                                                                                         |
| [Kenya-eClaims-FHIR-IG](https://github.com/IntelliSOFT-Consulting/Kenya-eClaims-FHIR-IG)                   | Kenya eClaims IG, FSH sources. Package `ke.fhir.eclaims`                                                                             | commit `185e5c4` (2026-10-08), version 0.1.0, `ci-build`                                                                | **No** (draft)                                                              | 2026-11-24 | Not bundled yet (Phase 3)                                                                                                                                                                                                                       |
| [kenya-interoperability-testbed](https://github.com/IntelliSOFT-Consulting/kenya-interoperability-testbed) | GITB-based conformance test suites (Kenya Core, ePrescription, Patient Summary)                                                      | commit `320a916` (2026-09-23)                                                                                           | Unknown                                                                     | 2026-11-24 | No eClaims suite. Candidate for pre-certification testing (OQ-CERT-04)                                                                                                                                                                          |

## Findings in Kenya Core @ 8682a6a

1. **ICD-11 has three different URIs.** `Condition.code` is bound to `http://id.who.int/icd/release/11-mms`,
   the aliases define `https://fhir.sha.go.ke/fhir/terminology/CodeSystem/icd-11`, and WHO's system URI is
   `http://id.who.int/icd/release/11/mms`. (OQ-TERM-03)
2. **eClaims does not derive from Core.** eClaims profiles use base FHIR resources as parents and do not
   depend on `ke.fhir.core`, although Core's index page says domain IGs derive from Core. (OQ-FHIR-04)
3. The Patient extension slice `citizenship` holds an ethnicity code bound to a New Zealand ethnic-group
   value set.
4. Five of six narrative pages (business requirements, processes, concepts, personas, scenarios) are empty.
5. Identifier formats are **warnings**, not errors: national ID 8 digits, CR ID / SHA number
   `CR` + 13 digits + `-seq`, household `HH…`, phone `+254` + 9 digits. Whether 7-digit national IDs remain
   valid should be confirmed.
6. Facility level codes are hyphenated (`LEVEL-3A`); registry data elsewhere uses `LEVEL 3A`. (FM-01)
7. Terminology server referenced is OCL at `nhts.dha.go.ke`, not `ilm-hie.dha.go.ke`. (OQ-TERM-01)
8. The repo has no LICENSE file; `sushi-config.yaml` declares CC0-1.0.
9. 25 of 26 bundled examples validate with HAPI 9.0.0. The `Measure` example fails because its criteria
   need CQL libraries the IG does not ship.
