**Title:** Consistency findings from implementing against Kenya Core (ICD-11 URIs, ethnicity slice, licence, eClaims base)

Hello. While implementing against Kenya Core at commit `8682a6a`, we noted a few things that could trip up
implementers. Happy to help with PRs for any you agree with.

**1. ICD-11 is referenced with three different URIs**

- `input/fsh/profiles/condition.fsh`: `* code from http://id.who.int/icd/release/11-mms`
- `input/fsh/Aliases.fsh`: `$icd-11 = https://fhir.sha.go.ke/fhir/terminology/CodeSystem/icd-11`
- WHO's ICD-11 MMS system URI as used in FHIR: `http://id.who.int/icd/release/11/mms`

The binding in `condition.fsh` points at a URL that isn't a ValueSet defined in the IG or its
dependencies, so validators can't check diagnosis codes against it. Which URI should `Coding.system` carry
in HIE payloads?

**2. Patient "citizenship" extension slice holds ethnicity bound to a New Zealand value set**

`input/fsh/profiles/patient.fsh` declares `PatientEthnicityExtension named citizenship`, and
`input/fsh/extensions/patient.fsh` binds it to `NZEthnicGroupLevel4VS` ("NZ ethnic-group-level-4"). Was a
Kenyan citizenship or ethnicity value set intended here?

**3. No LICENSE file**

`sushi-config.yaml` declares `license: CC0-1.0`, but the repository has no LICENSE file, so the licence of
the source itself is ambiguous. Adding one would make reuse clear.

**4. Relationship with Kenya eClaims**

The index page says domain IGs derive from Core (e.g. "Kenya-eClaims-Patient derives from Kenya-Core-Patient").
In `Kenya-eClaims-FHIR-IG` (`185e5c4`), the profiles use base resources as parents (`EClaimsPatient` has
Parent: `Patient`) and the IG does not depend on `ke.fhir.core`. Is rebasing eClaims on Core planned? Until
then, should claim bundles satisfy both?

**5. Smaller items**

- Identifier format invariants (national ID 8 digits, CR/SHA number, household number, phone) are
  warnings. Is that intentional, and are 7-digit national IDs valid?
- `business-requirements.md`, `business-processes.md`, `concepts.md`, `generic-personas.md` and
  `user-scenarios.md` are empty.
- Facility level codes are `LEVEL-3A` etc., while registry data commonly shows `LEVEL 3A`. A note on
  mapping would help implementers.
