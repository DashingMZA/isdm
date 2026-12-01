# Installer signing — what is needed, what it costs, what is already wired

> **Status: unsigned everywhere.** Windows shows "Unknown publisher"; the macOS
> DMG is ad-hoc signed (first launch needs right-click → Open); Linux packages
> are plain files. Everything below is **already coded** in
> `.github/workflows/release.yml` and `source/packaging/build-bundle.ps1` and
> switches on by itself when the secrets exist. The only missing pieces are the
> accounts and secrets, which only the maintainer can create.

Checked 2026-12-01 against Apple's notarization docs and Microsoft's
code-signing options page.

## 1. macOS: Developer ID + notarization

### What it costs and who can create it

- Apple Developer Program, **$99/year**.
- The **Account Holder** role is required to create Developer ID certificates
  (an Admin with the "cloud-managed Developer ID" role can too). Up to 5
  Developer ID Application certificates.

### What Apple's notary service demands

Every one of these, or the submission is rejected with a specific log message:

- every executable signed, with a valid signature;
- signed with a **Developer ID Application** certificate (not Mac Distribution,
  not ad-hoc, not development);
- **hardened runtime** on (`codesign --options runtime`);
- a **secure timestamp** (`--timestamp`);
- **no** `com.apple.security.get-task-allow` entitlement set true;
- linked against the macOS 10.9 SDK or later;
- entitlements as well-formed ASCII XML plist.

### Submit the DMG, not the .app

`notarytool` accepts UDIF disk images, signed flat packages and ZIP archives —
**not** a bare `.app`. Gatekeeper checks the ticket stapled to the container the
user opens, and a DMG's ticket covers the app inside it. So:

1. sign the `.app` (done in `build-bundle.sh` when `ISDM_MAC_SIGN_IDENTITY` is set);
2. create the DMG;
3. **sign the DMG itself** with Developer ID + timestamp (a DMG is a container,
   and `spctl --type open` assesses it);
4. `notarytool submit … --wait`;
5. `stapler staple` + `stapler validate` the **DMG**;
6. `spctl --assess --type open` must report `source=Notarized Developer ID`.

Steps 3–6 are the `Notarize and staple` job step; it only runs when the
certificate step reported `configured=true`.

### Credentials: API key (recommended for CI) or app-specific password

CI runners are throwaway, so pass an App Store Connect **API key** rather than
storing a keychain profile:

```bash
xcrun notarytool submit app.dmg \
  --key AuthKey.p8 --key-id "$AC_API_KEY_ID" --issuer "$AC_API_ISSUER_ID" --wait
```

Create it in App Store Connect → Users and Access → Integrations → App Store
Connect API → **Team Keys** (role: Developer). Download the `.p8` **once** —
Apple never shows it again.

| Secret | What |
|---|---|
| `MAC_CERT_P12` | base64 of the Developer ID Application `.p12` (cert + private key) |
| `MAC_CERT_PASSWORD` | password of that `.p12` |
| `AC_API_KEY_ID` | the key's ID (e.g. `2X9R4HXF34`) |
| `AC_API_ISSUER_ID` | the team's issuer UUID |
| `AC_API_KEY_P8` | the full text of `AuthKey_<id>.p8` |

Optional, faster if the identity is already in a keychain: `MAC_SIGN_IDENTITY`
(name) instead of the two `MAC_CERT_*` values — not wired, since CI has no
keychain.

### Exporting the .p12 on a Mac

```bash
# Keychain Access -> My Certificates -> "Developer ID Application: …" -> Export as .p12
base64 -i developerID.p12 | pbcopy    # paste into the MAC_CERT_P12 secret
```

## 2. Windows: Azure Artifact Signing (formerly Trusted Signing) or SignPath

### Azure Artifact Signing — recommended

- **$9.99/month** Basic (5,000 signatures; $0.005 each after), $99.99 Premium
  (100,000). Prices did not change with the January 2026 rename.
- Requires a **paid** Azure subscription: free/trial/sponsored subscriptions are
  rejected when creating the account or certificate profile.
- **Eligibility is the catch:**
  - Organizations: US, Canada, EU, UK.
  - **Individuals: US and Canada only.**
  - Three-year identity validation is part of enrollment.
- Never issues EV certificates; reputation with SmartScreen builds over time, so
  early downloads may still warn.
- Works with **SignTool** and a first-party GitHub Action, and signs MSI/EXE.

### SignPath Foundation — free for open source

- Free HSM-backed certificate for OSS projects; you don't need personal
  identification, SignPath verifies the binary came from your repository and
  vouches for it with their name.
- Conditions: no malware, an OSI-approved licence **without commercial
  dual-licensing**, no proprietary components (system libraries are allowed),
  actively maintained. ISDM is GPL-3.0-or-later, so it qualifies on licence —
  but the bundled third-party binaries (yt-dlp, deno, the torrent library) must
  be reviewed against the "no proprietary code" clause before applying.
- Slower (manual approval per release) but free, and it signs every file in the
  package, not just the MSI.

### What is wired now

`source/packaging/build-bundle.ps1` signs the MSI **and the launcher** with
SignTool when these environment variables are set — after the BrowseDlg edit,
which must stay before any signing:

| Variable | What |
|---|---|
| `ISDM_SIGN_PFX` | path to a `.pfx` (cert + key) — simplest, works offline |
| `ISDM_SIGN_PFX_PASSWORD` | its password |
| `ISDM_SIGN_TIMESTAMP` | RFC 3161 URL, default `http://timestamp.digicert.com` |

For Azure Artifact Signing the pfx is not used: `.github/workflows/release.yml`
has a `windows-msi` job (manual dispatch only) that builds the MSI on
`windows-latest` and signs it with the official action, using
`AZURE_TENANT_ID`, `AZURE_CLIENT_ID`, `AZURE_CLIENT_SECRET`,
`SIGNING_ENDPOINT`, `SIGNING_ACCOUNT`, `SIGNING_PROFILE`.

> Order matters: the MSI's BrowseDlg row is deleted on the finished database, so
> signing always comes **last** (`PACKAGING.md` §5.10, §9). The `.pfx` route
> enforces that by signing at the very end of the MSI block.

## 3. Linux (optional, low priority)

GPG-sign the `.deb`/`.rpm`, publish the public key, and document the
`apt-key`/`rpm --import` step. `dpkg`/`rpm` users who install by double-click
will not notice the difference; this is for distro packagers and for the
`SHA256SUMS.txt` story, which already covers tamper detection.

## 4. Order of work (each step is one secret set, no code)

1. **macOS** — highest user-visible win: removes the Gatekeeper dialog. Add the
   five Apple secrets, run `workflow_dispatch` on `release.yml`, check the log for
   `source=Notarized Developer ID`, then download the DMG on a Mac and open it.
2. **Windows** — pick Artifact Signing (if you are in the US/Canada as an
   individual, or in the EU/UK/US/CA as an org) or apply to SignPath Foundation
   (free, needs the third-party binary review). Add the secrets, build the MSI
   with the env vars above, verify with
   `signtool verify /pa /v isdm-9.1.0-x64.msi`.
3. **Linux** — only if a distro asks.
4. Cut the next tag and record the result in `guide/app-build.md`.

## 5. What still needs a human

- Apple Developer Program enrollment and the certificate export.
- Azure subscription upgrade to pay-as-you-go (if using Artifact Signing), the
  identity validation, and the certificate profile.
- SignPath Foundation application (if going the free route).
- The first real signed build, verified on a clean machine of each OS — a
  signature that verifies on the build machine can still be wrong for users.
