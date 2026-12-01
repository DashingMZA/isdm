# ISDM packaging (PACKAGING.md)

How the ISDM bundles are built: one app jar, a trimmed runtime per
platform, and installers for Windows, macOS and Linux. Code and scripts
cite this file by section (for example "§5.8" or "7.2").

> Provenance: no PACKAGING.md was ever committed (nothing in git
> history), so this file was reconstructed in December 2026 from the
> build scripts and the comments that cite it. Every cited section
> below exists; where a citation turned out stale, the section says so.

Script map:

| Script | Builds |
|---|---|
| `source/packaging/build-bundle.sh` | macOS app image / dmg / pkg, Linux app image |
| `source/packaging/build-bundle.ps1` | Windows app image / MSI (x64, arm64) |
| `source/packaging/build-linux.sh` + `linux/package.sh` | deb, rpm, Arch, tar.gz, flatpak (in Docker) |
| `source/packaging/make-windows-kit.sh` | Kit so a Windows machine builds the MSI with no Maven/repo |
| `source/packaging/setup-windows.ps1` | One-time tool check/install on a Windows build machine |
| `source/packaging/fetch-jdk.sh` | Pinned JDK download for macOS builds and CI |

## 0. Build machines and the Windows kit

- **Windows** (`setup-windows.ps1`, run once per machine): checks for the
  pinned Liberica JDK 25 per target architecture and the WiX 7 CLI.
  `-InstallJdk` unpacks Liberica zips to `%USERPROFILE%\jdks` (zips,
  not MSIs: on Windows 11 ARM both arch MSIs install to the same
  folder). `-InstallWix` installs the .NET SDK + WiX CLI and can accept
  the WiX EULA for unattended builds. Without switches it only reports.
- **Windows kit** (`make-windows-kit.sh`, run on macOS/Linux): packs the
  app jar, both scripts, `jdk.properties`, `jit-directives.json`, the
  module sources, icons, `isdm.wxs`, the license RTF, the Mac-recorded
  `liberica.classlist`, and both architectures' torrent DLLs into
  `build/windows-kit/isdm-windows-kit-<ver>.zip` with a `README.txt`.
  The kit has no `pom.xml`, so `build-bundle.ps1` skips Maven and uses
  the kit jar. Nothing is recorded on Windows; both architectures dump
  their archives from the Mac's list.
- **macOS** (`fetch-jdk.sh`): downloads the pinned Liberica (or, for
  `jbr-mac-*`, the pinned JBR, which records `jbr.classlist` and builds
  nothing) into `build/jdks/`, checking BellSoft's SHA-1 / JetBrains'
  SHA-512. Prints the JDK home to use as `JAVA_HOME`. CI uses this too.
- **Linux**: everything Linux-specific runs in Docker
  (`packaging/linux/Dockerfile`); see §7.1.

## 1. Overview: one jar, five bundles

```
mvn package  →  fat jar  →  app module (isdm.app)  →  jlink runtime
     →  AppCDS archive  →  jpackage app image  →  platform packages
```

