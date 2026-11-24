# DHA readiness questionnaire (AfyaConnect)

DHA's AfyaConnect portal (`afyaconnect.dha.go.ke` → My apps → readiness, SANDBOX environment) asks every
integrating application 17 questions across 8 steps. These are **requirements**: each question names
something DHA expects an integrated HMIS to do. Each one is mapped to the traceability matrix
(`traceability.md`) and answered honestly with GWENA's current state.

The portal says: "Share your current progress. You can submit again when more integrations are
complete." **Re-submit after each phase**, and update the "GWENA today" column here at the same time.

Captured from the portal on 2026-11-24. Questions 05–07 (step 4) and the options for 11 were not on the
screenshots, so they are marked _not captured_.

| #   | Step                                 | Question                                                                                                                                        | Type            | Options                                                                                             | Traceability                     | GWENA today (2026-11-24)                                              |
| --- | ------------------------------------ | ----------------------------------------------------------------------------------------------------------------------------------------------- | --------------- | --------------------------------------------------------------------------------------------------- | -------------------------------- | --------------------------------------------------------------------- |
| 01  | Onboarding and setup                 | Have you registered on the HIE portal and received your Sandbox credentials?                                                                    | Required        | Yes / No                                                                                            | GEN-01                           | **No**: app registered, credentials pending DHA approval              |
| 02  | Onboarding and setup                 | Have you received the HIE test data for integration testing?                                                                                    | Required        | Yes / No                                                                                            | GEN-01                           | **No**                                                                |
| 03  | Onboarding and setup                 | Which facility levels does your system serve?                                                                                                   | Required, multi | Level 2, 3, 4, 5, …                                                                                 | ADV-01, ADV-02                   | Level 2, 3, 4 (target market)                                         |
| 04  | Registries                           | Which HIE registries has your system integrated with?                                                                                           | Optional, multi | Client Registry (CR), Health Worker Registry (HWR), Facility Registry (FR), None completed yet      | CR-01..07, HWR-01..02, FR-01..02 | None completed yet (Phase 1)                                          |
| 05  | Eligibility and patient verification | _not captured_                                                                                                                                  |                 |                                                                                                     | ELG-*                            |                                                                       |
| 06  | Eligibility and patient verification | _not captured_                                                                                                                                  |                 |                                                                                                     | ELG-*                            |                                                                       |
| 07  | Eligibility and patient verification | _not captured_                                                                                                                                  |                 |                                                                                                     | ELG-*                            |                                                                       |
| 08  | Visits and pre-authorization         | Has your system integrated the Start Claim Visit process?                                                                                       | Required        | Yes / In progress / No                                                                              | ELG-02                           | **No**: designed (ELG-02), not built; needs the visit API (OQ-ELG-02) |
| 09  | Visits and pre-authorization         | Which pre-authorization use cases does your system support?                                                                                     | Optional, multi | General, Surgical, Renal, Optical, Oncology, Imaging, None completed yet                            | CLM-10                           | None completed yet (Phase 3)                                          |
| 10  | Visits and pre-authorization         | Are pre-authorization forms automatically populated with the clinical data the clinician captured, so billing staff don't re-enter it manually? | Required        | Yes, fully / Partially / No                                                                         | CLM-11                           | **No** (Phase 3 design goal: yes, fully)                              |
| 11  | Visits and pre-authorization         | Does your system support elective pre-authorization booking, and link the approved pre-authorization to the claim on the day of the visit?      | Required        | Yes / In progress / No                                                                              | CLM-12                           | **No**                                                                |
| 12  | Claims                               | Which care scenarios does your integration cover?                                                                                               | Optional, multi | Outpatient (OP), Inpatient (IP), ECCIF – Known Patient, ECCIF – Unknown Patient, None completed yet | CLM-13                           | None completed yet                                                    |
| 13  | Claims                               | Has your system integrated claim submission?                                                                                                    | Required        | Yes / In progress / No                                                                              | CLM-05, CLM-09                   | **No** (Phase 3)                                                      |
| 14  | Claims                               | Has your system integrated claim resubmission?                                                                                                  | Required        | Yes / In progress / No                                                                              | CLM-06                           | **No** (Phase 3)                                                      |
| 15  | Claims                               | Are all required clinical documents automatically attached to pre-authorizations and claims?                                                    | Required        | Yes, all / Partially / No                                                                           | CLM-14                           | **No** (Phase 3)                                                      |
| 16  | Claims                               | Does your system support cancellation of claims and pre-authorizations?                                                                         | Optional, multi | Claim cancellation, Pre-authorization cancellation, None completed yet                              | CLM-15                           | None completed yet                                                    |
| 17  | Additional information               | Describe any blockers or pending items                                                                                                          | Free text       |                                                                                                     | —                                | See below                                                             |

## Suggested text for question 17

> Sandbox application registered on AfyaConnect on 24 Nov 2026 and awaiting approval; consumer key and
> secret not yet issued. Pending: sandbox credentials, HIE test data, and API documentation for the
> registry, eligibility/visit, pre-authorization and claims APIs. Payload validation against Kenya Core
> FHIR profiles is in place; registry integration starts once credentials are issued.

## What the questionnaire adds beyond the integration guide checklist

New requirement rows in `traceability.md`:

- **CLM-10** Preauth use cases: General, Surgical, Renal, Optical, Oncology, Imaging. These match the
  eClaims IG preauth profiles (`KenyaImagingPreauth`, `KenyaOncologyPreauth`, `KenyaOpticalPreauth`,
  `KenyaRenalPreauth`, `KenyaSurgicalPreauth`, plus `KenyaClaimBase` for general).
- **CLM-11** Preauth forms auto-populated from the clinician's encounter data. No re-entry by billing.
- **CLM-12** Elective preauth booking, with the approved preauth linked to the claim on the day of the visit.
- **CLM-13** Care scenarios: outpatient, inpatient, ECCIF with a known patient, ECCIF with an **unknown**
  patient (emergency care before identification).
- **CLM-14** Required clinical documents attached automatically to preauths and claims.
- **CLM-15** Cancellation of claims and of preauths.
