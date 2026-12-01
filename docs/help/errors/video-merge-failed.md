# Unable to combine the video segments

> You see this as: "Unable to combine the video segments."

## What happened

All (or most) of the HLS/DASH video pieces downloaded, but joining them
into one MP4 file failed. The pieces stay in the temporary folder, so a
retry doesn't re-download everything.

## Common causes

- One segment is corrupt or in a format the joiner didn't expect.
- The drive ran out of space during the join (see
  [disk-error](disk-error.md)).
- An unusual codec combination in the stream.

## How to fix it

1. Retry the download first — transient glitches are the most common
   cause.
2. Make sure there is free space: the join needs room for the finished
   MP4 next to the pieces.
3. Try the **"Use ffmpeg for muxing"** option for this download: it
   joins the pieces with ffmpeg instead of ISDM's built-in joiner and
   handles more exotic streams.
4. If it still fails, keep the temporary pieces (don't delete the
   entry) and report it — the pieces tell us exactly what broke.

## Still stuck?

Open an issue at <https://github.com/yourbossdonpely/ISDM/issues> with
the site name, which quality you picked, and the log from the `logs`
folder in your ISDM data folder (Windows:
`%LOCALAPPDATA%\isdm-app`, macOS:
`~/Library/Application Support/isdm-app`, Linux:
`~/.local/share/isdm-app`). Please only report videos you own or are
allowed to keep.
