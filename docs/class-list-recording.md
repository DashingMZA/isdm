# Recording the AppCDS class lists

The two lists in `source/packaging/cds/` — `liberica.classlist`
(macOS + Windows) and `jbr.classlist` (Linux) — are recorded by
actually running ISDM and dumping every class it loads
(`-XX:DumpLoadedClassList`). This file is the how-to; what the lists
are and how the archives use them is in `APPCDS.md`, and the place of
recording in the whole build is `PACKAGING.md` §12.

## 0. Recording both lists on the Mac

Lists are recorded **on the Mac only**. The one command that does both:

```bash
packaging/recording/record-all.sh [--no-build] [--only liberica|jbr]
```

What it does:

1. Refuses unless this is macOS, unless port 8597 is free (quit any
   running ISDM first), and unless ports 8780/8781 are free (no other
   RecordServer running).
2. Builds `isdm-app/target/isdm-app.jar` once for both lists
   (`mvn -q -pl isdm-app -am package`; `--no-build` reuses it,
   building only when missing).
3. Starts `RecordServer.java` on `http://127.0.0.1:8780` (proxy on
   8781, log at `build/record-server.log`) and waits up to 10 minutes
   for `/session.properties` — the first start generates the HLS/DASH
   media with ffmpeg, which takes a while. If the server exits, the
   last 20 log lines are printed.
4. Runs `record-liberica.sh` then `record-jbr.sh` against it
   (`--only` picks one), stops the server, and ends with
   `git diff --stat -- packaging/cds/` for review (§5).

### 0.1 Recording on Windows instead

`source/packaging/recording/record-windows.ps1` is the Windows
counterpart of `record-all.sh`. It runs from a folder holding
everything it needs, flat, next to the script:

```
record-windows.ps1, RecordServer.java, ffmpeg.exe, ModularJar.java,
module-info.java, jdk.properties, isdm-app.jar
```

- `ffmpeg.exe` is needed only until the server has made its media
  (`record-assets\media\.done`); when missing it is downloaded from
  gyan.dev (release build, SHA-256 checked). Copying the Mac's
  `build/record-assets` over skips the media step entirely.
- The JDK cache is `%ISDM_CLASSLIST_CACHE%`, defaulting to (and then
  persistently set to) `%USERPROFILE%\jdks`, where the Windows build
  scripts look too. Pinned JDKs are found there or downloaded with
  checksum checks (BellSoft SHA-1, JetBrains SHA-512). Always the
  **x64** JDKs — also on an ARM64 machine, where they run emulated.
- Per vendor: link a runtime the way `build-bundle.ps1` does but with
  the recording session left in the app module; run it with the
  launcher's flags, `-XX:DumpLoadedClassList`, and the scripted
  session; drop the session's classes and stamp the list.
