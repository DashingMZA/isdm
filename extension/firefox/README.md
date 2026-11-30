# ISDM extension for Firefox

Older ISDM versions link here.

> Release Firefox only installs extensions signed through addons.mozilla.org,
> so until our store listing ships this build needs **Firefox Developer Edition**
> or **Nightly** (or another Firefox-based browser with signing disabled).

1. Download [isdm-firefox.zip](https://github.com/yourbossdonpely/isdm/releases/latest/download/isdm-firefox.zip).
2. Unzip it into a permanent folder (keep that folder; deleting it removes the extension).
3. Open `about:debugging#/runtime/this-firefox`.
4. Click **Load Temporary Add-on** and pick the unzipped folder's `manifest.json`.
   (Temporary add-ons unload on restart; the store listing will fix that.)

ISDM v0.4.0 and newer download and unpack the build for you: open ISDM →
Settings → Browsers and click the Firefox tile.
