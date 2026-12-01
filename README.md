<p align="center">
  <img src="branding/isdm-gold-icon.jpg" height="120" alt="ISDM gold download icon"/>
</p>

<h1 align="center">Internet Supreme Download Manager by Don PELY (ISDM)</h1>

<p align="center">
  <b>Fast, resumable downloads with a premium gold + black UI — free and open-source forever.</b>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/platform-Windows%20%7C%20macOS%20%7C%20Linux-gold?style=flat-square" alt="Platforms"/>
  <img src="https://img.shields.io/badge/license-GPL--3.0-blue?style=flat-square" alt="GPL-3.0"/>
  <img src="https://img.shields.io/badge/UI-gold%20%2B%20black-black?style=flat-square" alt="Gold UI"/>
</p>

> **Status:** v0.4.0 published — gold UI shipped in Windows, macOS, and Linux installers.
> Desktop only (Windows / macOS / Linux); mobile was removed from scope.

## What is ISDM?

ISDM is a desktop download manager for **Windows, macOS, and Linux**:

- Multi-connection segmented downloads, resume, refresh expired links
- Video grabber: HLS / DASH to MP4, torrents / magnet links, batch + bulk social downloads
- Browser integration (Chrome / Firefox / Edge / Brave) over local-only `127.0.0.1`
- Scheduler, queues, categories, checksum verify, antivirus hook, proxy + auth
- **New premium UI:** gold-shine light theme + black-gold dark theme, multicolor category/file-type icons, gold selection highlight, gold download popups
- System Monitor: processes, memory, and performance pages, each with its own accent colors
- Insights dashboard: lifetime totals, speed charts, biggest files, category breakdowns
- In-app updates: new releases download and install inside the app, no GitHub trip needed

GPL does not mean "no one can sell it" — it means anyone who distributes it must also share source under the same license. That keeps ISDM free and open forever.

## Icon

Gold rounded-square, black interior, gold down-arrow with sparkles. Used for app, installers, and README.

- `branding/isdm-gold-icon.png` — canonical (JPG alongside for README/docs)
- `assets/icons/isdm-gold-icon.jpg` — app copy
- `isdm-icon.jpg` — original upload, kept for history

## Layout

```
isdm/
  source/          # upstream code we are rebranding (isdm-app, isdm-core, browser-extension, packaging)
  branding/        # gold icon + theme specs
  docs/GOLD-UI-PLAN.md
  assets/icons/
  README.md LICENSE ATTRIBUTION.md
```

## Gold UI plan

Full spec: [`docs/GOLD-UI-PLAN.md`](docs/GOLD-UI-PLAN.md)

- Light: warm champagne gold surfaces, black text, gold selection `#D4A017` glow
- Dark: rich black `#0E0D0B`, gold accents, shining gradient headers
- Multicolor file-type tiles: zip, video, audio, docs, programs each get own color on gold base
- Download dialog + progress + complete windows all gold/black, no dull grays

Theme data lives in FlatLaf properties — see `branding/isdm-gold-light.properties` and `branding/isdm-gold-dark.properties` (drop-in for `source/isdm-app/src/main/resources/isdm/app/themes/`).

## Build from source

Requirements: JDK 25 (Maven toolchain) + Maven. Same as upstream.

```bash
# 1. Point Maven at JDK 25
cp source/packaging/toolchains.sample.xml ~/.m2/toolchains.xml   # then edit jdkHome

# 2. Build (fat jar)
mvn -q -pl source/isdm-app -am package -f source/pom.xml

# 3. Run
java -jar source/isdm-app/target/isdm-app.jar
```

Packaging scripts (Windows / Linux / Flatpak / macOS) live in `source/packaging/`.

## Build log (for humans + AI)

Every build, icon swap, packaging command, tag, and release is logged in [`guide/app-build.md`](guide/app-build.md).
Read that file first before touching any build/packaging work, and append to it every time you build.

## Releases

Latest `v0.4.0-isdm`: https://github.com/yourbossdonpely/isdm/releases/tag/v0.4.0-isdm
(Full set: Windows `.msi`, macOS `.dmg` built by CI, Linux `.deb` / `.rpm` / Arch / `.tar.gz` / `.flatpak`, portable `.jar`, `SHA256SUMS.txt`, Chrome + Firefox extension zips.)

Earlier milestones: `v0.1.0-isdm` (rebrand + gold preview), `v0.2.0-isdm` (first full installer set), `v0.3.0-isdm` (System Monitor preview).

Release plan:

- `v10.0.0` — first stable gold release with signed installers (spec: [`docs/V1-RELEASE-PLAN.md`](docs/V1-RELEASE-PLAN.md))
- Tags + GitHub Releases with notes, images, checksums

## Contributing + lawful use

- Use ISDM only for content you own or are authorized to download. No DRM circumvention.
- No analytics, no accounts. Data stays on your machine.
- Issues / ideas welcome. Code PRs: keep the gold theme keys (`ISDM.*`) and run existing tests.

## License

GPL-3.0-or-later. See `LICENSE`. Original MIT notice preserved in `ATTRIBUTION.md`.

<p align="center">Made for downloaders who like gold.</p>
