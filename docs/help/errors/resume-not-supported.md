# Server does not support resume

> You see this as: "Server does not support resume."

## What happened

ISDM asked to continue from where it stopped, but this server only
sends files from the very first byte. Pausing, connection drops, and
restarts all cost progress on such servers.

## Common causes

- Small sites and scripts that ignore resume requests.
- Links that changed between attempts (each visit is a "new" file to
  the server) — see also [link-expired](link-expired.md).

## How to fix it

1. Restart the download from the beginning on a stable connection and
   let it run to the end without pausing.
2. Don't close ISDM, sleep the computer, or switch networks mid-way.
3. For big files on such servers, download at night or off-peak when
   your connection is steadiest.
4. If every attempt dies near the end, the link itself may be rotating:
   re-add it fresh and start immediately.

ISDM always tries to resume first — this message only appears when the
server genuinely refuses.

## Still stuck?

If a major site always refuses resume, tell us at
<https://github.com/yourbossdonpely/ISDM/issues> with the site name and
the log from the `logs` folder in your ISDM data folder (Windows:
`%LOCALAPPDATA%\isdm-app`, macOS:
`~/Library/Application Support/isdm-app`, Linux:
`~/.local/share/isdm-app`).
