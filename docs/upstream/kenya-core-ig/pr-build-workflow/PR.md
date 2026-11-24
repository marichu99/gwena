**Title:** Add CI workflow: build the IG on every push/PR and publish package.tgz on version tags

Follows up on #69.

**What this adds** — `.github/workflows/build-ig.yml`:

- On every push to `main` and every PR: builds the IG with the official HL7 IG Publisher (pinned
  version) inside the `hl7fhir/ig-publisher-base` image, and uploads `package.tgz`, `qa.html` and the
  rendered site as workflow artifacts. FSH or publisher errors show up in PR review.
- On a `v*` tag (e.g. `v1.0.0`): also creates a GitHub Release with `package.tgz` and `qa.html` attached,
  giving implementers a stable, versioned package to validate against.

**What it doesn't change:** no IG content, and the existing Dockerfile and `_gen*` scripts are untouched.
Only the release job has `contents: write`; everything else runs read-only.

**Tested:** ran on a fork. <!-- link to the fork's successful run, and size/contents of package.tgz -->
