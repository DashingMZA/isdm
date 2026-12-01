# Changelog

All notable changes to ISDM (Internet Supreme Download Manager by Don PELY).
Releases live at <https://github.com/yourbossdonpely/isdm/releases>.

## [Unreleased]

- Engine version 9.1.0 (`app-version.json`).
- Full troubleshooting guides for all 12 download errors, linked from the
  app's "How to fix this" button (`docs/help/errors/`).
- Smoother progress display for downloads with unknown total size
  (indeterminate bar/ring, no stuck percentage).
- README and build guide refreshed for v0.4.0.

## [v0.4.0-isdm] - 2026-11-30 — Insights and in-app updates

Added:

- Download Insights dashboard: lifetime totals, live speed, 14-day bars,
  category donut, biggest files.
- In-app updates: new releases download inside the app, verify against
  SHA256SUMS, then restart to install — no GitHub trip needed.
- Modern folder picker in the Windows installer destination step.
- Bigger Windows icons that fill their canvas like other apps.
- Both browser extension builds (`isdm-chrome.zip`, `isdm-firefox.zip`)
  ship on the release; one-click install from Settings → Browsers.

Fixed:

- Dead extension links and the broken sidebar support link.
- Installers now carry the full license text.

Branding:

- App display name is now "Internet Supreme Download Manager by Don PELY".

## [v0.3.0-isdm] - 2026-11-29 — System Monitor preview

Added:

- System Monitor: processes, memory, and performance pages, each with
  its own accent colors (menu).
- Gold primary buttons, gold progress bars everywhere, themed dialog
  titles.
- CI attaches the macOS DMG to releases automatically.

Fixed:

- Flaky-test race in crash-safe storage reads.

## [v0.2.0-isdm] - 2026-11-29 — Full installer set

Added:

- macOS (Apple Silicon) DMG, built by a new CI job on a Mac runner:
  ad-hoc signed, `isdm-app://` + `magnet:` schemes and `.torrent`
  files registered, trimmed runtime.
- Linux x86_64 packages: `.deb`, `.rpm`, Arch, `.tar.gz`, `.flatpak`.
- Gold icon everywhere, including the DMG and the Windows `.ico`.

Fixed:

- Speed limiter now holds the requested KB/s on multi-segment downloads
  instead of running up to 2x faster.
- Full suite green on Windows for the first time: 1,326 tests,
  0 failures.

## [v0.1.0-isdm] - 2026-11-28 — Gold rebrand preview

Added:

- Champagne Gold (light) and Black Gold (dark) themes; gold selection
  cards, category-hue file tiles, recolored toolbar.
- Gold bands on the main window, download/progress/complete dialogs,
  and notifications; new gold app icon set.
- First System Monitor (processes, memory, performance pages in menu).
- Desktop focus: Windows, macOS, Linux (mobile removed).
- Windows `.exe` + `.msi`, Linux `.deb`, portable jar.

License: GPL-3.0-or-later (see `LICENSE` and `ATTRIBUTION.md`).

## Known issues

- Installers are **unsigned**: Windows shows "Unknown publisher", and
  the macOS DMG is ad-hoc signed only (first launch needs right-click
  → Open). Proper signing needs paid certificates (see
  `docs/V1-RELEASE-PLAN.md`).
- No Intel Mac DMG yet — Apple Silicon only.
- Browser extensions are not in the Chrome/Firefox stores yet: install
  from Settings → Browsers, or load the release zips by hand (Firefox
  needs Developer Edition or Nightly until the store listing ships).
- Linux packages are unsigned.
