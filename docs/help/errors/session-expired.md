# Session expired

> You see this as: "Session expired."

## What happened

The website logged you out (or the visit expired) while ISDM was
downloading, so the server stopped answering ISDM's requests. Anything
already downloaded is still on your disk.

## Common causes

- You signed out of the site in your browser mid-download.
- The site ends idle sessions quickly (banks, course platforms, some
  file hosts).
- Your account password or subscription changed.

## How to fix it

1. Log back in to the site in your browser.
2. Send the file to ISDM again with the **ISDM Integration Module**
   extension so it carries your fresh login cookies.
3. Resume the existing download rather than starting over — ISDM
   continues from the bytes already saved.
4. For long downloads on strict sites, stay logged in until it finishes.

## Still stuck?

If logging in fresh still fails, the site may have changed how it
protects downloads. Attach the log from the `logs` folder in your ISDM
data folder (Windows: `%LOCALAPPDATA%\isdm-app`, macOS:
`~/Library/Application Support/isdm-app`, Linux:
`~/.local/share/isdm-app`) to an issue at
<https://github.com/yourbossdonpely/ISDM/issues>.
