# Network error

> You see this as: "Network error."

## What happened

ISDM could not reach the server at all. The connection failed before any
data moved — this is different from
[server-busy](server-busy.md), where the server answers but refuses.

## Common causes

- Your internet connection dropped (Wi-Fi, mobile hotspot, router).
- A VPN, firewall, or antivirus is blocking ISDM.
- The proxy settings in ISDM are wrong or outdated.
- The site itself is down.

## How to fix it

1. Open the link in your browser. If the browser can't load it either,
   the problem is your connection or the site — not ISDM.
2. If the browser works but ISDM fails, check **Settings → Proxy**:
   it must match your network (most home users need no proxy).
3. Allow ISDM through your firewall and antivirus. Re-run the download.
4. If you use a VPN, try with it disconnected: some VPN exits are
   blocked by file hosts.
5. Resume the download once the connection is back. Anything already
   saved on disk is kept.

## Still stuck?

Find your ISDM log in the `logs` folder inside the ISDM data folder
(Windows: `%LOCALAPPDATA%\isdm-app`, macOS:
`~/Library/Application Support/isdm-app`, Linux: `~/.local/share/isdm-app`)
and attach it to a new issue at
<https://github.com/yourbossdonpely/ISDM/issues> describing what you tried.