The fat jar is platform-independent; everything architecture-specific
(the jlink runtime, the launcher, FlatLaf's native, the AppCDS archive)
comes from the build JDK, so **the target architecture is the JDK's,
not the machine's**. One macOS/Windows JDK pair (Liberica) and one
Linux JDK (JBR) cover all outputs:

| Bundle | Built by | Built on |
|---|---|---|
| Windows MSI (x64, arm64) | `build-bundle.ps1 -Type msi` | Windows (or the kit) |
| macOS app / dmg | `build-bundle.sh -t dmg` | Mac (or CI's macOS runner) |
| Linux deb / rpm / Arch / tar.gz / flatpak | `build-linux.sh` | Any Docker host |

## 2. The app jar

- `mvn -q -pl isdm-app -am package -DskipTests` (from `source/`;
  `-s` / `-SkipBuild` reuses `isdm-app/target/isdm-app.jar`).
- The release version is read from **the jar's own**
  `app-version.json` (`currentVersion`), so a jar built elsewhere can
  never be packaged under the checkout's version. See §10.
- The fat jar keeps every platform's natives and the recording session
  (`isdm/app/recording/`), so it stays runnable anywhere with
  `java -jar` and usable for recording; each bundle trims its own copy
  (§4.2, §12).

## 3. The runtime

### 3.1 Pinned JDKs

`packaging/jdk.properties` pins the exact builds; both build scripts
refuse any other JDK (unless `--any-jdk` / `-AnyJdk`, local experiments
only) and refuse a class list stamped with another build:

- **BellSoft Liberica Standard 25.0.5.1+5**: macOS (arm64, x64) and
  Windows (x64, arm64), with URLs + BellSoft SHA-1s. macOS and Windows
  bundles link from it.
- **JetBrains Runtime jbrsdk 25.0.4.1-b635.70**: Linux bundles link
  from it, because its `java.desktop` carries the native Wayland
  toolkit (§7.6). Its macOS build exists only to record
  `jbr.classlist` on the Mac; it builds no macOS bundle.

Change a pin only together with re-recording that vendor's class list
(§12): the list's `@cp` and lambda lines hold only for the JDK build
they were recorded on.

### 3.2 JIT: C1 everywhere, C2 for crypto where needed

Every target that ships Conscrypt's native library (macOS, Linux,
Windows x64) runs TLS and digests in BoringSSL, so the JVM runs
**C1 only** (`-XX:TieredStopAtLevel=1`, one compiler thread).

Windows arm64 has no Conscrypt build, so there C1 compiles everything
and C2 compiles only the JDK crypto methods in
`packaging/jit-directives.json` (AES/GHASH/CBC/ChaCha20/Poly1305/SHA
intrinsics plus the SHA call sites, passed via
`-XX:CompilerDirectivesFile` with the diagnostic unlock). Without C2
the JDK's TLS costs 4–10x the CPU per MB. "Full JIT" drops the
directive file (§8); re-check the method names on every JDK update.

### 3.3 One module, one launcher, server VM

- `packaging/ModularJar.java` turns the fat jar into the app module
  (`packaging/module/module-info.java`, module `isdm.app`): it drops
  libraries' own `module-info.class` files and signatures, flattens
  multi-release entries (jlink takes no versioned entries), excludes
  the recording session, and compiles in the module descriptor.
- The app ships **inside the runtime image as a module, not as a jar**:
  the JVM checks a classpath jar against the AppCDS archive by exact
  mtime, which an MSI install shifts by the build/install time-zone gap
  (cabinets store local time); image classes are checked by size only.
- jlink links `java.desktop,java.logging,jdk.crypto.ec,jdk.unsupported`
  (derived with `jdeps` plus a runtime check; `java.prefs`/`java.xml`
  come transitively; naming/management/sql/scripting/`jdk.httpserver`/
  `jdk.zipfs`/`jdk.localedata` deliberately left out — `--with-locales`
  adds the last). `jdk.accessibility` is linked on **Windows only**
  (the Java Access Bridge; a runtime without it can't start AWT once
  the bridge is named in `.accessibility.properties`).
- `--vm server`: Liberica's Windows x64 JDK also ships a client VM,
  but the class lists and archives are made on the server VM.
- One launcher, `isdm-app` (`isdm-app.exe` on Windows): the MSI's
  shortcuts carry the display name, and the login entry plus the
  `isdm-app://` handler point at this stable, space-free name.

## 4. The app image

### 4.1 Names: launcher vs display name

The image, launcher and package are `isdm-app` on every OS
(`isdm-app.app` on macOS). The name people see is set separately:

- Windows: shortcut names ("Internet Supreme Download Manager by Don
  PELY - ISDM").
- macOS: `CFBundleName` = `ISDM` (menu bar, Dock; Apple wants ≤ 15
  characters) and the localized `CFBundleDisplayName` (Finder,
  Launchpad, Spotlight); see §6.
- Linux: the `.desktop` file's `Name=`; see §7.2.

### 4.2 Natives and libraries beside the module

Each bundle keeps only its own target's natives (FlatLaf resolves by an
`<os>-<arch>` classifier in the entry name). Three libraries live as
files in `app/` instead of inside the module:

- **Conscrypt's DLL** (x64 only): found among its resources, Conscrypt
  would extract it to `%TEMP%` on every start; with none there it calls
  `System.loadLibrary`, which finds it via
  `-Djava.library.path=$APPDIR` set on the launcher.
- **FlatLaf's DLL**: otherwise copied to `%TEMP%\flatlaf.temp` on every
  start — the kind of thing antivirus flags. Loaded by full path via
  `-Dflatlaf.nativeLibraryPath=$APPDIR`; the module keeps a fallback
  copy.
- **The torrent library** (`-Disdm.torrent.library`): the release
  pinned in `packaging/torrent/binaries.lock`, hash-checked, never
  built here (static CRT: no Visual C++ runtime to ship).
  `--no-torrent` leaves it out and torrents aren't offered.

`-Disdm.app.dir=$APPDIR` tells the app its own dir (there is no jar
path once the app is a module).

### 4.3 JVM flags baked into the launcher

G1, sized down hard and returning memory quickly (region size,
single GC threads, min/max free ratios, slow growth, experimental
sizing knobs), `-Xms6m` so the archive's ~3.4 MB of pre-built heap
objects fit the initial heap, class-unloading + small metaspace bounds,
32 MB code cache, no `hsperfdata`, stdout kept clean for the headless
CLI, `--enable-native-access=isdm.app` (the dump must see the same
value or lose the archived module graph), and compact object headers.
No `-Xmx`: max heap stays the JVM default so the app can never hit an
artificial OOM. The scripts carry the full flag lists with the
measurements behind them.

### 4.4 AppCDS archives

`app/isdm.jsa`, dumped from the checked-in class list (§12) with
`ArchiveRelocationMode=0` so its pages stay shared. Before shipping,
each archive is verified the way the launcher will run it: `lib/modules`
mtime moved (as an install would), start with `-Xshare:on`, and the
full module graph must be present. Windows dumps a second,
metadata-only archive for ZGC (`isdm-zgc.jsa`; JDK 25 can't archive
heap objects under ZGC). With no class list, the bundle ships without
an archive.

## 5. Windows MSI

`packaging/windows/isdm.wxs`, built by `build-bundle.ps1 -Type msi`
from the app image with the WiX 7 CLI (`wix build`, Util + UI +
Firewall extensions) and the GPL RTF as the license page. x64 and
arm64 are separate MSIs with the same UpgradeCode, so either upgrades
the other. The MSI version must be numeric `a.b.c`.

### 5.1 Identity and upgrades

- ISDM's own UpgradeCode (`F5419F27-…`), so the MSI upgrades ISDM
  installs and never touches other products.
- `MajorUpgrade Schedule="afterInstallInitialize"`: the old version is
  removed first, inside the install's transaction (a failed install
  rolls back to it), then the new files go in. Needed since 9.0.9:
  `app\isdm-app.cfg` comes from one of two components (G1 or ZGC,
  §5.8), and removing after the new files would delete it whenever the
  new component isn't the one the old version installed.
