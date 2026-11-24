# Open questions for DHA / SHA

Every item here blocks or shapes work. Code that depends on an answer carries `TODO(DHA-SPEC)` and the
question id. Close a question by adding the answer, its source (document and section, or a dated
sandbox recording) and the date.

**Status key:** Open · Asked (sent to DHA, date) · Answered

Drop source material into `docs/dha/` (anything under NDA goes in `docs/dha/private/`, which is gitignored).

## Framing and certification

| ID         | Question                                                                                                                                                                        | Blocks           | Needed by | Status |
| ---------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------- | --------- | ------ |
| OQ-CERT-01 | Confirm the integration guide's wording that integration must be native to the HMIS with no middleware, and that a vendor HMIS embedding its own integration library meets this | Whole approach   | Phase 1   | Open   |
| OQ-CERT-02 | Is certification per product version, per deployment, or per facility? Does one certificate cover both multi-tenant SaaS and on-prem installs of the same version?              | Deployment model | Phase 5   | Open   |
| OQ-CERT-03 | If Trovana Hub licenses `hie-core` to another vendor, is that vendor's HMIS certified separately, and does DHA need to be notified of the shared component?                     | SDK strategy     | Later     | Open   |
| OQ-CERT-04 | Official certification test scripts / lab checklist, evidence format (screenshots, logs), and how a lab session is booked                                                       | Test evidence    | Phase 1   | Open   |
| OQ-CERT-05 | Certification application form, fees, dossier contents and turnaround                                                                                                           | Phase 5          | Phase 5   | Open   |
| OQ-CERT-06 | Process and re-certification rules for releases after certification (what changes trigger re-testing)                                                                           | Release process  | Phase 5   | Open   |

## General / gateway

| ID        | Question                                                                                                    | Blocks                            | Needed by | Status |
| --------- | ----------------------------------------------------------------------------------------------------------- | --------------------------------- | --------- | ------ |
| OQ-GEN-01 | UAT/sandbox and production base URLs; API versioning scheme                                                 | All modules                       | Phase 1   | Open   |
| OQ-GEN-02 | Rate limits and quotas per client / facility                                                                | Retry policy, polling interval    | Phase 1   | Open   |
| OQ-GEN-03 | Required request headers (facility code, correlation id, user/practitioner context?)                        | All modules                       | Phase 1   | Open   |
| OQ-GEN-04 | Error response format and full error-code catalogue (OperationOutcome or custom?)                           | `hie-core` `HieErrorKind` mapping | Phase 1   | Open   |
| OQ-GEN-05 | Does AfyaLink support a client idempotency key (header or `Bundle.identifier`) to de-duplicate submissions? | Claim/preauth safety              | Phase 3   | Open   |
| OQ-GEN-06 | Logging/audit expectations from DHA on the HMIS side (retention period, fields)                             | SEC-06                            | Phase 4   | Open   |
| OQ-GEN-07 | Is FHIR R4 used for every module, or are some APIs non-FHIR JSON?                                           | Builders                          | Phase 1   | Open   |

## Authentication

| ID         | Question                                                                                                                      | Blocks            | Needed by | Status |
| ---------- | ----------------------------------------------------------------------------------------------------------------------------- | ----------------- | --------- | ------ |
| OQ-AUTH-01 | OAuth 2.0 grant type, token endpoint, scopes                                                                                  | `TokenProvider`   | Phase 1   | Open   |
| OQ-AUTH-02 | Are credentials issued per vendor, per facility, or both? How does a multi-tenant SaaS identify which facility a call is for? | Tenancy model     | Phase 1   | Open   |
| OQ-AUTH-03 | Token lifetime, refresh-token support, revocation                                                                             | Token cache       | Phase 1   | Open   |
| OQ-AUTH-04 | Is mTLS or IP allowlisting required in addition to OAuth?                                                                     | Deployment, FM-04 | Phase 1   | Open   |

## Client Registry (CR)

