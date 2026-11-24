# Contribution drafts for IntelliSOFT-Consulting/Kenya-core-FHIR-IG

**Status (2026-11-24):** issues 1 and 2 were opened in neutral wording as
[#69](https://github.com/IntelliSOFT-Consulting/Kenya-core-FHIR-IG/issues/69) and
[#70](https://github.com/IntelliSOFT-Consulting/Kenya-core-FHIR-IG/issues/70). The PR (3) waits for
the maintainers' reply and a test run on a fork.

Upstream context (2026-11-24): no releases, no issues from outside contributors, and every merged PR so far is
from the maintainer. Starting with an issue is the polite approach, and the PR follows once the maintainers
say they want it.

| #   | What                                                                                                                                                           | File                                                       | Proposed order                 |
| --- | -------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------- | ------------------------------ |
| 1   | Issue: publish `package.tgz` (GitHub Releases) and offer a CI workflow                                                                                         | [01-issue-publish-package.md](01-issue-publish-package.md) | First                          |
| 2   | Issue: consistency findings (ICD-11 URIs, ethnicity slice, licence file, eClaims/Core relationship)                                                            | [02-issue-consistency.md](02-issue-consistency.md)         | With or after 1                |
| 3   | PR: GitHub Actions workflow that builds the IG with the official HL7 IG Publisher on every push/PR and attaches `package.tgz` to a GitHub Release on `v*` tags | [pr-build-workflow/](pr-build-workflow/)                   | After maintainers respond to 1 |

## Plan for the PR

1. Fork the repo to your account.
2. Push the workflow to a branch of the fork and let it run on the fork's Actions. **It has not been run
   yet.** It needs one real run to confirm the HL7 image builds this IG.
3. Check the produced `package.tgz` against ours (`tools/ig-build`): same profiles, and the examples
   validate.
4. Open the PR with [pr-build-workflow/PR.md](pr-build-workflow/PR.md) as the description.

## Things to decide before posting

- Whether to say who you are, e.g. "we are building an HMIS that integrates with the HIE". It adds
  credibility and context, but names Trovana Hub publicly. The drafts leave a placeholder.
- Whether to also raise the eClaims findings on the eClaims repo (finding 4 in issue 2 concerns both).