- `AllowSameVersionUpgrades`: every build gets a new ProductCode, so a
  rebuilt MSI of the same version replaces the old one instead of
  installing beside it. Running the very same MSI again still opens
  Repair/Remove.

### 5.2 Scope and folders

- `Scope="perMachineOrUser"` (WiX 7+): per-user installs redirect to
  `%LOCALAPPDATA%\Programs\ISDM`. Needs Windows 10+ (the launch
  condition lets 8.1 through on paper because msiexec reports 8.1's
  version on 10, but JDK 25 needs 10).
- Start Menu + Desktop shortcuts and an Uninstall shortcut
  (`msiexec /x [ProductCode]`); an `HKCU/HKLM\Software\ISDM Installed`
  marker doubles as the §5.5 scope check. A 9.0.1-named shortcut left
  behind by an earlier upgrade is removed on install.

### 5.3 Ending running ISDM first

Files can't be replaced while ISDM holds them, and a quiet install
would otherwise reboot by itself:

1. An immediate `taskkill /f /im isdm-app.exe` before InstallValidate
   ends the installing user's ISDM (before the files-in-use check).
2. WiX's CloseApplication (+TerminateProcess) ends other users' ISDMs.
3. A 5 s `waitfor.exe` pause follows when ISDM was running: killing
   releases `isdm-app.exe` only after ~80 ms.
4. The Restart Manager stays on: the legacy check matches files by
   name, so every app using the System32 CRT DLLs showed up as holding
   the runtime's copies.

### 5.4 Login entry and URL scheme

