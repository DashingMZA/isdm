# The download link has expired

> You see this as: "The download link has expired."

## What happened

Part of the file downloaded fine, then the server started refusing the
link (usually a 403 or 410 status). Many sites sign each download URL
and the signature runs out after minutes. Your progress is safe: a fresh
link resumes from where it stopped.

This is **not** a busy server (see [server-busy](server-busy.md)):
a busy server says "come back later", an expired link says "never".

## How to fix it

1. Right-click the failed download and choose **Refresh link**. ISDM
   asks the site for a fresh URL and resumes from your saved bytes.
2. If ISDM captured the page you came from (its "source link"), the
   refresh goes back to that page by itself — you do nothing extra.
3. If there is no source link, open the site's download page again in
   your browser and send the file to ISDM with the
   **ISDM Integration Module** extension, then resume.
4. Don't delete the half-finished entry: deleting it throws away the
   bytes already on disk.

If links from a site die within seconds, start the download right after
adding it, and keep the browser tab logged in until it completes.

## Still stuck?

Attach the log from the `logs` folder in your ISDM data folder
(Windows: `%LOCALAPPDATA%\isdm-app`, macOS:
`~/Library/Application Support/isdm-app`, Linux:
`~/.local/share/isdm-app`) to an issue at
<https://github.com/yourbossdonpely/ISDM/issues> and name the site.
