# The server is busy

> You see this as: "The server is busy. Try again later."

## What happened

The server kept answering "busy" (a 429 status, a 5xx error, or an
explicit "retry later") and nothing downloaded for several minutes.
ISDM already waited and retried with growing pauses on its own — this
message means even that produced no progress.

## Common causes

- The site is overloaded or rate-limiting you.
- Too many connections at once tripped the site's protection.
- The site is down for maintenance.

## How to fix it

1. Wait a while and resume: pick the download and resume it after 15–30
   minutes. Saved progress is kept.
2. Try off-peak hours (night or early morning site time) for busy
   free file hosts.
3. Check whether the site loads in your browser. If the whole site is
   down, only waiting helps.
4. Don't hammer retry every minute — that keeps you rate-limited
   longer.

This is **not** an expired link (see [link-expired](link-expired.md)):
a busy server recovers, so patience and a resume is the whole fix.

## Still stuck?

If one site reports busy for days while everything else downloads,
mention the site in an issue at
<https://github.com/yourbossdonpely/ISDM/issues> with the log from the
`logs` folder in your ISDM data folder (Windows:
`%LOCALAPPDATA%\isdm-app`, macOS:
`~/Library/Application Support/isdm-app`, Linux:
`~/.local/share/isdm-app`).