- **Start on login** is an HKCU `...\Run` value (`ISDM`,
  `"[INSTALLFOLDER]isdm-app.exe" --minimized`) — HKCU in both scopes,
  since an HKLM value can't be switched off per user without
  elevation. The previous value is read before install (`ISDM_RUN`) so
  upgrades keep the user's choice; the app itself never writes it at
  startup (antivirus heuristics flagged that), and its toggle plus
  Task Manager switch it through `Explorer\StartupApproved\Run`,
  which MSI never touches — so an upgrade keeps "off" off. Never
  written for LocalSystem (a SYSTEM install would plant it in a
  profile nobody logs into); those users turn it on from ISDM's
  banner, which is their explicit request to write it. Uninstall
  removes it.
- **`isdm-app://`** is registered in `HKMU\Software\Classes` (HKLM for
  per-machine, so every user gets it; HKCU for per-user). The app
  never writes or reads these keys.
- **magnet: links and .torrent files** are registered as a *choice*
  only, never the default: ISDM's own `ISDM.Magnet` / `ISDM.Torrent`
  ProgIds, listed under Capabilities + RegisteredApplications (so
  Windows offers ISDM in Default apps / Open with) and
  `OpenWithProgids`; another client's defaults stay untouched.

### 5.5 Scope conflicts and the Store predecessor

- Launch conditions block installs that would leave two ISDMs fighting
  over port 8597: no per-user install beside a per-machine one, and no
  per-machine install while the installing user has a per-user one
  (uninstalled from Settings → Apps first).
- The predecessor app from the Microsoft Store (same port 8597) is
  found by its package family folder; an extra wizard page offers to
  remove it (ticked by default, including quiet installs unless
  `REMOVESTOREISDM=0`). Removal runs deferred + impersonated just
  before InstallFinalize: it ends the old app and deletes its data
  (not imported; downloaded files stay). Failure is ignored — both
  apps then compete for the port.

### 5.6 File times and AppCDS

Cabinets store file times as local time, so installed mtimes shift by
the build/install time-zone gap. The archive survives because the app
classes live in the runtime image, which the JVM checks by size only
(§3.3, §4.4).

### 5.7 Heap file (removed)

The heap used to live in a pagefile-backed file (`-XX:AllocateHeapAt`)
to keep it out of Task Manager's private count — until JDK-8390353:
on Windows the JVM deletes the heap file while it is mapped, so
paged-out heap comes back as zeros. The flag and the MSI's heap-file
actions are gone; G1 tuned to return memory is the low-footprint
story now (§4.3). (`build-bundle.ps1` still cites this section for
keeping `java.exe`: the AppCDS dump/check steps below need it.)

### 5.8 One collector per install

ZGC needs Windows 10 1803 (build 17134)+; the JVM exits at startup on
older builds. The build number comes from the registry (msiexec's own
version properties report 8.1 on 10); `ISDMGC=G1` on the command line
forces G1. Each install gets one launcher config as `app\isdm-app.cfg`
plus its archive (`AppImageGc`, transitive so a repair after a Windows
upgrade re-picks). The two config components install the same file
name, so their GUIDs are fixed (a derived GUID would collide) and must
be kept in every version. ZGC keeps its heap in pagefile-backed shared
memory, which Task Manager's private column leaves out — about 10–15
MB lower there than G1 for the same real footprint.

### 5.9 Torrent firewall rule

The options page's checkbox (ticked by default on fresh installs)
adds an incoming rule for `isdm-app.exe`: tied to the program, not a
port (the listen port is random per install), all protocols (TCP peers,
UDP DHT/uTP), all profiles, removed on uninstall. The choice is saved
under `HKLM\Software\ISDM` so updates (quiet included) keep an
unticked box unticked; per-user installs can't elevate, so the box is
greyed out there. A block rule the user made by dismissing the prompt
earlier still wins and is left alone.

### 5.10 Installer UI

`WixUI_InstallDir` (license → folder → firewall options → ready) plus
the old-Store page when the predecessor is found (§5.5) and an
unelevated "Launch ISDM" on the last page (the target is set on Finish
from the folder the user chose, and runs as the logged-in user even
from an elevated msiexec). The Change button opens a **modern folder
picker** (`windows/IsdmBrowseFolder.cpp`); the stock 1999 tree dialog
can't be restyled or removed in WiX, so the build deletes its one
`ControlEvent` row from the finished MSI — and fails unless exactly
that row goes, so a future WiX change breaks loudly. That edit must run
before any signing step (§9).

