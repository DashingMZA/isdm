# Accessibility (audit + current state)

Scope: the gold themes, keyboard reach, and what screen readers get. Measured
2026-12-01 with `bash scripts/contrast.sh` (WCAG 2.1 relative luminance).

## Contrast, before → after

| Pair | Ratio | Result |
|---|---|---|
| Light text `#1A1508` on `#FBF6E9` | 16.85 | AAA |
| Light muted `#7A6A3A` on `#FBF6E9` | 4.93 | AA |
| Light link `#8A6D00` on `#FBF6E9` | 4.56 | AA |
| **Light gold text** `#C9A227` on `#FBF6E9` | **2.24** | **FAIL** |
| Light gold text (new) `#7A5E00` on `#FBF6E9` | 5.68 | AA |
| Light gold text (new) `#7A5E00` on `#FFFEFA` | 6.07 | AA |
| Dark text `#F5EAD0` on `#141210` | 15.63 | AAA |
| Dark muted `#A89868` on `#141210` | 6.55 | AA |
| Dark link `#FFD968` on `#141210` | 13.68 | AAA |
| Dark gold text `#E8B923` on `#141210` | 10.14 | AAA |

**Fixed:** the bright gold (`#C9A227`) is a *surface* colour, not a text colour.
A new `ISDM.accentText` (`#7A5E00` light, `#E8B923` dark) now backs every place
gold was used for words — Insights stat values and live speed, the sidebar's
support link hover, the About dialog's repo link. Fills, 3px window bands,
borders and icons keep the bright gold, so the look is unchanged.

## Keyboard

- All dialogs keep a default button (`rootPane.defaultButton`) so Enter works.
- The download row's glyph buttons are deliberately not in the tab order
  (`isFocusable = false`); their actions are reachable from the row's ⋯ menu,
  which is. That keeps Tab moving between rows, not into four buttons per row.
- The list itself is a JList/JTable, so arrow keys and type-ahead work as in
  any Swing list.

## Screen readers

- Icon-only row buttons now carry an `accessibleName` **and** a tooltip from
  the same i18n key (`MENU_PAUSE`, `MENU_RESUME`, `TOOL_DELETE`, `TW_MORE`,
  `CTX_OPEN_FOLDER`), so hover text and assistive tech agree.
- `ChecksumPanel`'s hex input already sets an accessible name.
- Java Access Bridge on Windows ships (`jdk.accessibility` is linked there —
  `PACKAGING.md` §3.3).

## Known gaps (not fixed here)

- No high-contrast (20:1) theme; the two gold themes are AA and that is the
  documented bar. Windows High Contrast mode is not wired to a theme yet.
- Progress bars announce percentage only where the component exposes a value;
  the row's text status line carries the same information.
- Focus rings follow FlatLaf's defaults; they are visible on the gold surfaces
  but have not been verified on every dialog at every scale factor.
- No automated a11y test; this file plus `scripts/contrast.sh` is the check.

Changing either theme's palette means re-running `bash scripts/contrast.sh` and
updating this table.
