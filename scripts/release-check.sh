#!/usr/bin/env bash
# Release preflight for ISDM.
#
# Usage:
#   bash scripts/release-check.sh [tag]
#   bash scripts/release-check.sh --checksums <dir>
#
# With a tag (default: read currentVersion from app-version.json), verifies
# the release tag matches currentVersion (tags are v<currentVersion>-isdm or
# bare v<currentVersion>). With --checksums, writes SHA256SUMS.txt for every
# installer/archive in the given directory (the exact bytes the in-app updater
# verifies against).
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
VERSION_FILE="$ROOT/source/isdm-app/src/main/resources/app-version.json"

current_version() {
  sed -n 's/.*"currentVersion"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' "$VERSION_FILE" | head -1
}

if [[ "${1:-}" == "--checksums" ]]; then
  dir="${2:?usage: release-check.sh --checksums <dir>}"
  cd "$dir"
  rm -f SHA256SUMS.txt
  # sha256sum on Linux/macOS portable enough; skip the sums file itself.
  for f in *; do
    [[ -f "$f" && "$f" != "SHA256SUMS.txt" ]] || continue
    case "$f" in *.zip|*.msi|*.exe|*.dmg|*.deb|*.rpm|*.zst|*.tar.gz|*.flatpak|*.jar)
      sha256sum -- "$f" >> SHA256SUMS.txt
      ;;
    esac
  done
  sort -o SHA256SUMS.txt SHA256SUMS.txt
  echo "Wrote $dir/SHA256SUMS.txt ($(wc -l < SHA256SUMS.txt) entries)"
  cat SHA256SUMS.txt
  exit 0
fi

VERSION="$(current_version)"
[[ -n "$VERSION" ]] || { echo "no currentVersion in $VERSION_FILE" >&2; exit 1; }
echo "currentVersion: $VERSION"

TAG="${1:-}"
if [[ -n "$TAG" ]]; then
  # Tags look like v9.1.0-isdm or v9.1.0; compare the numeric core only.
  core="$(echo "$TAG" | sed -E 's/^v([0-9]+\.[0-9]+\.[0-9]+).*/\1/')"
  if [[ "$core" == "$VERSION" ]]; then
    echo "tag $TAG matches currentVersion $VERSION"
  elif [[ "$TAG" =~ ^v0\. ]]; then
    # Legacy release-line tags (v0.4.0-isdm): the updater compares the engine
    # version (currentVersion), not the tag, so these predate alignment.
    echo "tag $TAG is a legacy v0.x release tag; engine version is $VERSION"
  else
    echo "MISMATCH: tag $TAG (core $core) != currentVersion $VERSION" >&2
    echo "Bump currentVersion in app-version.json or retag before releasing." >&2
    exit 1
  fi
fi
echo "OK"