### 5.11 Launcher details

- **One version resource**: jpackage leaves Liberica's 0409 resource
  ("Liberica Platform …") next to its own neutral one; the build
  deletes every non-neutral `RT_VERSION` because signing reads the
  0409 one and rejects the product name. `ProductName` comes from
  `windows/resources/isdm-app.properties`, which replaces jpackage's
  launcher template.
- **One process**: `win.norestart=true` is added to the launcher
  config, so the launcher doesn't re-run itself as a child (which
  exists only to put the app dir on PATH — ISDM needs no PATH entry).

## 6. macOS

One architecture per run (`isdm-app-<ver>-<arch>.dmg`); CI builds
arm64 on `macos-15` and attaches it to the release.

1. **jpackage app image**: identifier `io.github.yourbossdonpely.isdm`,
   package name `ISDM`, icon `packaging/icons/isdm.icns` (or built
   from the logo PNGs with `iconutil` when absent).
2. **Info.plist patch** (jpackage has no options for any of this):
   `CFBundleDisplayName` stays `isdm-app` while `en.lproj` carries the
   names people see (`ISDM` / the full Finder name); `isdm-app://` and
   `magnet:` URL types; `.torrent` as an *imported* type
   (`org.bittorrent.torrent`, role Viewer, rank Alternate — a choice,
   never the default).
3. **LaunchServices registration** (`lsregister -f`), so the scheme
   works without a logout; skipped on CI, where it would keep files
   busy under `hdiutil`.
4. **Ad-hoc re-sign** (`codesign --force --deep -s -`): jpackage signed
   before the plist edits, so its signature no longer matches. The
   build fails unless `codesign --verify --deep --strict` passes.
5. **DMG**: the patched bundle (`ditto`, keeping the signature) plus
   an `/Applications` symlink and `License.txt` (drag-install DMGs
   show no license UI), via `hdiutil create` (UDZO, HFS+) with 5
   "Resource busy" retries, then `hdiutil verify`.

A jpackage-made DMG would carry the unpatched plist (no scheme, broken
signature), so it is never used; `--type pkg` likewise can't be
patched (its `.app` is made in jpackage's temp dir) — build
`app-image` first, then package that image.

## 7. Linux

### 7.1 Docker build

`build-linux.sh` builds the jar on the host, then builds
`packaging/linux/Dockerfile`'s image for `--arch` (default: the host's;
the other arch is emulated and slow) and runs `linux/package.sh` in
it. The image is Ubuntu 22.04 — the oldest supported release, so the
tooling is the oldest the packages must work with — with the pinned
JBR (build args from `jdk.properties`), nfpm 2.47.0, and the Flatpak
tooling, all checksum-checked. It also installs the X11/Wayland/font/
sound libraries the runtime links against, so the AppCDS dump runs and
`ldd` can verify the packages' dependency lists (every `.so` the image
needs must resolve against `nfpm.yaml`, save the runtime's own).

### 7.2 Desktop entry

`isdm-app.desktop`: display `Name=`, `isdm-app://` + `magnet:` +
`application/x-bittorrent` in `MimeType`, `StartupWMClass`, and
`StartupNotify=false` — GNOME ends its busy cursor when the first
window hands back the launch token, and JBR's Wayland toolkit never
does, so it stayed busy until the timeout. Under native Wayland the
window's app id (`awt.app.id`) is `isdm-app`, matching the file name,
so the compositor ties windows to the menu entry; the Flatpak exports
`<flatpak id>.desktop` and uses that id instead.

### 7.3 deb, rpm and Arch from one image

