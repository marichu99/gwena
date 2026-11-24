Recorded AfyaLink sandbox exchanges, one JSON file per request/response. See ../server.mjs for the
format. Every file must name its `source` and contain no real patient data.

Files named `docs-*.json` are DHA's published examples from <https://hie-docs.dha.go.ke>, copied exactly
(including DHA's placeholder values such as `"date_of_birth": "date_of_birth"`). They are not sandbox
recordings. Replace or supplement them with `sandbox-*.json` recordings once sandbox access is granted;
see `docs/dha/afyalink-public-api.md`. Query values such as `33333333` are DHA's own examples.

Files named `local-*.json` are GWENA's own compositions of DHA examples, made only so a multi-step flow
can run against the mock (for example, eligibility for the patient that the example search returns).
Each says so in its `source`. They add no field, value or code that DHA's examples don't have.
