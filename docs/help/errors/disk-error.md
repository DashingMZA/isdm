# Disk error

> You see this as: "Disk error."

## What happened

ISDM ran out of room (or permission) while writing. The download stops
to protect the bytes already saved — they stay on disk for a resume.

## Common causes

- The drive is full or over quota.
- The download folder is on a USB drive or network share that
  disconnected.
- ISDM has no write permission for the folder.

## How to fix it

1. Check free space on the drive holding your download folder. Video
   projects and datasets need their full size plus a little headroom.
2. If the folder is on removable or network storage, reconnect it and
   resume.
3. Pick a folder ISDM can write to (**Settings → General → download
   folder**), then resume — ISDM reuses the saved progress.
4. On a failing drive (clicking noises, other corrupt files), move the
   download folder to a healthy drive first.

## Still stuck?

If space and permissions look fine, the drive itself may be failing:
run your OS disk check. For anything else, attach the log from the
`logs` folder in your ISDM data folder (Windows:
`%LOCALAPPDATA%\isdm-app`, macOS:
`~/Library/Application Support/isdm-app`, Linux:
`~/.local/share/isdm-app`) to an issue at
<https://github.com/yourbossdonpely/ISDM/issues>.
