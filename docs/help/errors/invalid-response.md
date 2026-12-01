# Server sent an invalid response

> You see this as: "Server sent invalid response."

## What happened

The server answered, but its reply was something ISDM cannot download:
an HTML error page instead of the file, garbled headers, or a reply that
contradicts itself. Hotlink protection (the site only serves visitors who
came from its own pages) usually looks like this.

## Common causes

- The URL needs cookies or headers only the browser has.
- The site returned a captcha, login, or "forbidden" page.
- A CDN node glitched and sent a broken reply.

## How to fix it

1. Paste the URL into your browser and see what loads. A login wall,
   captcha, or error page tells you what ISDM received.
2. Send the download to ISDM again from the browser with the
   **ISDM Integration Module** extension: it hands ISDM the exact
   request the browser made (headers and cookies included), which is
   what protected sites need.
3. If you pasted the link by hand, copy it fresh from the site — old
   copied links often miss a token.
4. Try once more after a few minutes; CDN glitches usually clear fast.

## Still stuck?

Note the site and what the browser shows for the URL, grab the log from
the `logs` folder in your ISDM data folder (Windows:
`%LOCALAPPDATA%\isdm-app`, macOS:
`~/Library/Application Support/isdm-app`, Linux: `~/.local/share/isdm-app`),
and open an issue at <https://github.com/yourbossdonpely/ISDM/issues>.
