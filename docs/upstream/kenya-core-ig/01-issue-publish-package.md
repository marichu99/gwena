**Title:** Publish the built IG package (package.tgz) so implementers can validate against it

Hello, and thanks for maintaining the Kenya Core IG.


**Problem:** implementers can't currently get a machine-readable package of this IG:

- `https://fhir.dha.go.ke/core/package.tgz` returns 404 (the canonical is `https://fhir.dha.go.ke/core`)
- `ke.fhir.core` is not in the FHIR package registry (packages.fhir.org)
- the hosted IG at `igkenyacore.intellisoftkenya.com` was not responding when we checked (2026-11-24)
- the repo has no GitHub Releases

Validators (HAPI FHIR, the HL7 validator, the interoperability testbed) all consume `package.tgz`. Without
it, each implementer has to build the IG locally, from whatever commit they happen to clone, which risks
everyone validating against slightly different rules.

**Proposal:**

1. Tag releases (e.g. `v1.0.0`) and attach the IG Publisher's `output/package.tgz` (and `qa.html`) to a
   GitHub Release.
2. Optionally publish to the FHIR package registry once a version is stable.

We'd be happy to contribute a GitHub Actions workflow that builds the IG with the official HL7 IG
Publisher image on every push and PR (so build errors surface in review) and creates the release
automatically on a `v*` tag. Would you welcome a PR for that?

For reference, building `8682a6a` with SUSHI 3.21.1 gives 0 errors and 0 warnings, and with the HAPI FHIR
9.0.0 validator 25 of the 26 examples validate cleanly. The `Measure` example reports missing CQL libraries.
