# Bundle size audit (measured 2026-12-01)

Every installer carries its own JRE. This records what is actually inside one,
so "trim the bundle" is a measurement, not a guess. Numbers are from the
macOS arm64 app image built by CI (`build/mac-arm64/isdm-app.app`) and the
Windows app image (`build/ISDM`), read with `du` and `unzip -l`.

## What a macOS bundle weighs

| Part | Size | Share |
|---|---|---|
| `Contents/runtime` (jlinked JRE) | 63 MB | 62% |
| `Contents/app` | 37 MB | 36% |
| `Contents/Resources`, `MacOS`, plist | 1.3 MB | 1% |
| **Total `.app`** | **101 MB** | |

Inside `Contents/app`:

| File | Size |
|---|---|
| `isdm-app.jar` (the app as module `isdm.app`) | 26.1 MB |
| `libxdmtorrent.dylib` (torrent engine) | 12.4 MB |
| `libflatlaf-macos-arm64.dylib` | 101 KB |
| `isdm-app.cfg` | 1.5 KB |

## Already trimmed — do not "fix" these

- **Runtime is jlinked, not a copied JDK.** Only `java.desktop,java.logging,
  jdk.crypto.ec,jdk.unsupported` (+ `jdk.accessibility` on Windows) are linked.
  `lib/modules` is the single 86 MB file holding them.
- **No `ct.sym`, no `jvm.lib`, no sources.** An old direct-jpackage image on this
  machine still had `lib/ct.sym` (11 MB); the release path (`build-bundle.sh`)
  produces a runtime without it. If a future build suddenly grows ~11 MB, check
  that the build went through `jlink` and not a full-JDK copy.
- **No foreign natives.** `strip_foreign_natives` drops every platform's copy but
  this build's target: the module jar contains exactly one Conscrypt dylib
  (2.9 MB, `osx-aarch_64`) and one FlatLaf dylib, not five of each. Keeping all
  five would add ~13 MB per installer.
- **Recording session excluded** from the module jar (`--exclude
  isdm/app/recording/`); it stays only in the portable fat jar.
- **No `jdk.localedata`** unless `--with-locales` is passed (~15 MB), so locale
  formatting uses the JDK's built-in English/ROOT data. That is why the flag
  exists for anyone who needs full locale data.

## What is left, honestly

| Idea | Saving | Cost | Verdict |
|---|---|---|---|
| Drop torrent support (`--no-torrent`) | 12.4 MB (12%) | No torrents at all | Not acceptable for a download manager |
| Compress the module jar harder | 0 | Already deflated; jlink images are not re-compressed | Nothing to do |
| Strip the second FlatLaf dylib from the module | 0.1 MB | A fallback copy is in the module on purpose (`PACKAGING.md` §4.2) | Not worth it |
| `jdk.localedata` off | already off | — | Done |
| AppCDS archive | adds 3–5 MB | Saves ~19 MB of *RAM*, not disk | Keep: memory matters more |
| Ship without a runtime (require an installed JDK) | 63 MB | Breaks double-click installs | Rejected |

**Conclusion:** the bundle is already near its floor for a self-contained JRE
app. The only large remaining item is a product decision (torrents), not a
build bug. A 101 MB download is in line with other bundled-runtime desktop apps;
the `.deb`/`.rpm` are ~72 MB because they compress the same tree.

## How to re-measure

```bash
# macOS app image from CI, or source/build/mac-<arch> locally
du -sh source/build/mac-arm64/isdm-app.app/Contents/*
ls -lS source/build/mac-arm64/isdm-app.app/Contents/app
# what the module jar holds, biggest first
unzip -l source/build/mac-arm64/isdm-app.app/Contents/app/isdm-app.jar | sort -k1,1 -nr | head
```
