# AfyaLink public API documentation: digest

**Source:** DHA's public HIE documentation at <https://hie-docs.dha.go.ke> (Zudoku), linked from the
AfyaConnect developer portal footer (<https://afyaconnect.dha.go.ke/docs>). Retrieved 2026-11-24. Some
pages were also pasted by the product owner from the AfyaConnect portal on the same day.

**Status:** official and public, but **pre-sandbox**. Field names, paths and enum values below are copied
from the pages; nothing here has been checked against a live response yet. Every item becomes "confirmed"
only when a sandbox recording matches it (`tools/mock-afyalink/recordings`). Where the docs contradict
themselves, the conflict is listed at the end and in `docs/open-questions.md`. This digest records
facts; it does not reproduce the pages' prose.

All paths are relative to the UAT base URL `https://ilm-dev.dha.go.ke/uat-middleware/api/v1`. The
production base URL is not published (OQ-GEN-01).

> **Middleware wording.** DHA calls its own API layer "the middleware" (the base URL contains
> `uat-middleware`). That is DHA's gateway, i.e. AfyaLink itself. GWENA still calls it directly from
> `hie-core`, in-process, with no proxy of ours in between, so ADR-0001 and the CLAUDE.md rule stand.

## 1. Authentication

Page: `/auth/authentication`, `/docs/authentication/getting-started/intro`.

| Item             | Value                                                                                        |
| ---------------- | -------------------------------------------------------------------------------------------- |
| Get access token | `POST /tenants/token`                                                                        |
| Request fields   | `client_id` (required), `client_secret` (required)                                           |
| Content type     | cURL example: `application/x-www-form-urlencoded`; body example: JSON (conflict, OQ-AUTH-05) |
| `grant_type`     | Not documented                                                                               |
| Response 200     | `access_token`, `expires_in` (integer), `token_type`                                         |
| Errors           | `400`, `500`; no bodies documented                                                           |
| Use              | `Authorization: Bearer <access_token>` on every other call                                   |

## 2. Facility identification

Page: Getting Started > Facility Identification (pasted from the portal).

- **Facility-scoped token**: the token carries the claims `facility_id` and `facility_id_type`; no extra
  data needed per request.
- **Service-account / organisation (multitenant) token**: no facility claim. Every request must carry
  both `X-Facility-Id` (registry identifier, example format `FID-47-115307-8`) and `X-Facility-Id-Type`
  (currently only `fr-code`).
- If only one header is present, the pair is ignored and the token's claim (if any) is used. If both the
  headers and a token claim are present, the headers win; DHA discourages sending both.
- Managing the right facility per request is the integrator's responsibility.

**For GWENA:** SaaS serves many facilities, so it fits the service-account model: one credential, and
`hie-core` sets the facility headers from the tenant on every call. An on-prem single-facility install
can use a facility-scoped token. Either way the facility must never be taken from user input on the call
path; it comes from the authenticated tenant (OQ-AUTH-02, now largely answered).

## 3. Client Registry: patient search

Page: `/registries/client-registry`.

`GET /patients`

| Query                   | Notes                                                                                                                                     |
| ----------------------- | ----------------------------------------------------------------------------------------------------------------------------------------- |
| `identification_number` | required                                                                                                                                  |
| `identification_type`   | required. Enum: `National ID`, `ClientRegistry ID`, `Birth Notification`, `Birth Certificate`, `Alien ID`, `Refugee ID`, `Mandate Number` |

- Response `id` is used as `patient_id` in later calls (Scenario 5).
- Response fields include `first_name`, `middle_name`, `last_name`, `gender`, `date_of_birth`,
  `deceased_datetime`, `phone`, `identification_number`, `identification_type`,
  `other_identifications[]` {`identification_number`, `identification_type`}, `dependants[]`,
  `unconfirmed_dependants[]`, address fields (`county`, `sub_county`, `ward`, `village_estate`, …),
  employment fields, `kra_pin`, `meta` {`creationTime`, `lastUpdated`, `source`, `versionId`},
  `originSystem` {`record_id`, `system`}, `resourceType`.
- **No search by name, date of birth or phone** is documented: lookup is by identifier only (OQ-CR-01).
- **No encryption is mentioned** on this page (OQ-CR-03, see conflicts).
- Errors: `400`; no bodies documented. No-match behaviour not documented (OQ-CR-02).

## 4. Eligibility

Pages: `/eclaims/eligibility`, Claims > Eligibility Process Overview (pasted).

Process (DHA's order): patient search → eligibility check (the gate: stop if not eligible) → benefits
and sub-benefits → interventions → utilisation / POMSF balance as needed.

`GET /patients/eligibility`

- Query: `identification_number`, `identification_type` (same enum as §3; DHA says prefer
  `ClientRegistry ID`, others are fallbacks).
- Headers: `X-Facility-Id`, `X-Facility-Id-Type` when using a service-account token.
- Response: `requestIdNumber`, `requestIdType` (integer), `memberCrNumber`, `fullName`, `gender`, `age`,
  `dateOfBirth`, `statusCode`, `statusDesc`, `isAlive`, `whitelistedForOTP`,
  `facilityBiometricsEnforced`, `schemes[]`.
- `schemes[]`: `schemeId`, `schemeName`, `memberType`, `policy` {`number`, `startDate`, `endDate`},
  `coverage` {`status`, `startDate`, `endDate`, `reason`, `message`, `possibleSolution`},
  `principalContributor` {`name`, `crNumber`, `idNumber`, `idType`, `relationship`, `employmentType`,
  `employerDetails` {`name`, `jobGroup`}}.
- Scheme names mentioned: `POMSF` (with suffixed variants such as `POMSF-047`; match as a prefix),
  `TSC`, `USALAMA`. Full list not published (OQ-ELG-03).
- Rules stated by DHA:
  - `isAlive` false → the integrator must block all transactions for the patient.
  - `facilityBiometricsEnforced` true → OTP is available only to patients with `whitelistedForOTP`.
  - `whitelistedForOTP` → OTP may be used when biometrics can't be.
- `coverage.reason`, `coverage.message`, `coverage.possibleSolution` give the reason and suggested fix
  (OQ-ELG-04 partly answered; the value sets are not published).
- Errors: `400`; values of `statusCode` / `statusDesc` and `coverage.status` not published.

Further lookups (all `GET`, `patient_id` is the CR id):

| Path                                        | Key params                                                                                 | Returns                                                                                                                                                                                                                        |
| ------------------------------------------- | ------------------------------------------------------------------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| `/patients/benefits`                        | `patient_id`                                                                               | paginated `results[]` with `parentBenefit`, `parentBenefitCode`                                                                                                                                                                |
| `/patients/sub-benefits`                    | `patient_id`, `parent_benefit_code` (e.g. `SHA-19`), `fields`                              | `code`, `name`, `cover` {…`validFrom`, `validTo`, `policyNumber`…}, `status`, `active`, `accessPoint`, `fund`                                                                                                                  |
| `/patients/benefits/interventions`          | `patient_id`, `sub_benefit_code`, `code`, `search`, `access_point`, `page`, `page_size`, … | per intervention: code, tariff, `paymentMechanism`, `fund`, `needsPreauth`, `needsManualPreauthApproval`, `needsMemberAuthorization`, `needsDoctorAuthorization`, `requires{Surgical,Oncology,Renal,Radiology,Optical}Preauth` |
| `/patients/benefits/utilization`            | `patient_id`, `intervention_code` (e.g. `SHA-18-005`)                                      | individual and household max / utilised limits, `limitAvailableAmount`, `nextAvailableDate`, coverage dates                                                                                                                    |
| `/patients/pomsf-balances`                  | `patient_id` (POMSF member number), `policy_year`, `principal_member_number`               | `memberPolicies[]` with `benefit[]` {`benefitCode`, `name`, `limit`, `balance`, `subBenefit[]`}                                                                                                                                |
| `/facilities/{facilityCode}/beds/occupancy` | `facilityCode`                                                                             | bed counts and occupancy by ward type                                                                                                                                                                                          |

## 5. Starting a visit: consent and `POST /claims/visit`

Pages: `/eclaims/start-visit-consent`, `/docs/scenarios/overview`.

**A visit is opened with the patient's consent, by OTP or biometrics, for named interventions.** It
creates the claim. There is no separate "SHA visit" object.

1. OTP path: `GET /patients/contacts` (masked contacts: `id`, `contactValue`, `contactType` e.g. `PHO`,
   `isConfirmed`, `active`) → `POST /claims/otp` (`patient_id`, `intervention_codes`, optional
   `contact_id`; the default contact is used if omitted).
2. Biometrics path: `POST /claims/authorize` → created `PENDING`, returns `token` (later the
   `consent_token`), `guid` and an iframe link where the patient matches fingerprints → `AUTHORIZED` or
   `AUTHORIZED_PENDING_VISIT`.
3. `POST /claims/visit`, body variants "OTP Visit", "Biometrics Visit", "Minors Biometrics Visit":
   - required: `patient_id`, `intervention_codes` (string[], e.g. `["SHA-12-001"]`), `service_type`;
     plus `otp` (OTP path) or `auth_guid` (biometrics path);
   - `service_type` enum: `CAPITATION`, `OUTPATIENT`, `INPATIENT`, `EMERGENCY`;
   - optional practitioner: `practitioner_identification_type` (`registration_number`, `National ID`,
     `Alien ID`, `Refugee ID`), `practitioner_identification_number`, `practitioner_regulation_body`
     (`KMPDC`, `COC`, `NCK`, `PPB`);
   - response includes `claim_id`, `visit_number`, `authorization_guid`, `workflow_state`,
     `interventions[]`, `invoices[]`. Errors: `400`, `403`, `500`.
4. Discard: `POST /claims/close`.

## 6. Claim lifecycle (Scenario 5: SHIF OP FFS normal preauth)

Page: `/docs/scenarios/scenario-5-shif-op-ffs-normal-preauth`. Ordered calls:

1. `POST /tenants/token`
2. `GET /patients` → `id` = `patient_id`
3. `GET /patients/eligibility`
4. `GET /patients/sub-benefits` → `sub_benefit_code`
5. `GET /patients/benefits/interventions` → `intervention_code`, `needsPreauth`, `needsManualPreauthApproval`
6. Consent by OTP (`GET /patients/contacts`, `POST /claims/otp`) or biometrics (`POST /claims/authorize`)
7. `POST /claims/visit` with `service_type: "OUTPATIENT"`
8. `POST /preauths` (`consent_token`, `intervention_code`, form fields, doctor, diagnosis, attachments,
   requested amount)
9. `GET /preauths` (`consent_token`), polled until `FINALISED`
10. `POST /claims/lines` (`consent_token`, `intervention_code`, `unit_price`, `quantity`, `diagnoses`,
    `attachments`); requires the preauth to be `FINALISED`
11. `POST /claims/preview` (`consent_token`)
12. Discharge consent: `POST /claims/otp/discharge` or `POST /claims/authorize`
13. `POST /claims/submit` (`consent_token`, `invoice_number`, `discharge_reason`, and `otp` or
    `discharge_auth_guid`). `discharge_reason`: `RECOVERED`, `REFERRED`, `ABSCONDED`, `OTHER`. A doctor
    must be attached to the claim before submit.

Other scenarios (not yet read): 1 SHIF IP per diem, 2 SHIF IP FFS normal preauth, 3 SHIF IP FFS elective
preauth, 4 SHIF OP FFS elective preauth, 6 UHC OP capitation, **7 ECCIF emergency identified, 8 ECCIF
emergency unidentified** (OQ-CLM-10), all under `/docs/scenarios/`.

## 7. Not yet read

Facility Registry (`/registries/facility-registry`), Health Worker Registry, consent reference pages,
Shared Health Record, Terminology Service, preauth / billing / claim-dispatch references, `/catalog`,
`/changelog`, `/docs/userJourney`, `/docs/goLive`, scenarios other than 5.

## 8. Conflicts and surprises

1. **Token request encoding.** Form-encoded in the cURL example, JSON in the body example; `grant_type`
   absent (OQ-AUTH-05).
2. **`requestIdType` is an integer** in the eligibility response, while `identification_type` is a string
   enum in the request (OQ-ELG-07).
3. **Scheme names.** The DHA checklist lists SHIF, ECCIF, PCIF, POMF, ECDF; the eligibility reference
   names POMSF, TSC, USALAMA, and the scenarios name SHIF, UHC and ECCIF. "POMF" vs "POMSF" (OQ-ELG-03).
4. **No encryption on Client Registry responses** is documented, although our design assumed
   AfyaLink-encrypted patient data and AfyaLink-issued decryption keys (OQ-CR-03).
5. **Claims are JSON REST calls**, not FHIR bundles, in the documented scenarios. GWENA's design assumed
   claim and preauth bundles validated against the Kenya eClaims FHIR IG (OQ-FHIR-05).
6. **Patient search is by identifier only**, not by name, date of birth or phone as the DHA checklist
   item CR-01 describes (OQ-CR-01).
7. All documented endpoints use a UAT host (`ilm-dev.dha.go.ke/uat-middleware`).
