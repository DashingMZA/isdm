# Security policy

## Reporting a vulnerability

Please **do not** open a public issue for a suspected vulnerability.
Report it privately by opening a GitHub security advisory on this
repository, or emailing the maintainer address in `SUPPORT.md`.

Include: affected version, steps to reproduce, and the impact you believe
it has. You will get an acknowledgement within 3 business days.

## What we support

Only the latest published release receives security fixes. Older releases
are unsupported — upgrade to the latest installer before reporting.

## Scope notes

ISDM is a local-only desktop app: no accounts, no analytics, no cloud
uploads. The browser extensions talk to the app over `127.0.0.1` only.
Any path that lets a web page reach the local server, execute code, or
escape the download directory is in scope. Bugs that require local
administrator access are out of scope.
