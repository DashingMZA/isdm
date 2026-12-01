# ISDM AppCDS archives (APPCDS.md)

How ISDM's ahead-of-time class-data archives are recorded, dumped,
verified and used. Build scripts and code cite this file by section;
the recording procedure itself lives in `PACKAGING.md` §12
("Recording the class list").

> Provenance: like `PACKAGING.md`, this file was never committed and
> was reconstructed in December 2026 from the build scripts and the
> comments that cite it.

## 1. What AppCDS buys ISDM

A static archive of JDK + app classes, mapped read-only at startup
instead of parsed into metaspace: **~19 MB less at idle**. It also
carries ~3.4 MB of pre-built heap objects and the archived module
graph — but only when the runtime flags let them map (§8).

## 2. Class lists: one per JDK vendor

`source/packaging/cds/` holds two checked-in lists:

| List | Recorded on | Used by |
|---|---|---|
| `liberica.classlist` | Pinned Liberica, on the Mac | macOS and Windows bundles |
| `jbr.classlist` | Pinned JBR's macOS build, on the Mac | Linux bundles |

A list's `@cp` and lambda lines hold only for the JDK build they were
recorded on, so each list carries a stamp as its first line, compared
against the build JDK before every dump:

```
# isdm-jdk: BellSoft 25.0.5.1+5-LTS
# isdm-jdk: JetBrains s.r.o. 25.0.4.1+1-b635.70
```

(The stamp is `IMPLEMENTOR` + `JAVA_RUNTIME_VERSION` from the JDK's
`release` file.) An unstamped list (recorded before the JDK pin)
builds with a warning to re-record; a list stamped with another build
fails the build unless `--any-jdk` / `-AnyJdk`. Classes only another
OS loads (Win32/Wayland toolkit peers, `utils/win`) aren't in either
list; they load from the modules as usual.

## 3. Why the app must be a module

The JVM checks a **classpath jar** against the archive by size and
**exact mtime** — and an MSI install shifts mtimes by the build/install
time-zone gap (cabinets store local time). Classes in the **runtime
image** are checked by **size only**, so the archive survives installs
and copies. That is why the fat jar becomes module `isdm.app`
(`ModularJar.java`, `packaging/module/module-info.java`) and is linked
into the image with jlink. Full story: `PACKAGING.md` §3.3.

## 4. Dumping the archive

Each build dumps from its vendor's list with the exact launcher flags,
plus the unlock needed for the relocation mode:

```
java -Xshare:dump <launcher flags> -XX:+UnlockDiagnosticVMOptions
  -XX:SharedClassListFile=<list> -XX:SharedArchiveFile=<app/isdm.jsa>
  -m isdm.app/isdm.app.AppMain
```

- `ArchiveRelocationMode=0` maps the archive at its preferred address,
  so its pages stay shared instead of turning private on relocation
  (−9 MB).
- Dump lines skipped (`out of sync`, `Preload Warning`): the class is
  still archived, only less pre-resolved. On the Mac's Liberica arm64
  build — where the list was recorded — any skipped line is the cue to
  re-record. Anywhere else the list also names classes that OS/arch
  doesn't have (~400 on Windows), so skipped lines are expected and
  staleness is checked on the Mac, not here.
- Windows dumps **two** archives: `isdm.jsa` (G1, full) and
  `isdm-zgc.jsa` (ZGC, class metadata only — JDK 25 can't archive heap
  objects under ZGC, "ZGC is not supported", so it never has the
  module graph either). macOS and Linux dump one.

## 5. Verifying the archive maps

The archive must still map once installers and copies have moved every
file time, so the build moves `lib/modules`' mtime first (the copy
jpackage makes gets a new one anyway), then starts the VM exactly as
the launcher will:

```
java <launcher flags> -XX:SharedArchiveFile=<archive>
  -XX:+UnlockDiagnosticVMOptions -XX:ArchiveRelocationMode=0
  -Xshare:on -Xlog:cds=info --dry-run -m isdm.app/isdm.app.AppMain
```

- `-Xshare:on` fails instead of running without the archive: a mapping
  failure breaks the build, with the `cds-check` log attached.
- The log must also show `full module graph: enabled`: the archived
  module graph is lost **silently** when a module property (`-m`,
  `--enable-native-access`) differs from the dump, so the build checks
  for it explicitly (except the ZGC archive, which never has one).
- With no class list, the bundle is built with no archive and says so.

## 6. Launcher wiring