| ID       | Question                                                                                                                                                           | Blocks                       | Needed by | Status |
| -------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ---------------------------- | --------- | ------ |
| OQ-CR-01 | Search API: supported identifier types (national ID, birth cert, passport, refugee ID, alien ID, CR ID…), name/DOB/phone search semantics, fuzzy match, pagination | CR-01                        | Phase 1   | Open   |
| OQ-CR-02 | Response when there is no match vs multiple matches vs partial match                                                                                               | CR-01 failed-search handling | Phase 1   | Open   |
| OQ-CR-03 | Which response fields are encrypted, and with what algorithm and mode?                                                                                             | CR-02                        | Phase 1   | Open   |
| OQ-CR-04 | How decryption keys are issued (format, per vendor or per facility, delivery channel) and rotated                                                                  | CR-02 key storage            | Phase 1   | Open   |
| OQ-CR-05 | Any DHA rules on who may trigger decryption and how it must be audited                                                                                             | CR-02 access control         | Phase 1   | Open   |
| OQ-CR-06 | Registration: required fields, default PIN rules, PIN-change flow, the AfyaYangu login guidance text to show patients                                              | CR-03                        | Phase 1   | Open   |
| OQ-CR-07 | Update: "encrypted with patient PIN" — exact mechanism, conflict/version semantics, error codes                                                                    | CR-05                        | Phase 1   | Open   |
| OQ-CR-08 | Dependents: how spouse/children are linked and returned; relationship code system                                                                                  | CR-06                        | Phase 1   | Open   |
| OQ-CR-09 | Consent: is there an HIE consent API or resource, or is consent local-only?                                                                                        | CR-07                        | Phase 4   | Open   |
| OQ-CR-10 | Which CR fields may be cached locally, and for how long, under DHA policy                                                                                          | CR-04                        | Phase 1   | Open   |

## Eligibility and visits

| ID        | Question                                                                                                                                                | Blocks                 | Needed by | Status |
| --------- | ------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------------- | --------- | ------ |
| OQ-ELG-01 | Eligibility request/response; how ineligibility reasons are coded                                                                                       | ELG-01                 | Phase 1   | Open   |
| OQ-ELG-02 | SHA visit creation: required parameters, confirmation fields, cancel/close semantics                                                                    | ELG-02                 | Phase 1   | Open   |
| OQ-ELG-03 | Scheme detail per SHIF, ECCIF, PCIF, POMF, ECDF: status, coverage periods, limits, balances, waiting periods — returned by API or from published rules? | ELG-03                 | Phase 1   | Open   |
| OQ-ELG-04 | Official remediation guidance per ineligibility reason (e.g. contributions in arrears) to show staff                                                    | ELG-01 suggested fixes | Phase 1   | Open   |

## Facility Registry

| ID       | Question                                                                                                | Blocks                | Needed by | Status                                                                                                                                                         |
| -------- | ------------------------------------------------------------------------------------------------------- | --------------------- | --------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| OQ-FR-01 | Facility identifier system(s) used by the HIE (KMHFR code, FID, SHA provider code?) and how they relate | FR-01, Facility model | Phase 1   | Partly answered by Kenya Core: identifier types `fid`, `fr-code` (`FID-NN-NNNNNN-N`), provider licence, registration number. Confirm which the HIE search uses |
| OQ-FR-02 | Search parameters (code, name, location, level) and the KEPH level vocabulary (e.g. "LEVEL 3A"/"3B")    | FR-01, FM-01          | Phase 1   | Partly answered: Kenya Core `FacilityLevelCS` = LEVEL-2, 3A, 3B, 4, 5, 6A, 6B. Search parameters still unknown                                                 |
| OQ-FR-03 | Correct process when the HIE facility level differs from the facility's own record                      | FM-01                 | Phase 1   | Open                                                                                                                                                           |

## Practitioner (Health Worker) Registry

