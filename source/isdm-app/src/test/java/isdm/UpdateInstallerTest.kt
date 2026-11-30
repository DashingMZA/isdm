package isdm

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import isdm.app.update.UpdateInstaller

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
}
