# ISDM Gold UI Plan — premium gold + black, multicolor icons

Goal: same proven layout as upstream, completely unique gold look. No pixel-copy of old gray UI.

## 1. Palette

Light "Champagne Gold":
- bg: #FBF6E9, list bg: #FFFEFA, sidebar bg: #F5EAD0
- accent / selection: #C9A227, selection card: #F3D97B
- text: #1A1508, muted: #7A6A3A
- border: #E3D3A3, link: #8A6D00

Dark "Black Gold":
- window: #141210, list: #0E0D0B, component: #1C1915
- accent: #E8B923, selection: #3A2E0A, hover: #241E10
- text: #F5EAD0, muted: #A89868
- border: #000000, link: #FFD968

Gold shine: header gradients #FFD968 -> #C9A227, 1px top highlight, subtle glow on active download bar.

## 2. Selection + popups

- Selected row: gold card (#F3D97B light / #3A2E0A dark) + gold left edge 3px
- Download dialog, progress, complete: gold header band, black title text (light) / gold title (dark), gold primary button
- Progress bar: gold fill #E8B923 on dark track, black fill on light track

## 3. Multicolor file tiles (on gold base)

- ZIP/compressed: #7B5BD6 violet
- Video: #E5484D red
- Audio/music: #0EA5E9 sky
- Docs: #2E9E62 emerald
- Programs: #F59E0B amber
- Other: gold #C9A227
Glyph = color moved 15% to black (light) / pure (dark), fill = 19-22% tint over list bg.

## 4. Implementation (FlatLaf)

Drop-in files in `branding/` mirror `source/isdm-app/src/main/resources/isdm/app/themes/`:
- `isdm-gold-light.properties` -> FlatMacLightLaf override, keys `ISDM.*`
- `isdm-gold-dark.properties` -> FlatMacDarkLaf override

Next code steps:
1. Copy branding props into `source/isdm-app/src/main/resources/isdm/app/themes/` for preview
2. Extend `AppTheme.kt` with `goldGlow`, `selectionEdge` helpers (no behavior change)
3. Recolor `CategoryStyle.kt` + toolbar icons from `Color.gray` to category hues
4. Replace window/dialog headers + download popup with gold band
5. Export PNG icons per type + installer icons (Windows .ico, macOS .icns, Linux .png)

## 5. Non-goals (v0.1)

No layout moves, no new screens, no Android/iOS. Desktop Windows/macOS/Linux only.
