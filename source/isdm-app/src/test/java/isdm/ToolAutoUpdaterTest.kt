package isdm

import isdm.app.ytdlp.ToolAutoUpdater
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

/** The background yt-dlp updater: when it may run, and that it touches nothing unmanaged. */
class ToolAutoUpdaterTest {

    @Test
    fun dueWhenNoStampExists(@TempDir dir: File) {
        assertTrue(ToolAutoUpdater.isDue(dir, now = 1_000_000L), "a fresh tools folder is due")
    }

    @Test
    fun dueOnlyAfterADay(@TempDir dir: File) {
        val now = 1_000_000_000L
        File(dir, ".auto-update").writeText(now.toString())
        assertFalse(ToolAutoUpdater.isDue(dir, now = now + 1_000L), "just checked")
        assertFalse(
            ToolAutoUpdater.isDue(dir, now = now + 23L * 60 * 60 * 1000),
            "still inside the day",
        )
        assertTrue(
            ToolAutoUpdater.isDue(dir, now = now + 24L * 60 * 60 * 1000),
            "a day later it may check again",
        )
    }

    @Test
    fun garbageStampCountsAsDue(@TempDir dir: File) {
        File(dir, ".auto-update").writeText("not a number")
        assertTrue(ToolAutoUpdater.isDue(dir, now = 5L), "an unreadable stamp is no throttle at all")
    }

    @Test
    fun nothingInstalledMeansNoNetworkAndNoStamp(@TempDir dir: File) {
        val updated = ToolAutoUpdater.run(dir, now = 1234L) {
            error("no HTTP client should be built when no tool is installed")
        }
        assertEquals(emptyList<String>(), updated.map { it.id }, "nothing to update")
        assertFalse(File(dir, ".auto-update").exists(), "an empty run writes no stamp")
    }
}
