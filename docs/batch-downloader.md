# Batch downloads

One *batch* is many links shown as a single download: the app saves each link
as its own file inside one folder, and the list shows one row with an overall
progress bar. Cited from `Models.kt` (`DownloadType.BATCH`).

## What a batch is

- `BatchDownloadTaskInfo` (`Models.kt`) carries the folder (the batch's parent),
  the batch `name` (the folder created inside it), `maxPiece` — how many files
  download at once — an optional origin/headers/cookies pair, the item list, and
  an optional `tempDir`.
- `batchFolder` is `<folder>/<name>`; files are written straight into it, so a
  finished batch is a ready folder, not an archive to unpack.
- Each item (`BatchItem`) has a URL and a suggested name. The server's
  `Content-Disposition` may replace that name unless the item is marked
  `nameFromPage` (bulk image/video pickers set it, so a page's title wins over a
  generic `download.bin`).

## How it downloads

`BatchDownloaderTask` (`isdm-core/.../web/batch/`) runs one `BatchFileRetriever`
per item, at most `maxPiece` at a time:

1. Every file goes to a part file named `.<index>.xdm-part` inside the batch
   folder, so a half-written file never looks finished to the user or to
   `autorename`.
2. When a file completes, the part file is renamed to its real name at once —
   files appear as they arrive, not all at the end.
3. A file that fails does **not** stop the batch: the batch finishes with
   `failedFiles` counted (`DbRecord.failedFiles`), which changes the row icon.
   Only a write failure in the folder stops the whole batch.
4. Names are claimed in a lower-cased set for the life of the batch, so two
   items with the same name cannot overwrite each other.
5. Retries use the shared `RetryPolicy`: a stalled batch counts as stalled only
   when *no* item has received data, not when one item is slow.
6. Items that need a merge (video+audio) download their tracks into
   `<tempDir>/batch-<id>/`, are merged by the app's own transmuxer, and the
   merged file is then renamed into the batch folder like any other.

## Resume

`BatchStateSaver` writes `<id>.state`:

- it holds each item's index, part size and state — never URLs or cookies
  (those stay in the write-once task info file);
- a file that was mid-download comes back as *ready*, so a resume retries every
  unfinished file instead of trusting a byte count it cannot verify;
- the recorded `batchFolder` is written once, when the batch first starts, and
  never recomputed — so renaming the parent folder later does not split a
  resumed batch.

## UI notes

- `ProgressTracker` treats a batch's items as equal *slots*, not bytes: the row's
  bar moves per finished file, so one huge file does not freeze the display.
- A batch with failures still counts as finished (`RecordStatus.FINISHED`); the
  failed count is what the row shows.
- The "download all" menu on a page and the bulk picker both create one batch,
  which is why they share this path.