The shipped launcher maps the archive via
`-XX:SharedArchiveFile=$APPDIR/isdm.jsa` (Windows: whichever archive
§5.8's collector pick installs). Two flag families exist only in the
launcher and are added **after** the dump, because `$APPDIR` exists
only there while the dump runs the bundled `java` directly:

- the JIT directive (`-XX:CompilerDirectivesFile=$APPDIR/…`) on the
  targets that keep C2 for crypto (`PACKAGING.md` §3.2);
- `-Dflatlaf.nativeLibraryPath=$APPDIR`.

The recording run passes both with their build paths instead, so the
recorded classes match what the launcher will load.

## 7. How the app knows it's mapped

HotSpot appends `sharing` to `java.vm.info` while a CDS archive is
mapped. `AppMain` logs it on every start:

```
CDS: archive in use       // or "not in use"
```

That log line is the first thing to check when memory looks wrong: an
unmapped archive costs the whole §1 saving back. `-Xlog:cds=info`
says why (see §8, §10).

## 8. When the JVM silently skips parts of the archive

Three quiet partial-mappings to know about (none of them errors):

1. **Initial heap too small**: the ~3.4 MB of pre-built heap objects
   must fit it, or the JVM skips them *and the archived module graph*
   without a word. 4 MB was just too small; the launcher uses `-Xms6m`.
2. **Module-property drift**: any `-m` / `--enable-native-access`
   difference between dump and run drops the archived module graph
   silently — hence the explicit check in §5.
3. **ZGC + heap objects**: unsupported on JDK 25, so the ZGC archive
   is class metadata only, always.

## 9. Files

| File | What |
|---|---|
| `source/packaging/cds/liberica.classlist` | Liberica list (§2) |
| `source/packaging/cds/jbr.classlist` | JBR list (§2) |
| `app/isdm.jsa` (in every bundle) | The mapped archive |
| `app/isdm-zgc.jsa` (Windows only) | ZGC's metadata-only archive |
| `build/cds-dump.log`, `build/cds-check*.log` | Dump + mapping-check logs |

## 10. When the JVM uses the archive

The JVM validates the archive by **JDK build, runtime image size and
VM flags — never by CPU**. The archive holds class metadata only, so:

- an x64 JDK running under emulation (Windows 11 ARM) dumps a valid
  x64 archive;
- any flag change between dump and run risks a silent full or partial
  unmap — the launcher flags and the dump flags are the same list for
  this reason (§6);
- a metadata-only archive (ZGC) still maps: less is archived, nothing
  is validated less.

## 11. Per-platform notes

- **Windows**: two archives + two launcher configs; the MSI installs
  one pair per machine (§5.8 of `PACKAGING.md`). The Liberica list was
  recorded on mac-arm64; Windows-only classes loading from the modules
  cost ~0.3 MB versus a Windows-recorded list.
- **macOS / Linux**: one archive each, dumped from their vendor's
  list. Linux records nothing locally — `jbr.classlist` comes from
  the Mac.

## 12. Why G1: memory measurements

Goal: smallest steady-state footprint in Task Manager / Activity
Monitor, with no `-Xmx` (max heap stays the default ¼ of RAM, so the
app can never hit an artificial OOM). Measured on Windows 11 ARM with
the full archive and no heap file (2026-10-12):

- **Settled**: ~64 MB for G1 vs ~67 for Serial (young gen capped) vs
  ~68 for Shenandoah.
- **Under load** (three 601 MB HTTPS downloads): G1 also had the
  lowest total working set and CPU.

G1 shrinks region by region after a compacting full GC, driven by
ISDM's own `System.gc()` calls (every 15 s while downloading, 30 s
with a window open, 2 min otherwise; also after downloads and
dialogs) — which is why explicit GC stays enabled and G1 periodic GC
stays off (it ran every 15 s even when idle). Serial used to win
because `-XX:AllocateHeapAt` kept the heap out of the private count;
that flag is gone (JDK-8390353: on Windows the JVM deletes the heap
file while mapped, so paged-out heap comes back as zeros).

## 13. Why ZGC looks smaller than it is

ZGC keeps its heap in pagefile-backed shared memory, which Task
Manager's private column leaves out — about 10–15 MB lower there than
G1 for the same process. It is a measuring artifact, not a saving:
ZGC's real memory and CPU were the highest in the §12 runs. It still
ships because it pauses the least, and becomes the install's collector
on Windows 10 1803+, with G1 as the fallback for older builds
(`PACKAGING.md` §5.8).
