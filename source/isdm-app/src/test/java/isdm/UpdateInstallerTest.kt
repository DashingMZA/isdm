package isdm

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import isdm.app.update.UpdateInstaller
import java.nio.file.Path
import java.security.MessageDigest

class UpdateInstallerTest {
    private fun asset(name: String) = name to "https://example.invalid/$name"

    private val matrix = listOf(
        asset("ISDM-9.0.12-x64.msi"),
        asset("ISDM-9.0.12-arm64.msi"),
        asset("isdm-app-9.0.12-arm64.dmg"),
        asset("ISDM-9.0.12.amd64.deb"),
        asset("ISDM-9.0.12.x86_64.rpm"),
        asset("ISDM-9.0.12-arm64.pkg.tar.zst"),
        asset("isdm-app.jar"),
    )

    @Test
    fun windowsPicksMsiForItsCpu() {
        assertEquals(
            "ISDM-9.0.12-x64.msi",
            UpdateInstaller.selectAsset(matrix, UpdateInstaller.OsKind.WINDOWS, "x64")?.first,
            "x64 msi"
        )
        assertEquals(
            "ISDM-9.0.12-arm64.msi",
            UpdateInstaller.selectAsset(matrix, UpdateInstaller.OsKind.WINDOWS, "arm64")?.first,
            "arm64 msi"
        )
    }

    @Test
    fun macPicksDmgForItsCpu() {
        assertEquals(
            "isdm-app-9.0.12-arm64.dmg",
            UpdateInstaller.selectAsset(matrix, UpdateInstaller.OsKind.MACOS, "arm64")?.first,
            "arm64 dmg"
        )
        assertNull(
            UpdateInstaller.selectAsset(matrix, UpdateInstaller.OsKind.MACOS, "x64"),
            "no Intel dmg, never the arm64 one"
        )
    }

    @Test
    fun linuxPicksByPackageFlavor() {
        assertEquals(
            "ISDM-9.0.12.amd64.deb",
            UpdateInstaller.selectAsset(
                matrix, UpdateInstaller.OsKind.LINUX, "x64", UpdateInstaller.LinuxFlavor.DEB
            )?.first,
            "deb"
        )
        assertEquals(
            "ISDM-9.0.12.x86_64.rpm",
            UpdateInstaller.selectAsset(
                matrix, UpdateInstaller.OsKind.LINUX, "x64", UpdateInstaller.LinuxFlavor.RPM
            )?.first,
            "rpm"
        )
        assertNull(
            UpdateInstaller.selectAsset(
                matrix, UpdateInstaller.OsKind.LINUX, "x64", UpdateInstaller.LinuxFlavor.UNKNOWN
            ),
            "unknown flavor falls back to the download page"
        )
    }

    @Test
    fun unmarkedFilesFitAnyCpuButWrongCpuNeverMatches() {
        val files = listOf(asset("ISDM-9.0.12.msi"))
        assertEquals(
            "ISDM-9.0.12.msi",
            UpdateInstaller.selectAsset(files, UpdateInstaller.OsKind.WINDOWS, "arm64")?.first,
            "unmarked fits"
        )
        assertNull(
            UpdateInstaller.selectAsset(
                listOf(asset("ISDM-9.0.12-arm64.msi")),
                UpdateInstaller.OsKind.WINDOWS, "x64"
            ),
            "wrong cpu never matches"
        )
    }

    @Test
    fun emptyOrForeignListsMatchNothing() {
        assertNull(UpdateInstaller.selectAsset(emptyList()), "no assets")
        assertNull(
            UpdateInstaller.selectAsset(
                listOf(asset("isdm-app.jar")),
                UpdateInstaller.OsKind.WINDOWS, "x64"
            ),
            "jar is not installable"
        )
        assertNull(
            UpdateInstaller.selectAsset(matrix, UpdateInstaller.OsKind.OTHER, "x64"),
            "unknown OS"
        )
    }

    @Test
    fun parsesSha256SumsLeniently() {
        val text = """
            # generated at release time
            ee5cb19e8e696038de5d82cb1f8ea7cbabf641b3f52ce65e7c8e98bff9f66263  isdm-app.jar

            2181FB3CA607CD55AEA69E01E97827DA7F3C7F1E5DF18659026BDDF486FA7768 *isdm-app-9.0.12-arm64.dmg
            not-a-hash  broken.bin
        """.trimIndent()
        val map = UpdateInstaller.parseSha256Sums(text)
        assertEquals(2, map.size, "valid entries only")
        assertEquals(
            "ee5cb19e8e696038de5d82cb1f8ea7cbabf641b3f52ce65e7c8e98bff9f66263",
            map["isdm-app.jar"], "plain entry"
        )
        assertEquals(
            "2181fb3ca607cd55aea69e01e97827da7f3c7f1e5df18659026bddf486fa7768",
            map["isdm-app-9.0.12-arm64.dmg"], "star marker stripped, hex lowercased"
        )
    }

    @Test
    fun verifiesFileChecksum(@TempDir dir: Path) {
        val bytes = "isdm-checksum-fixture".toByteArray()
        val file = dir.resolve("payload.bin").toFile().apply { writeBytes(bytes) }
        val expected = MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }
        assertTrue(UpdateInstaller.verifyChecksum(file, expected), "matching content verifies")
        assertTrue(UpdateInstaller.verifyChecksum(file, expected.uppercase()), "hex case-insensitive")
        assertTrue(!UpdateInstaller.verifyChecksum(file, "0".repeat(64)), "wrong hash fails")
        assertTrue(!UpdateInstaller.verifyChecksum(dir.resolve("missing.bin").toFile(), expected), "missing file fails")
    }
}
