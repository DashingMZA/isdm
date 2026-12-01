#!/usr/bin/env bash
# Translation coverage audit.
#
# Reports how much of the English key set each language file covers. Missing
# keys are not an error: I8N lays each file over en.txt, so an untranslated
# key simply shows in English. This makes the gap visible before a release.
#
# Usage: bash source/packaging/tools/translation-audit.sh [--fail-under PCT]
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd)"
LANG_DIR="$ROOT/source/isdm-app/src/main/resources/lang"
EN="$LANG_DIR/en.txt"

[[ -f "$EN" ]] || { echo "no $EN" >&2; exit 1; }

fail_under=""
if [[ "${1:-}" == "--fail-under" ]]; then
  fail_under="${2:?usage: translation-audit.sh [--fail-under PCT]}"
fi

keys() { grep -o '^[A-Za-z0-9_.[:space:]-]*=' "$1" | sed 's/=$//' | sort -u; }

total="$(keys "$EN" | wc -l)"
printf '%-10s %7s %7s %s\n' "file" "keys" "missing" "coverage"
worst=100
for f in "$LANG_DIR"/*.txt; do
  name="$(basename "$f")"
  [[ "$name" == "en.txt" ]] && continue
  have="$(keys "$f" | wc -l)"
  missing="$(comm -23 <(keys "$EN") <(keys "$f") | wc -l)"
  pct=$(( have * 100 / total ))
  (( pct < worst )) && worst=$pct
  printf '%-10s %7d %7d %6d%%\n' "$name" "$have" "$missing" "$pct"
done

echo
echo "English keys: $total; worst language: $worst%"
if [[ -n "$fail_under" ]] && (( worst < fail_under )); then
  echo "below the --fail-under $fail_under% threshold" >&2
  exit 1
fi
