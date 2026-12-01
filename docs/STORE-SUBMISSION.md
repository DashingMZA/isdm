# Publishing the ISDM extensions to the Chrome and Firefox stores

The packages are built and validated (`source/browser-extension/build/`); the actual
submission must be done by Don PELY (store accounts, the Chrome $5 fee, and the legal
agreements are all yours). This file is the complete click-list.

## Status: ready to submit

| Item | Chrome | Firefox |
|---|---|---|
| Package | `isdm-chrome-3.6.zip` (MV3, all validations pass) | `isdm-firefox-1.2.zip` (web-ext lint clean) |
| Name (limit) | ISDM Integration Module (75) | ISDM Browser Monitor v9+ (50) |
| Short description | manifest text, 104 chars (limit 132) | same text, no hard limit |
| Screenshots | 3 × 1280×800 in `chrome-store/assets/out/` | reuse the same 3 |
| Promo tiles | `promo-small.jpg` 440×280, `promo-marquee.jpg` 1400×560 | n/a |
| Privacy policy | `chrome-store/PRIVACY.md` (link the GitHub page URL) | same URL |
| Source code | plain JS, nothing extra needed | plain JS, nothing extra needed |

Before submitting, replace `screenshot-3-app.jpg`: it was captured before the gold UI
shipped, so it shows the old gray window. Retake it from a v0.4.0+ install (1280×800,
main window with at least one finished download) and drop it in
`source/browser-extension/chrome-store/assets/out/`. The two popup screenshots are
still accurate.

Store copy to reuse: "Send downloads and videos from your browser straight to ISDM,
the free gold download manager for Windows, macOS and Linux. Everything stays on
your computer."

## Chrome Web Store

1. Register at the [developer dashboard](https://chrome.google.com/webstore/devconsole)
   (Google account + one-time $5 fee).
2. New item → upload `isdm-chrome-3.6.zip`.
3. Listing: name and short description come from the manifest; category
   **Productivity**; add the 3 screenshots (required), the small promo tile
   (required), the marquee; paste the privacy policy URL.
4. Single purpose: "Send downloads and videos from the browser to the ISDM
   desktop download manager."
5. Permission justifications (paste per permission):
   - Host access (`*://*/*`): detect downloadable files and media across sites.
   - `cookies`: authenticated sites only serve files to signed-in visitors.
   - `webRequest`: read media request headers and HLS playlists.
   - `tabs`: associate captures with their tab for the bulk picker.
   - `menus`: the "Download with ISDM" context menu.
   - `downloads`: hand browser downloads to ISDM.
   - `storage`: filter preferences and the monitoring toggle.
6. Data safety: the extension reads URLs, cookies, headers and HLS playlist
   text and sends them **only to ISDM on the same computer** (`127.0.0.1`);
   nothing leaves the machine, nothing is shared or sold; uninstalling removes
   the stored preferences. Answer accordingly; expect a follow-up question or two.
7. Submit for review (new listings: days to weeks).

## Firefox (addons.mozilla.org)

1. Create a free Firefox account and open [AMO developer hub](https://addons.mozilla.org/developers/).
2. Submit `isdm-firefox-1.2.zip` as a listed add-on.
3. Fill name, description, screenshots and the privacy policy URL as above.
4. License: **GPL-3.0-or-later** ("GNU General Public License v3.0 or later"),
   the same licence as the app. Both extensions are part of ISDM and are
   Copyright (C) 2026 Don PELY; there is no other licence option to pick.
5. `data_collection_permissions` in the manifest says `none` (everything stays
   on localhost); reviewers may ask about the cookie/URL access — same answer
   as the Chrome data-safety section above.
6. Submit; new listings get human review (days to weeks).

## After both listings are live

Hand me the two store URLs. I will then:

1. Point the in-app install buttons and the update banner at the stores
   (replacing the release-zip downloads).
2. Repackage + re-verify, cut the next release, and update the `extension/`
   guide pages to prefer the stores.
