# Unable to save the file

> You see this as: "Unable to save the file."

## What happened

The download itself finished, but ISDM could not write or move the
finished file into your destination folder. Your data is safe in the
temporary file — nothing downloaded is lost.

This differs from [disk-error](disk-error.md): that one is about space
running out mid-download; this one is about the final save step.

## Common causes

- Another program has the destination file open (video player, editor).
- The destination folder's permissions deny writing.
- The path is too long (classic Windows 260-character limit) or the
  name has characters the drive forbids.
- Antivirus quarantined the finished file during its scan.
- The destination drive disconnected.

## How to fix it

1. Close any program that might hold the file, then retry the save.
2. Check your antivirus quarantine: if the file is there, restore it or
   add an exception, then retry.
3. Shorten a very long path or file name, and remove characters like
   `? * : < > |` if the site put them in the title.
4. Reconnect the destination drive, or move the download folder
   (**Settings → General**) somewhere writable and retry.
5. Retry the save — ISDM still has the complete temporary file.

## Still stuck?

Attach the log from the `logs` folder in your ISDM data folder
(Windows: `%LOCALAPPDATA%\isdm-app`, macOS:
`~/Library/Application Support/isdm-app`, Linux:
`~/.local/share/isdm-app`) to an issue at
<https://github.com/yourbossdonpely/ISDM/issues> and say where you were
saving to.
