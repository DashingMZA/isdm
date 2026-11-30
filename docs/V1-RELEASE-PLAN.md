# ISDM v1.0.0 — first stable gold release

Goal (from README): first STABLE gold release with **signed installers** for
Windows, macOS and Linux. This file tracks the work; check items off as they land.

## Where v0.3.0 left us

- Tag `v0.3.0-isdm` published with: isdm-app.jar + sha256, macOS DMG
  (built + auto-attached by CI), all 5 Linux packages, Windows MSI.
  (v0.1.0 and v0.2.0 stay as history.)
- Full suite green: 1,330 tests, 0 failures (core 786, capture 75,
  manager 44, app 425). The torrent-timing flake was root-caused
  (AtomicIO read/write race) and fixed.
- Shipped since v0.2.0: System Monitor (processes/memory/performance),
  per-page accents, gold primary buttons/bars/titles, CI release attach.
- Still missing: CHANGELOG; PACKAGING.md (referenced by dozens of code
  comments but absent); no installer signing anywhere (see below).

## Version story

Single source of truth: `currentVersion` in
`source/isdm-app/src/main/resources/app-version.json` (now `9.0.12`). It feeds
the DMG name, deb/rpm/Arch versions, the Windows kit and the MSI `Version`.
Maven poms say `0.0.1-SNAPSHOT` (jar file names only).

At release time: set `currentVersion` to `1.0.0`, tag `v1.0.0`.
(Optional: align pom versions to `1.0.0` too.)

## Workstreams

### 1. Stabilize (agent + user)

- [x] Fix or quarantine the flaky `DownloadManagerTorrentTest` timing test.
- [x] Full suite green on a clean checkout (all 4 modules).
- [ ] Manual GUI smoke pass (user, ~15 min): launch, new HTTP download,
      video dialog, torrent window + tabs, stream dialog tabs, settings tabs,
      System Monitor 3 tabs, light + dark theme, restart (config persists).
- [ ] `CHANGELOG.md`: write 1.0.0 entry (gold UI, System Monitor, installer
      matrix, known issues).
- [ ] Decide: recover or rewrite the missing PACKAGING.md (or drop the references).

### 2. Sign installers (needs user accounts + secrets — agent cannot do this part)

- [ ] macOS: Apple Developer ID Application certificate + notarytool profile as
      GitHub secrets; extend `release.yml` to codesign (not ad-hoc) + notarize
      + staple. (DMG attach already done.)
- [ ] Windows: pick a signing story (SignPath, Azure Trusted Signing, or a
      purchased cert) and wire it into the MSI build. (Local MSI build proven.)
- [ ] Linux (optional): GPG-sign debs/rpms, publish the public key.
      (Local Docker build proven.)

### 3. Release mechanics

- [x] `release.yml` attaches the DMG to the tag's release (proven on v0.3.0).
- [ ] Windows/Linux CI jobs, or keep the proven manual builds (document which).
- [ ] Intel Mac DMG (`macos-15-intel` job) or explicitly Apple-Silicon-only.
- [ ] Keep `app-version.json` `updateCheckUrl` pointing at this repo's releases.

## Checklist (release day, in order)

1. [ ] `currentVersion` → `1.0.0`, commit, tag `v1.0.0`, push tag.
2. [ ] CI macOS DMG green; Windows MSI + Linux packages built.
3. [ ] All three installers signed (macOS notarized + stapled).
4. [ ] Smoke-install each package on its OS; verify version + update check.
5. [ ] Attach all assets + SHA256SUMS.txt (hash the exact release bytes, like v0.3.0); publish.
6. [ ] Announce (README/SUPPORT channels).
