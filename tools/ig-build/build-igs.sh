#!/usr/bin/env bash
# Rebuilds the Kenya FHIR IG packages listed in igs.conf into packages/fhir-profiles/src/main/resources/ig-packages/.
# Reproducible: pinned git commit + pinned SUSHI version. Requires git, node/npx, tar.
# The upstream repos are only read (FSH sources); none of their scripts are executed.
set -euo pipefail

SUSHI_VERSION="3.21.1"
here="$(cd "$(dirname "$0")" && pwd)"
repo_root="$(cd "$here/../.." && pwd)"
out_dir="$repo_root/packages/fhir-profiles/src/main/resources/ig-packages"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
mkdir -p "$out_dir"

grep -vE '^\s*(#|$)' "$here/igs.conf" | while IFS='|' read -r key repo commit pkg_id pkg_version; do
  echo "==> $key ($pkg_id#$pkg_version) from $repo @ $commit"
  src="$work/$key/src"
  mkdir -p "$src"
  git clone --quiet --filter=blob:none --no-checkout "$repo" "$work/$key/git"
  git -C "$work/$key/git" archive "$commit" | tar -x -C "$src"

  # SUSHI only parses FSH and config; it does not run anything from the repo.
  (cd "$work" && npx -y "fsh-sushi@$SUSHI_VERSION" build "$src" > "$work/$key/sushi.log" 2>&1) || {
    tail -40 "$work/$key/sushi.log"; exit 1; }
  grep -E 'Errors|Warnings' "$work/$key/sushi.log" | tail -1

  node "$here/assemble-package.mjs" "$src" "$work/$key/out" "$pkg_id" "$pkg_version" "$repo" "$commit" "$SUSHI_VERSION"
  # Deterministic tarball: fixed mtime/owner and sorted entries, so rebuilds give identical bytes.
  tar --sort=name --mtime='1970-01-01 00:00:00Z' --owner=0 --group=0 --numeric-owner \
      -C "$work/$key/out" -cf - package | gzip -n > "$out_dir/$pkg_id-$pkg_version.tgz"
  sha256sum "$out_dir/$pkg_id-$pkg_version.tgz"
done
