#!/usr/bin/env bash
# WCAG contrast helper: prints the contrast ratio of the gold palette pairs.
# Usage: bash scripts/contrast.sh
# Needs node, bun or deno on PATH (the repo's extension build already needs node).
set -euo pipefail
JS='
const lin = c => { c /= 255; return c <= 0.03928 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4 };
const L = ([r, g, b]) => 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b);
const ratio = (a, b) => { const x = L(a), y = L(b); const [hi, lo] = x < y ? [y, x] : [x, y]; return (hi + 0.05) / (lo + 0.05); };
const pairs = [
  ["LIGHT text   #1A1508 on #FBF6E9", [26,21,8],    [251,246,233]],
  ["LIGHT muted  #7A6A3A on #FBF6E9", [122,106,58], [251,246,233]],
  ["LIGHT link   #8A6D00 on #FBF6E9", [138,109,0],  [251,246,233]],
  ["LIGHT accentText #7A5E00 on #FBF6E9", [122,94,0], [251,246,233]],
  ["LIGHT accentText #7A5E00 on #FFFEFA", [122,94,0], [255,254,250]],
  ["LIGHT accent #C9A227 on #FBF6E9 (fills only)", [201,162,39], [251,246,233]],
  ["DARK  text   #F5EAD0 on #141210", [245,234,208],[20,18,16]],
  ["DARK  muted  #A89868 on #141210", [168,152,104],[20,18,16]],
  ["DARK  link   #FFD968 on #141210", [255,217,104],[20,18,16]],
  ["DARK  accent #E8B923 on #141210", [232,185,35], [20,18,16]],
  ["DARK  accent #E8B923 on #0E0D0B", [232,185,35], [14,13,11]],
];
for (const [label, a, b] of pairs) {
  const r = ratio(a, b);
  const verdict = r >= 7 ? "AAA" : r >= 4.5 ? "AA" : r >= 3 ? "AA-large only" : "FAIL";
  console.log(label.padEnd(36), r.toFixed(2).padStart(6), verdict);
}
'
if command -v node >/dev/null 2>&1; then node -e "$JS"
elif command -v bun >/dev/null 2>&1; then bun -e "$JS"
elif [[ -n "${FREEBUFF_BUN:-}" ]]; then "$FREEBUFF_BUN" -e "$JS"
else echo "no node/bun/deno found" >&2; exit 1
fi