`nfpm.yaml` (with `ARCH`/`VERSION`/`IMAGE` filled in by `package.sh`)
installs the app image as a tree under `/opt/isdm-app`, symlinks
`/usr/bin/isdm-app`, and adds the `.desktop` file, the copyright file,
and hicolor icons 16–512. `app/.package` (containing `isdm-app`) ships
on **deb and rpm only**: the jpackage launcher reads a per-user `.cfg`
(`~/.local/isdm-app/`) only when it exists, and that only works where
dpkg/rpm own the launcher (§8). Dependencies are the AWT/X11/font libs
(deb names with `t64` alternatives for Ubuntu 24.04, rpm by soname so
every distro resolves them, Arch by package) plus a guaranteed font —
with none, Java's font setup fails and no window comes up. Wayland
client libs, GTK 3 (FlatLaf's optional native) and ALSA are
recommended, not required. The **tar.gz** is the plain image with a
versioned top folder — no `.package`, so no per-user overrides.

### 7.4 Preinstall: end running ISDM

`preinstall.sh` runs `pkill -x isdm-app` for every user before files
are replaced; autostart brings ISDM back at the next login.

### 7.5 Postinstall / postremove: refresh the caches

Both scripts refresh the menu database
(`update-desktop-database /usr/share/applications`) and the icon cache
(`gtk-update-icon-cache hicolor`) when those tools exist — covering
the menu entry, icons and the `isdm-app://` handler.

### 7.6 Native Wayland

Linux bundles ship JBR, whose `java.desktop` carries `WLToolkit` next
to the X11 one. The app selects it before AWT loads: an explicit
`-Dawt.toolkit.name`, else `ISDM_WAYLAND` (`1`/`0` — the way out when
Wayland breaks startup and the setting can't be reached), else the
Advanced setting (JBR presets `XToolkit`, which counts as the default,
not a choice). Without it ISDM runs through XWayland. WLToolkit gets
neither XSETTINGS font nor desktop AA hints, so `DesktopFontSettings`
reads both from the desktop portal (`org.freedesktop.portal.Settings`,
the `org.gnome.desktop.interface` namespace) — what GTK apps read.

### 7.7 Tray: D-Bus first, AWT fallback

The Wayland toolkit has no AWT tray at all, so the Linux tray icon is
a D-Bus `StatusNotifierItem` with a `com.canonical.dbusmenu` menu
(KDE, Cinnamon, Xfce/LXQt, waybar, GNOME's AppIndicator). When there
is no session bus or watcher, install gives up cleanly and the caller
falls back to the AWT tray.

### 7.8 Flatpak

`flatpak/build-flatpak.sh` builds without flatpak-builder (it needs a
privileged container): `build-init` (the Platform stands in for the
SDK — nothing is compiled), copy of the image to `/app` (no `.package`
here either), icons + desktop file + metainfo, a hand-composed
AppStream catalog with cached icons (so Software/Discover show the
name and icon when the `.flatpak` is opened), then `build-export` and
`build-bundle` against the `org.freedesktop.Platform//25.08` runtime
(kept in step with the Dockerfile). The bundle has no `--repo-url`, so
Flatpak never updates it by itself; only the runtime comes from
Flathub, on first install. Sandbox permissions live in `finish-args`.

## 8. Per-user launcher overrides

Where `app/.package` exists (deb and rpm only), the jpackage launcher
additionally reads a per-user `.cfg` from `~/.local/isdm-app/`; on
Windows, macOS, tarball and Flatpak the installed config is the only
one. The known use is **JitOverride's "Full JIT"**: a per-user copy
that drops `jit-directives.json` (full C2) while keeping the rest of
the installed config. Note: the scripts reference JitOverride, but no
writer for it is in the tree — the app side is missing or unmerged. A
stale pre-module override (`app.classpath=$APPDIR/isdm-app.jar`, a jar
no longer installed) still starts (the module exports `isdm.app`) and
is rewritten on start.

## 9. Signing

Current state: the MSI is **unsigned** (Windows shows "Unknown
publisher"), the macOS bundle is **ad-hoc signed only** (first launch
needs right-click → Open), and the Linux packages are unsigned.

Both paths are **already wired** and switch on when the secrets exist:

- macOS: `release.yml` imports the Developer ID certificate into a temporary
  keychain and sets `ISDM_MAC_SIGN_IDENTITY`, which `build-bundle.sh` uses
  instead of the ad-hoc `-s -` (hardened runtime + timestamp); the DMG is then
  signed, notarized, stapled and Gatekeeper-assessed.
- Windows: `build-bundle.ps1` signs the launcher and the MSI with SignTool when
  `ISDM_SIGN_PFX` is set (after the BrowseDlg edit above); a manual-dispatch CI
  job does the same with Azure Artifact Signing.

Accounts, prices, secret names and eligibility: `docs/SIGNING.md`.
The plan's own checklist: `docs/V1-RELEASE-PLAN.md` §2.

Mechanics this file owns:

- The MSI's BrowseDlg-row delete (§5.10) must run **before** any
  signing step — it edits the finished database.
- The launcher keeps exactly one, language-neutral version resource
  with the product name (§5.11): signing reads the 0409 one and
  rejects anything else.
- On macOS, signing replaces step 4 of §6 (Developer ID + notarize +
  staple) without changing the other steps. Notarize the **DMG**, not the
  `.app`: notarytool does not accept a bare bundle, and Gatekeeper assesses the
  container the user opens.

## 10. Versioning

Single source of truth: `currentVersion` in
`source/isdm-app/src/main/resources/app-version.json` (now `9.1.0`).
It feeds the DMG name, deb/rpm/Arch versions, the Windows kit name,
the MSI `Version` (which must stay numeric `a.b.c`), the About dialog,
the torrent peer-id, and the extension handshake — each build reads it
from the jar (§2). Rules (the updater and the extensions compare
numerically): stay on the 9.x line and keep climbing from `9.0.12`;
never drop below `9.0.9` (shipped extensions warn, and can't be
updated in place); a `-suffix` on the tag marks a prerelease, the bare
tag is stable. The Maven poms say `0.0.1-SNAPSHOT` (jar file names
only; harmless). Full story: `docs/V1-RELEASE-PLAN.md`.

## 11. Replacing ISDM 8

- Linux: the packages `replaces`/`conflicts` `xdman` and `xdman_gtk`,
  ISDM 8's deb names — installing ISDM 9 removes them.
- Windows: the Microsoft Store predecessor is removed by the flow in
  §5.5; a 9.0.1-named shortcut is cleaned up on install (§5.2).
- Settings and download lists are **not** imported; downloaded files
  stay where they are.

## 12. Recording the class list

Class lists are recorded **on the Mac only**, one per JDK vendor, and
checked into `packaging/cds/`: `liberica.classlist` (macOS + Windows)
on the pinned Liberica, `jbr.classlist` (Linux) on the pinned JBR's
macOS build (which records the list and builds nothing). Windows-only
classes aren't in the list — they load from the modules (~0.3 MB
cost); staleness is checked where the list was recorded.

- **Scripted** (`build-bundle.sh --record-server <url>`):
  `packaging/recording/RecordServer.java` serves a session
  (`RecordingSession`) that behaves like a user plus the extension:
  plain/chunked/Basic-auth HTTP, HLS (+ separate audio, WebVTT,
  AES-128 variant), DASH (+ WebVTT), a progressive MP4, three batches
  (one with a Bilibili-style split video), an authenticating proxy,
  and real HTTPS downloads (a 601 MB PyPI wheel, a 17 MB NuGet
  package). It runs on a fresh profile, exits by itself with the
  failed-step count as the exit code, and the build refuses to update
  the list on any failure. The ~700 MB of session downloads are
  deleted afterwards.
- **Manual** (`--record-classes`): use the build as users do — run a
  real download to completion — and quit it from the tray.
- `--record-only` stops once the list is written (refuses `--any-jdk`).
- The written list drops the session's own classes and gains a
  `# isdm-jdk:` stamp; every dump compares it against the build JDK.
- Re-record when the JDK pin changes, when a list has no stamp, or
  when the dump reports the list out of sync.

## Appendix: doc citations (resolved December 2026)

These used to point at files that were never committed. Each now resolves:

- `docs/batch-downloader.md` (cited by `Models.kt`) — written.
- `docs/torrent.md` §3 (cited by `isdm.wxs`) — written; the citation points
  at the section that explains the ProgIds.
- `build-bundle.ps1` used to cite `signpath.md`; it now points at
  `docs/SIGNING.md`, the signing plan this repo actually has.
- `private-docs/docs/flatpak.md` (cited by `build-flatpak.sh`, `linux/package.sh`,
  `flatpak/finish-args`, the metainfo file) now cites §7.8 above.
- `private-docs/docs/transmuxer-ffmpeg-parity.md` (cited by `tools/ffparity/`)
  is `docs/TRANSMUXER-PARITY.md` — the decision table the harness's
  `allow.json` rows name.

Remaining `private-docs/` mentions in source comments (`ytdlp-download.md`,
`linux-file-chooser.md`, `hls-size-estimate.md`, `ntlm.md`) are internal design
notes that were never published; they are comments only, and the code beside
them describes the behaviour. Either publish them or fold their content into
`docs/` if contributors keep asking.
