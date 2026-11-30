package isdm

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import isdm.app.update.AppVersionConfig
import isdm.app.update.UpdateChecker

class UpdateCheckFlowTest {
    private val config = AppVersionConfig(
        currentVersion = "9.0.12",
        updateCheckUrl = "https://example.invalid/releases",
        downloadUrl = "https://example.invalid/download"
    )

    private fun releasesJson(vararg releases: String) = "[${releases.joinToString(",")}]"

    private fun release(tag: String, draft: Boolean = false, prerelease: Boolean = false) = """
        {"tag_name": "$tag", "prerelease": $prerelease, "draft": $draft, "assets": [
            {"name": "ISDM-9.0.12.msi", "browser_download_url": "https://example.invalid/ISDM.msi", "size": 1},
            {"name": "isdm-app-9.0.12-arm64.dmg", "browser_download_url": "https://example.invalid/ISDM.dmg", "size": 1},
            {"name": "ISDM-9.0.12.amd64.deb", "browser_download_url": "https://example.invalid/ISDM.deb", "size": 1},
            {"name": "SHA256SUMS.txt", "browser_download_url": "https://example.invalid/SHA256SUMS.txt", "size": 1}
        ]}
    """.trimIndent()

    @Test
    fun newerReleaseYieldsInstallerForThisMachine() {
        val info = UpdateChecker.checkWithConfig(config) { releasesJson(release("v9.1.0-isdm")) }
            ?: throw AssertionError("expected an update to 9.1.0")
        assertEquals("9.1.0-isdm", info.latestVersion, "version")
        // Asset picking itself is covered per-OS in UpdateInstallerTest; here any pick must be ours.
        assertTrue(info.assetUrl == null || info.assetUrl.startsWith("https://example.invalid/ISDM"),
            "installer picked: ${info.assetUrl}")
        assertEquals("https://example.invalid/SHA256SUMS.txt", info.checksumsUrl, "checksums found")
        assertTrue(info.isPreRelease, "tag suffix marks pre-releases")
    }

    @Test
    fun olderReleasesAndDraftsYieldNothing() {
        assertNull(
            UpdateChecker.checkWithConfig(config) { releasesJson(release("v9.0.12"), release("v0.4.0-isdm")) },
            "nothing newer"
        )
        assertNull(
            UpdateChecker.checkWithConfig(config) { releasesJson(release("v9.2.0-isdm", draft = true)) },
            "drafts skipped"
        )
        assertNull(UpdateChecker.checkWithConfig(config) { null }, "network failure is silent")
    }
}
