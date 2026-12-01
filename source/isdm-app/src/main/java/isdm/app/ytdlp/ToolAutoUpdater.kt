package isdm.app.ytdlp

import isdm.core.util.Logger
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Keeps ISDM's own yt-dlp (and deno) current in the background, so a site change does not leave
 * users on a stale extractor until they happen to open the Video download dialog.
 *
 * Only tools **already installed in ISDM's `tools` folder** are updated: a tool the user points at
 * with "Use my own…" or a system one on PATH is never touched ([ExternalTools.setCustomPath] is the
 * only writer of that choice). Nothing is installed for a user who never used Video download.
 *
 * Runs at most once every [INTERVAL_MS] (recorded in `tools/.auto-update`), on a daemon thread, and
 * stays silent on failure: this is a background nicety, not a download the user started. Every
 * replacement goes through [ToolInstaller.install], which checks GitHub's digest (and the release's
 * checksum file) and starts the new binary once before it is moved into place.
 */
object ToolAutoUpdater {
    private const val STAMP_FILE = ".auto-update"
    private const val INTERVAL_MS = 24L * 60 * 60 * 1000

    /** Set while a run is in flight, so a second trigger (a menu action, say) does nothing. */
    private val running = AtomicBoolean(false)

    /**
     * Starts the throttled check. [dir] and [now] are seams for the tests; the defaults are the app's
     * real tools folder and clock. [http] is closed by the caller when it passes its own.
     */
    fun startIfDue(
        dir: File = ExternalTools.toolsDir,
        now: Long = System.currentTimeMillis(),
        httpFactory: () -> ToolHttp = { OkToolHttp() },
    ) {
        if (isDue(dir, now) == false) return
        if (!running.compareAndSet(false, true)) return
        Thread({
            try {
                run(dir, now, httpFactory)
            } catch (e: Exception) {
                Logger.info("ytdlp", "Background tool update failed: $e")
            } finally {
                running.set(false)
            }
        }, "tool-auto-update").apply { isDaemon = true }.start()
    }

    /** True when the stamp is missing, unreadable or older than [INTERVAL_MS]. */
    fun isDue(dir: File = ExternalTools.toolsDir, now: Long = System.currentTimeMillis()): Boolean {
        val stamp = File(dir, STAMP_FILE)
        if (!stamp.isFile) return true
        val last = runCatching { stamp.readText().trim().toLong() }.getOrNull() ?: return true
        return now - last >= INTERVAL_MS
    }

    /**
     * One pass: update every managed tool that has a newer release. Returns the tools updated.
     * Blocking; [ToolInstaller.install] takes its own write lock, so a running lookup is not
     * swapped out from under itself.
     */
    fun run(
        dir: File = ExternalTools.toolsDir,
        now: Long = System.currentTimeMillis(),
        httpFactory: () -> ToolHttp = { OkToolHttp() },
    ): List<ExternalTool> {
        val installed = ToolInstaller.installed(dir)
        if (installed.isEmpty()) return emptyList()
        val updated = ArrayList<ExternalTool>()
        val http = httpFactory()
        try {
            for (tool in installed.keys) {
                // A tool the user chose elsewhere is not ours to replace, even if it is in the folder.
                if (ExternalTools.customPath(tool).isNotBlank()) continue
                val release = runCatching { ToolInstaller.latest(tool, http) }.getOrElse {
                    Logger.info("ytdlp", "No release for ${tool.id}: ${it.message}")
                    continue
                }
                if (!ToolInstaller.isNewer(installed[tool], release)) continue
                val cancelled = AtomicBoolean(false)
                runCatching {
                    ToolInstaller.install(release, tool, http, cancelled, { _, _ -> }, dir)
                    updated.add(tool)
                    Logger.info("ytdlp", "Background update: ${tool.id} -> ${release.label}")
                }.onFailure { Logger.info("ytdlp", "Could not update ${tool.id}: ${it.message}") }
            }
        } finally {
            (http as? AutoCloseable)?.let { runCatching { it.close() } }
        }
        // Stamped even when nothing changed, so an up-to-date install asks GitHub once a day.
        runCatching { File(dir, STAMP_FILE).writeText(now.toString()) }
            .onFailure { Logger.info("ytdlp", "Could not write $STAMP_FILE: $it") }
        return updated
    }
}
