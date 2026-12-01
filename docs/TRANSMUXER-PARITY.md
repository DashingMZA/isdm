# Transmuxer ↔ ffmpeg parity: the decision table

ISDM's built-in transmuxer (`TransmuxingMuxer`) writes HLS/DASH pieces into one
playable MP4 without re-encoding. `Use ffmpeg for muxing` in Settings does the
same job through ffmpeg. The two must produce files that behave the same in every
player, so `source/tools/ffparity/` compares them **decision by decision** rather
than by decoding with ffmpeg (ffmpeg's decoder silently skips frames it cannot
read and reconfigures from in-band parameter sets, hiding exactly the green-frame
bugs users see on other players).

This file is the reference the harness points at: each entry in
`source/tools/ffparity/allow.json` names a row here. The harness README covers how
to run it (`source/tools/ffparity/README.md`).

## Where the streams come from

Both muxers write the same downloaded segments; only the demuxing differs:

- **ffmpeg reference `concatf`** — what the app runs with ffmpeg muxing
  (`FFmpegMuxer.command`): `-i concatf:<list>`, i.e. one demuxer and one parser
  across segment boundaries.
- **ffmpeg reference `concat`** (default, "what users run by hand") —
  `-f concat -safe 0 -i <list>`: each segment opened on its own, parsers
  restarting per file, timing drifting per segment by probed duration.
- **ISDM's muxer** — reads every segment as its own input and places samples on
  one movie timeline, applying edit lists and the discontinuity rules itself.

`concat` timing drift is allowed with a reason in `allow.json`; it is a property
of the reference, not of the app.

## The decisions

| Area | Decision |
|---|---|
| Track set | One video + one audio track per rendition; extra audio renditions stay separate tracks. |
| Sample entry | Keep the source entry (`avc1`/`hvc1`/`mp4a`/…); never upconvert to a "nicer" one. |
| Decoder config | Copy `avcC`/`hvcC`/`esds`/`dac3`/`dec3`/`dOps` from the source; only rewrite when the parameter sets change mid-stream (a new `avcC`). |
| Parameter sets | SPS/PPS/VPS changes start a new sample entry rather than corrupting the running one. |
| Access unit delimiters / filler | Dropped. ffmpeg keeps them; they change nothing for decoders, and dropping them keeps sample hashes stable across muxers. |
| Keyframe flags | Taken from the source (`stss`), never re-derived. |
| Discontinuities | `#EXT-X-DISCONTINUITY` starts a new section: A/V offset is re-derived there, and each section is placed after the previous one's end. |
| A/V offset | Measured per section from the source timestamps; tolerance 25 ms (`SYNC_TOLERANCE`). |
| Time origin | A single constant shift for the whole file is not a difference (edit lists absorb it). |
| `moov` placement | At the front (`faststart`): the file must play while it is still being written. |
| Overlapping samples | Never emitted: ffmpeg's own `concat` output can place frames on top of each other; ISDM's must not. |
| Frames ffmpeg would drop | Not silently dropped: a sample that cannot be muxed is reported, because a dropped frame is exactly the visible bug this harness exists to catch. |

## Verdicts

- `PASS` — no difference outside the allow list.
- `WARN` — only `"status": "open"` entries matched: a decision still to be taken.
- `FAIL` — an unexplained difference.
- `NOREF` — ffmpeg could not write an MP4 for the case, so there is nothing to
  compare against.
- `ERROR` — the harness itself failed on the case.

Adding a deliberate difference means adding a row to the table above **and** an
entry with `"status": "deliberate"` and its `reason` to `allow.json`. An `open`
entry is a question, not a decision.
