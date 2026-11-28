package isdm

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import isdm.app.ui.screens.downloadErrorHelpUrl
import isdm.core.downloaders.DownloadError

/** The "How to fix this" link on a failed download points at one help page per error. */
class DownloadErrorHelpUrlTest {
    @Test
    fun everyFailureHasItsOwnPage() {
        val failures = DownloadError.entries.filter { it != DownloadError.Cancelled }
        val urls = failures.map { downloadErrorHelpUrl(it) }
        urls.forEachIndexed { i, url ->
            assertTrue(
                url != null && url.matches(Regex("https://github\\.com/yourbossdonpely/ISDM/blob/main/docs/help/errors/[a-z-]+\\.md")),
                "unexpected help URL for ${failures[i]}: $url"
            )
        }
        assertEquals(urls.size, urls.toSet().size, "two errors share a help page")
    }

    @Test
    fun cancelledHasNoLink() {
        assertNull(downloadErrorHelpUrl(DownloadError.Cancelled), "a user cancel needs no fix")
    }

    @Test
    fun linkExpiredSlug() {
        assertEquals(
            "https://github.com/yourbossdonpely/ISDM/blob/main/docs/help/errors/link-expired.md",
            downloadErrorHelpUrl(DownloadError.LinkExpired),
            "slug must match the help page"
        )
    }
}
