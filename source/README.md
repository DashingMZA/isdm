<p align="center">
  <img src="../branding/isdm-gold-icon.jpg" height="120" alt="ISDM gold download icon"/>
</p>

<h1 align="center">Internet Supreme Download Manager (ISDM)</h1>

<p align="center">
  <b>Fast, resumable downloads with a premium gold + black UI — free and open-source forever.</b>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/platform-Windows%20%7C%20macOS%20%7C%20Linux-gold?style=flat-square" alt="Platforms"/>
  <img src="https://img.shields.io/badge/license-GPL--3.0-blue?style=flat-square" alt="GPL-3.0"/>
  <img src="https://img.shields.io/badge/UI-gold%20%2B%20black-black?style=flat-square" alt="Gold UI"/>
</p>

ISDM is a desktop download manager for **Windows, macOS and Linux**:

- Multi-connection segmented downloading, resume, refresh expired links
- Video grabber: HLS / DASH to MP4, torrents / magnet links, batch + bulk downloads
- Browser integration (Chrome / Firefox / Edge / Brave) over local-only `127.0.0.1`
- Scheduler, queues, categories, checksum verify, antivirus hook, proxy + auth
- Premium gold-shine light theme + black-gold dark theme, multicolor file-type icons

The full project readme lives at [`../README.md`](../README.md).


## Build from source

Requirements: JDK 25 (Maven toolchain) + Maven.

```bash
# 1. Point Maven at your JDK 25
cp packaging/toolchains.sample.xml ~/.m2/toolchains.xml   # then edit jdkHome

# 2. Build the app (fat jar: isdm-app/target/isdm-app.jar)
mvn -q -pl isdm-app -am package

# 3. Run it
java -jar isdm-app/target/isdm-app.jar
```

| Module | What it is |
|---|---|
| `isdm-core` | Download engine (HTTP, HLS, DASH, batch), no UI dependencies, JDK 8 compatible |
| `isdm-app` | Swing desktop app (FlatLaf) and browser-integration server |
| `browser-extension` | Chrome and Firefox extensions |

Releases, help pages and issue tracking all live on the
[ISDM GitHub repository](https://github.com/yourbossdonpely/ISDM).
There is no separate ISDM website: everything is updated from GitHub.

## Community & support

Questions, tips or help: open a [discussion](https://github.com/yourbossdonpely/ISDM/discussions)
or [issue](https://github.com/yourbossdonpely/ISDM/issues) on GitHub.

## Uninstalling

- **Windows:** Settings → Apps → Installed apps → *Internet Supreme Download Manager* → Uninstall.
- **macOS:** quit ISDM, then drag `ISDM` from Applications to the Trash.
- **Linux:** `sudo apt remove isdm-app` (Debian/Ubuntu), `sudo dnf remove isdm-app` (Fedora) or
  `sudo pacman -R isdm-app` (Arch).

Uninstalling keeps your settings and download list. To remove them too, delete the data folder:
`%LOCALAPPDATA%\isdm-app` (Windows), `~/Library/Application Support/isdm-app` (macOS) or
`~/.local/share/isdm-app` (Linux).

## Privacy

ISDM has no accounts, analytics or tracking, and keeps your data on your computer.
See [docs/privacy.html](docs/privacy.html).

## Disclaimer

ISDM is a general-purpose download manager intended for lawful use only.
Use ISDM only to download content that you own or are authorized to download, in compliance
with applicable laws and the terms of service of the websites you use.