| ID        | Question                                                                                                                            | Blocks         | Needed by | Status                                                                                                                                                              |
| --------- | ----------------------------------------------------------------------------------------------------------------------------------- | -------------- | --------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| OQ-HWR-01 | Search by ID number and by registration number: which regulators (KMPDC, NCK, PPB, KMLTTB, COC…) and how the regulator is specified | HWR-01         | Phase 1   | Partly answered: Kenya Core defines identifier systems (registration number, Slade code, registry ID, national ID) and 13 regulator codes. API search still unknown |
| OQ-HWR-02 | Licence validity fields, and whether an expired licence must block claims                                                           | HWR-02, CLM-05 | Phase 1   | Open                                                                                                                                                                |
| OQ-HWR-03 | Process when a practitioner is not found in the HIE                                                                                 | FM-02          | Phase 1   | Open                                                                                                                                                                |

## Claims, preauth and terminology

| ID         | Question                                                                                                                                                                                                                                                                       | Blocks         | Needed by | Status                                                                                                |
| ---------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | -------------- | --------- | ----------------------------------------------------------------------------------------------------- |
| OQ-CLM-01  | SHA Interventions Catalogue: format, how versions are published, how to get changes                                                                                                                                                                                            | CLM-01         | Phase 3   | Open                                                                                                  |
| OQ-CLM-02  | Which interventions require preauth, and per facility level                                                                                                                                                                                                                    | CLM-02, ADV-02 | Phase 3   | Open                                                                                                  |
| OQ-CLM-03  | Preauth and claim bundle structure: required resources and extensions, attachments                                                                                                                                                                                             | CLM-03, CLM-05 | Phase 3   | Open                                                                                                  |
| OQ-CLM-04  | Claim status lifecycle and codes; recommended polling interval; is there a callback/subscription option?                                                                                                                                                                       | CLM-06         | Phase 3   | Open                                                                                                  |
| OQ-CLM-05  | Resubmission rules: new claim vs amended claim, reference to the original, time limits                                                                                                                                                                                         | CLM-06         | Phase 3   | Open                                                                                                  |
| OQ-CLM-06  | How SHA-payable amount, co-pay and partial payment are expressed in responses                                                                                                                                                                                                  | CLM-07         | Phase 3   | Open                                                                                                  |
| OQ-CLM-07  | Process for benefit-package mapping gaps (service has no SHA code)                                                                                                                                                                                                             | FM-03          | Phase 3   | Open                                                                                                  |
| OQ-CLM-08  | Preauth API per use case (General, Surgical, Renal, Optical, Oncology, Imaging): which eClaims profile each uses, required supporting information and attachments                                                                                                              | CLM-10         | Phase 3   | Open                                                                                                  |
| OQ-CLM-09  | Elective preauth booking: how a booked preauth is referenced from the later claim, validity window, and what happens if the visit date changes                                                                                                                                 | CLM-12         | Phase 3   | Open                                                                                                  |
| OQ-CLM-10  | ECCIF unknown-patient flow: how to start a visit and claim before the patient is identified, and how to reconcile once the CR identity is known                                                                                                                                | CLM-13         | Phase 2   | Open                                                                                                  |
| OQ-CLM-11  | Attachment API: upload endpoint (Kenya Core invariant points at `https://api-edi.provider.sha.go.ke/media/edi/`), allowed formats, size limits, and the required documents per preauth/claim type                                                                              | CLM-14         | Phase 3   | Open                                                                                                  |
| OQ-CLM-12  | Claim and preauth cancellation: API, allowed states and reasons                                                                                                                                                                                                                | CLM-15         | Phase 3   | Open                                                                                                  |
| OQ-ELG-05  | Readiness questionnaire questions 05–07 (Eligibility and patient verification) were not captured; record them                                                                                                                                                                  | ELG-*          | Phase 1   | Open (internal)                                                                                       |
| OQ-ELG-06  | Can an SHA visit be started when cover is not confirmed (not eligible, or the check failed)? GWENA currently allows it after staff confirm they told the patient, and never blocks emergencies. Is that acceptable, and is there an official script for informing the patient? | ELG-02         | Phase 1   | Open                                                                                                  |
| OQ-TERM-01 | ICD-11 release mandated by DHA; OCL (ilm-hie.dha.go.ke) API access, auth and bulk export for local cache                                                                                                                                                                       | CLM-04         | Phase 3   | Open. Kenya Core references OCL at `nhts.dha.go.ke`, not `ilm-hie.dha.go.ke`: which is authoritative? |
| OQ-TERM-02 | Rules for primary vs secondary diagnoses and ICD-11 post-coordination in claims                                                                                                                                                                                                | CLM-05         | Phase 3   | Open                                                                                                  |
| OQ-TERM-03 | Which ICD-11 system URI is canonical in HIE payloads? Kenya Core uses three different ones (see `docs/dha/sources.md`)                                                                                                                                                         | CLM-04, CLM-05 | Phase 3   | Open                                                                                                  |

