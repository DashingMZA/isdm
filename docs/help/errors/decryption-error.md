# Unable to decrypt the video

> You see this as: "Unable to decrypt the video."

## What happened

The video's pieces are encrypted (normal for many HLS streams) and the
key ISDM got was missing, wrong, or for different pieces. Without the
right key the pieces are just noise, so ISDM stops instead of saving a
broken file.

## Common causes

- The key expired or rotated between capturing the video and fetching
  its pieces.
- You were logged out (or never logged in) when the key was fetched.
- The video uses DRM (Widevine, FairPlay, PlayReady): those keys are
  locked to the site's own player and ISDM cannot use them.

## How to fix it

1. Log in to the site in your browser, play the video briefly, then
   send it to ISDM again with the **ISDM Integration Module**
   extension and start promptly — keys can rotate within minutes.
2. Don't pause long between adding the video and downloading it.
3. If the site labels the video as DRM-protected, it cannot be
   downloaded — use the site's own offline feature instead. ISDM is
   for content you own or are allowed to keep, with no DRM
   circumvention.

## Still stuck?

For a non-DRM video that keeps failing, open an issue at
<https://github.com/yourbossdonpely/ISDM/issues> with the site name and
the log from the `logs` folder in your ISDM data folder (Windows:
`%LOCALAPPDATA%\isdm-app`, macOS:
`~/Library/Application Support/isdm-app`, Linux:
`~/.local/share/isdm-app`).
