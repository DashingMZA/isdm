# ISDM v1.0.0 — first stable gold release

Goal (from README): first STABLE gold release with **signed installers** for
Windows, macOS and Linux. This file tracks the work; check items off as they land.

## Where v0.1.0 left us

- Tag `v0.1.0-isdm` published with: gold-preview.png, isdm-app.jar + sha256,
  ISDM-9.0.12.exe / .msi / .deb (built on local machines).
- The macOS DMG exists only as a CI artifact (14-day retention) — it was never
  attached to the release. Rebuild or re-attach for v1.0.0.
- Full suite green except 1 known flaky torrent-timing test
  (`DownloadManagerTorrentTest` line 206; passes 22/22 in isolation).
- No CHANGELOG; no PACKAGING.md (referenced by dozens of code comments but absent).

## Version story

Single source of truth: `currentVersion` in
`source/isdm-app/src/main/resources/app-version.json` (now `9.0.12`). It feeds
the DMG name, deb/rpm/Arch versions, the Windows kit and the MSI `Version`.
Maven poms say `0.0.1-SNAPSHOT` (jar file names only).

At release time: set `currentVersion` to `1.0.0`, tag `v1.0.0`.
(Optional: align pom versions to `1.0.0` too.)

## Workstreams

### 1. Stabilize (agent + user)

- [ ] Fix or quarantine the flaky `DownloadManagerTorrentTest` timing test.
- [ ] Full suite green on a clean checkout (all 4 modules).
- [ ] Manual GUI smoke pass (user, ~15 min): launch, new HTTP download,
      video dialog, torrent window + tabs, stream dialog tabs, settings tabs,
      System Monitor 3 tabs, light + dark theme, restart (config persists).
- [ ] `CHANGELOG.md`: write 1.0.0 entry (gold UI, System Monitor, installer
      matrix, known issues).
- [ ] Decide: recover or rewrite the missing PACKAGING.md (or drop the references).

### 2. Sign installers (needs user accounts + secrets — agent cannot do this part)

- [ ] macOS: Apple Developer ID Application certificate + notarytool profile as
      GitHub secrets; extend `release.yml` to codesign (not ad-hoc) + notarize
      + staple, then attach the DMG to the release (needs `contents: write`).
- [ ] Windows: pick a signing story (SignPath, Azure Trusted Signing, or a
      purchased cert) and wire it into the MSI/exe build.
- [ ] Linux (optional): GPG-sign debs/rpms, publish the public key.

### 3. Release mechanics

- [x] `release.yml`: attach the DMG to the GitHub release instead of (or besides)
      expiring artifacts; add Windows/Linux jobs or document the manual builds.
- [ ] Intel Mac DMG (`macos-15-intel` job) or explicitly Apple-Silicon-only.
- [ ] Keep `app-version.json` `updateCheckUrl` pointing at this repo's releases.

## Checklist (release day, in order)

1. [ ] `currentVersion` → `1.0.0`, commit, tag `v1.0.0`, push tag.
2. [ ] CI macOS DMG green; Windows MSI/exe + Linux packages built.
3. [ ] All three installers signed (macOS notarized + stapled).
4. [ ] Smoke-install each package on its OS; verify version + update check.
5. [ ] Attach all assets + checksums to the GitHub release; publish.
6. [ ] Announce (README/SUPPORT channels).