## FHIR profiles

| ID         | Question                                                                                                                                                                                       | Blocks                   | Needed by | Status                                                                                                                                                                                          |
| ---------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------ | --------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| OQ-FHIR-01 | Package ids, canonical URLs and versions of the Kenya Core, eClaims, ePrescription and Patient Summary IGs                                                                                     | `fhir-profiles`          | Phase 1   | Partly answered: `ke.fhir.core` / `https://fhir.dha.go.ke/core` from public FSH sources (unofficial build, see `docs/dha/sources.md`). eClaims is a 0.1.0 draft. Official packages still needed |
| OQ-FHIR-02 | Does DHA run a validation endpoint, or must vendors validate locally?                                                                                                                          | Validator choice         | Phase 3   | Open                                                                                                                                                                                            |
| OQ-FHIR-03 | Which IG versions does the certification lab test against?                                                                                                                                     | Test evidence            | Phase 3   | Open                                                                                                                                                                                            |
| OQ-FHIR-04 | eClaims profiles do not derive from Kenya Core profiles. Must a claim bundle satisfy both? Will eClaims be rebased on Core?                                                                    | CLM-05                   | Phase 3   | Open                                                                                                                                                                                            |
| OQ-FHIR-05 | Are the IntelliSOFT-Consulting GitHub repos the authoritative IG source, and which commit/version will the certification lab test against? Is `kenya-interoperability-testbed` the lab's tool? | Validator, test evidence | Phase 1   | Open                                                                                                                                                                                            |

## Legal, compliance and operations

| ID          | Question                                                                                                  | Blocks               | Needed by        | Status                      |
| ----------- | --------------------------------------------------------------------------------------------------------- | -------------------- | ---------------- | --------------------------- |
| OQ-LEGAL-01 | Data retention periods and archiving rules under the Health Information Management Procedures regulations | SEC-08               | Phase 4          | Open                        |
| OQ-LEGAL-02 | Data residency: must PHI be hosted in Kenya, and are certain cloud regions approved?                      | Hosting              | Phase 0 decision | Open                        |
| OQ-LEGAL-03 | ODPC registration requirements for Trovana Hub as data processor; DPIA expectations                       | Dossier              | Phase 5          | Open                        |
| OQ-OPS-01   | Egress domains/IPs for AfyaLink that facility firewalls must allow                                        | FM-04, install guide | Phase 1          | Open                        |
| OQ-OPS-02   | Trovana Hub's hosting provider and region for SaaS                                                        | Deployment           | Phase 4          | Open (Trovana Hub decision) |

## Product / UX

| ID       | Question                                                                                                              | Blocks | Needed by | Status          |
| -------- | --------------------------------------------------------------------------------------------------------------------- | ------ | --------- | --------------- |
| OQ-UX-01 | Swahili labels need review by a native speaker familiar with clinical and SHA terms (e.g. "Ustahiki" for eligibility) | Web UI | Phase 2   | Open (internal) |