- Run it in the desktop session (ISDM opens windows) with no ISDM
  running (port 8597). Everything written stays in the folder
  (`record-assets\`, `work\<vendor>\`, the log, `out\`), and the
  `out\` lists are copied into `packaging/cds/`.

## 1. When to re-record

- **The JDK pin changed.** `jdk.properties` says it plainly: change a
  version only together with re-recording that vendor's list — the
  `@cp` and lambda lines hold only for the recorded build.
- **The list has no `# isdm-jdk:` stamp** (recorded before the pin):
  every build warns until it is re-recorded.
- **The dump reports stale lines on the Mac's Liberica arm64 build**,
  where the list was recorded ("JDK or app changed since it was
  recorded"). Anywhere else skipped lines are expected (§3.2).
- **The app changed a lot.** A stale list still archives the classes,
  only less pre-resolved — but a recording after big UI/engine work
  keeps the archive complete.

Accepted cost of Mac-only lists, measured on Windows: ~0.3 MB more
than a Windows-recorded list, from Windows-only classes loading
outside the archive.

## 2. What the session exercises

`RecordingSession` (`-Disdm.record.session=<server url>`, macOS only,
against `RecordServer.java`) does what a user and the browser
extension do: messages go to the integration port the way the
extension sends them, every dialog is answered by clicking its buttons
on the EDT, and steps run one after another, each waiting for its
downloads to end:

| Step | Exercises |
|---|---|
| http, https, chunked, basic-auth | Plain, TLS, chunked and password HTTP downloads |
| proxy | HTTP + HTTPS downloads through the authenticating proxy |
| hls, hls-aes, dash, mp4 | HLS (+ separate audio, subtitles), AES-128 HLS, DASH (+ subtitles), progressive MP4 |
| batch, batch-each, batch-merged | Three batches, incl. a Bilibili-style split video merged into one item |
| settings, menu, properties | Settings dialog, sort menu, download properties |
| clipboard | Paste-URL-to-new-download |
| checksum, sound | Checksum verify, completion + UI sounds |
| stream-dialog | HLS/DASH/media URLs opened through the stream dialog (`?via=dialog`, so they don't re-download the media steps) |

Mechanics: a throwaway profile (`-Duser.home` / `-Disdm.data.dir`
under `build/record-home`, starting from first run, leaving the
user's downloads alone); completion sounds on so that path loads too.
Each step prints a `RECORD: <name>: OK …` / `FAILED …` line, the run
ends with `RECORD: all steps passed` (or the failure count), and the
exit code is the number of failed steps — the build refuses to update
the list on any failure. Step timeout is 15 minutes (the HTTPS step
fetches 601 MB), UI waits 60 s. Afterwards the ~700 MB of session
downloads are deleted (logs kept), so repeated recordings don't fill
a small disk.

## 3. How a recording runs

### 3.1 One vendor at a time

```bash
packaging/recording/record-liberica.sh [--build] [SERVER_URL]
packaging/recording/record-jbr.sh [--build] [SERVER_URL]
```

Both set `RECORD_VENDOR` and source `record-common.sh` (never run on
its own), which, for this process only:

1. Fetches the pinned JDK for this Mac's architecture
   (`fetch-jdk.sh mac-$ARCH` / `jbr-mac-$ARCH`) and verifies vendor +
   runtime version — BellSoft + `liberica.runtime`, or JetBrains +
   `jbr.version`/`jbr.build.
2. Requires port 8597 free and the record server answering
   `$SERVER/session.properties` (default `http://127.0.0.1:8780`;
   start one in another shell with
   `java packaging/recording/RecordServer.java`).
3. Builds the jar when missing (`--build` forces it).
4. Runs `build-bundle.sh -s --record-only --record-server $SERVER`.
5. Verifies the list was rewritten, its first line is the expected
   `# isdm-jdk:` stamp, and prints the class count
   (`<n> classes, <stamp>`).

### 3.2 What `--record-only` does

- Links a runtime whose app module **still holds the recording
  session** (`isdm.app.recording`) — the shipped runtime is linked
  again without it afterwards, and the fat jar keeps it for the next
  recording.
- Runs it with the launcher flags, the JIT directive + FlatLaf path
  with their build paths, the throwaway-profile properties (§2) and
  `-XX:DumpLoadedClassList`.
- Writes the list minus the session's own classes (they never load in
  a user's run) plus the stamp, then stops: no archive, no bundle.
  The JBR run additionally exits before any macOS bundle
  ("recorded on JBR for the Linux builds"). `--record-only` refuses
  `--any-jdk`: a list is recorded on the pinned JDK only.
- Dump lines skipped here mean the running JDK/jar already differs
  from the previous list — on this machine (where lists are recorded)
  that is unremarkable mid-work; what matters is that this fresh
  recording becomes the new list.

### 3.3 Recording by hand

`build-bundle.sh --record-classes` (no server): quit any running ISDM,
use the build as users do — run a real download to completion — and
quit it from the tray. Same stamp, same checks, no script. Useful for
quick iterations; `record-all.sh` stays the reproducible path.

## 4. The record server

`source/packaging/recording/RecordServer.java`:

```bash
java packaging/recording/RecordServer.java [--port 8780] [--assets build/record-assets]
```

- Needs JDK 17+, and ffmpeg on `PATH` the first time only, to
  generate the media into the assets folder. The authenticating proxy
  listens on port + 1 (Basic, `isdm` / `isdm-record`).
- `/` is a hello page; `/session.properties` is the session's
  playlist (paths are server-relative unless absolute URLs):

| Key | Value |
|---|---|
| `user`, `password`, `proxy.port` | `isdm`, `isdm-record`, port + 1 |
| `https.url`, `https.proxy.url` | 601 MB PyPI wheel, 17 MB NuGet package (immutable, CDN-served, ranged — and different, or ISDM's duplicate prompt appears) |
| `http.file`, `http.proxy.file` | 32 MB plain file, 2 MB via-proxy file |
| `auth.file`, `chunked.file` | 8 MB Basic-auth file, 6 MB chunked stream |
| `hls`, `hls.media`, `hls.aes` | HLS master, media playlist, AES-128 playlist |
| `dash`, `video`, `video.size` | DASH manifest, progressive MP4 + its byte size |
| `batch`, `batch.each`, `batch.merged` | File triples; merged = Bilibili-style video + audio tracks (`…/4242-1-30080.m4s` video, `…-30280.m4s` audio) + one file |

- Media is regenerated when `MEDIA_VERSION` changes. Run the server on
  the Mac that records and pass `http://127.0.0.1:<port>` to the
  build; it prints per-address `Record with: --record-server …`
  lines on start.

## 5. Reviewing and committing the lists

- `git diff --stat -- packaging/cds/` after `record-all.sh`: expect
  the stamp line plus class churn, not a rewrite to nothing.
- The first line must be `# isdm-jdk: <vendor> <runtime>` matching
  `jdk.properties`; the scripts already enforce this (§3.1).
- Never hand-edit a list (`# NOTE: Do not modify this file`): a
  wrong `@cp`/lambda line silently degrades the archive instead of
  failing loudly.
- Commit the list together with the change that required it (JDK pin
  bump, feature work) so bisection keeps them in step.

## 6. Troubleshooting

| Symptom | Fix |
|---|---|
| "port 8597 is in use" | Quit the running ISDM (the session drives the port itself) |
| RecordServer exits at once | Read `build/record-server.log` (usually ffmpeg/media or ports) |
| Server "didn't answer within 10 minutes" | First media generation on a slow box; check the log, retry |
| `RECORD: … FAILED …` | The list is **not** updated; fix the app/server issue and re-run |
| Stamp mismatch after recording | Wrong JDK recorded it — `record-common.sh` blocks this; with raw `build-bundle.sh`, check `JAVA_HOME` |
| Stale dump lines on mac-arm64 Liberica | Re-record (§1): JDK or app moved on |
| Skipped lines on Windows/Linux builds | Expected: the Mac-recorded list names classes they lack (`APPCDS.md` §4) |
