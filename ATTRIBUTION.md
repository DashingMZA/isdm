# ATTRIBUTION

ISDM — Internet Supreme Download Manager
Copyright (C) 2026 **Don PELY**. Don PELY is the owner and author of ISDM.

ISDM is free software: you can redistribute it and/or modify it under the terms
of the **GNU General Public License, version 3 or later**
(`SPDX-License-Identifier: GPL-3.0-or-later`). The full text is in
[`LICENSE`](LICENSE).

**GPL-3.0 covers all of ISDM:** the engine, the gold + black UI, the branding,
the installers and packaging pipeline, the System Monitor, Download Insights,
the in-app updater, the browser extensions, the translations and the
documentation. All of it is Copyright (C) 2026 Don PELY.

Because ISDM is GPL-3.0, anyone who distributes ISDM or a modified version must
also publish the complete source under the same licence, and must keep this
notice and the `LICENSE` file with it. That is what keeps ISDM free and open
forever; it does not stop anyone from selling it.

ISDM began as a fork of the XDM download engine. That heritage is credited here
as a matter of record; ISDM's source as distributed in this repository is
licensed GPL-3.0-or-later as stated above.

## Third-party components

These are libraries and assets ISDM *uses*; they are not part of ISDM's own
source and keep their own licences:

| Component | Licence |
|---|---|
| FlatLaf (UI look and feel) | Apache-2.0 |
| Conscrypt (TLS provider) | Apache-2.0 |
| OkHttp / Okio | Apache-2.0 |
| Kotlin standard library, kotlinx.* | Apache-2.0 |
| Remix Icon (icon font) | Apache-2.0 — `fonts/remixicon-LICENSE.txt` |
| Font Awesome Free (brands font only) | SIL OFL 1.1 — `fonts/fa-LICENSE.txt` |
| libtorrent-based torrent library | see `source/packaging/torrent/binaries.lock` |
| yt-dlp, deno | Separate programs, downloaded only if the user asks for Video download; each has its own licence in its own repository |

The JDK that ships inside each installer (BellSoft Liberica or JetBrains
Runtime, per `source/packaging/jdk.properties`) carries its own licence, which
the build copies into the bundle's `legal/` directory.
