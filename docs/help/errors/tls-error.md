# TLS connection error

> You see this as: "TLS connection error."

## What happened

ISDM refused the connection because the server's security certificate
could not be verified (wrong site name, expired, or signed by an
unknown authority). This check is what stops attackers impersonating
the site — ISDM will not download through a broken one.

## Common causes

- Your computer's date or time is wrong (the most common cause by far:
  certificates look expired to a clock set in the past).
- The site's certificate genuinely expired; the site must renew it.
- An antivirus "HTTPS scanning" feature or office proxy is
  intercepting the connection.

## How to fix it

1. Check your system date, time, and time zone, then retry.
2. Open the site in your browser: if the browser also warns, the
   problem is the site's certificate — wait for them to fix it.
3. If only ISDM complains and you're on an office network, ask your IT
   team whether traffic is intercepted; there may be a certificate to
   install.
4. As a test, pause your antivirus HTTPS/web scanning briefly and
   retry. If that fixes it, add an exception for ISDM rather than
   leaving scanning off.

Never work around this by downloading the same file from a shady
mirror — a TLS warning is doing its job.

## Still stuck?

Attach the log from the `logs` folder in your ISDM data folder
(Windows: `%LOCALAPPDATA%\isdm-app`, macOS:
`~/Library/Application Support/isdm-app`, Linux:
`~/.local/share/isdm-app`) to an issue at
<https://github.com/yourbossdonpely/ISDM/issues> with the site address.
