# Manual GUI smoke pass (release day, ~15 min)

Automated tests are green, but only a human at the app catches first-launch,
theme, and persistence-class bugs. Run this before publishing any new tag.
Tick each line; note OS + installer file + app version in the release notes.

## Launch & first run

- [ ] Launch from the installed app (not `java -jar`): main window opens, no console errors.
- [ ] Settings → Browsers: extension install buttons work (Chrome/Firefox zips download and verify).
- [ ] Settings → About: version shows the release version.

## Downloads

- [ ] New HTTP download via URL dialog: starts, progresses, completes.
- [ ] Resume: pause + resume a large download; survives relaunch.
- [ ] Video download dialog: resolves a YouTube/Vimeo page, format list appears.
- [ ] Torrent window + tabs: magnet link added, starts downloading.
- [ ] Stream dialog tabs: HLS and DASH entries appear for a test page.
- [ ] Batch download: 3 URLs queued, all complete.

## UI & themes

- [ ] Light theme: gold UI renders, no gray leftovers.
- [ ] Dark theme: black-gold renders, text readable.
- [ ] System Monitor: processes, memory, performance pages each show their accent colors.
- [ ] Insights: totals, 14-day bars, donut, biggest files render with real data.

## Settings & persistence

- [ ] Change a setting, relaunch: setting persists.
- [ ] Categories/queues: add + filter works.
- [ ] Scheduler: set a time, verify it arms.
- [ ] Proxy/Auth: save and reload.

## Update path

- [ ] Help/Update check: reports "up to date" on the latest release.
- [ ] On a newer release: installer downloads, SHA256 verifies, installs, restarts.

Record the result in `guide/app-build.md` (date, OS, installer, pass/fail per section).
