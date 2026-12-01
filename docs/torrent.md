# Torrents, magnet links and `.torrent` files

How ISDM handles BitTorrent, and exactly what the Windows installer registers.
The engine itself is the locked, hash-checked library in
`source/packaging/torrent/binaries.lock` (see `PACKAGING.md` §4.2).

## 1. What ships

- `libxdmtorrent` (`.dll` / `.dylib` / `.so`) is copied into the app image as a
  file next to the module and loaded via `-Disdm.torrent.library`. It is never
  built here; the static CRT means no Visual C++ runtime is needed.
- `--no-torrent` (bundling) leaves it out, and the app then does not offer
  torrents at all.
- The torrent engine runs on its own thread with a listener port picked per
  install, plus DHT/uTP over UDP.

## 2. Adding a torrent

- **Magnet links**: the `magnet:` scheme is registered as a *choice*, never the
  default browser handler (see §3).
- **`.torrent` files**: registered as an imported type, so the OS offers ISDM in
  "Open with" without taking the association from another client.
- **From the app**: the torrent window accepts a magnet link or a saved
  `.torrent` file directly.

## 3. Windows registration (why "a choice, not the default")

`source/packaging/windows/isdm.wxs` registers two ProgIds, `ISDM.Magnet` and
`ISDM.Torrent`, and lists them under `Capabilities` + `RegisteredApplications`
so Windows can offer ISDM in **Default apps / Open with** (`OpenWithProgids`).
It never writes the `UserChoice` keys: whatever client the user already chose
stays the default. Existing `MimeType` registrations from other clients are left
untouched.

Uninstall removes the ProgIds, the capabilities entry and the registered
application. It does not touch files the user downloaded.

## 4. Firewall

The options page's checkbox (ticked on fresh installs) adds an incoming rule
tied to `isdm-app.exe` — by program, not port, because the port is random per
install — for all protocols and profiles, removed on uninstall. The choice is
stored under `HKLM\Software\ISDM` so updates (quiet ones included) keep an
unticked box unticked. A per-user install cannot elevate, so the box is greyed
out there. A block rule the user made by dismissing a prompt still wins.

Full details: `PACKAGING.md` §5.9.

## 5. Recording and seeding

- Seeding is a *finished* download's state, not a separate record: a torrent
  that finishes and seeds keeps `RecordStatus.FINISHED`, so every finished-only
  action keeps working.
- Seeding never resumes by itself after a restart.
- If a seeding torrent's files are deleted or moved, seeding stops and the
  download stays finished (a file error, not a failed download).

## 6. macOS and Linux

- macOS: `magnet:` URL type and `.torrent` as an imported type
  (`org.bittorrent.torrent`, role Viewer, rank Alternate) in `Info.plist`;
  LaunchServices registration happens at build time on a real Mac.
- Linux: `MimeType` lists `magnet:` and `application/x-bittorrent` in
  `isdm-app.desktop`; the Flatpak export uses the Flatpak id's desktop file.

## 7. Privacy

DHT and peer exchange talk to other peers directly; no tracker or account is
required by ISDM itself. Use ISDM only for content you own or are authorized to
download.
