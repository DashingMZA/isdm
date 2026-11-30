package isdm

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import isdm.app.update.ExtensionInstaller
import isdm.app.utils.Browser
import java.nio.file.Path
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ExtensionInstallerTest {
    @Test
    fun extensionsPagePerBrowser() {
        assertEquals("chrome://extensions", ExtensionInstaller.extensionsPage(Browser.CHROME))
        assertEquals("brave://extensions", ExtensionInstaller.extensionsPage(Browser.BRAVE))
        assertEquals("edge://extensions", ExtensionInstaller.extensionsPage(Browser.EDGE))
        assertEquals("about:addons", ExtensionInstaller.extensionsPage(Browser.FIREFOX))
    }

    private fun zipWith(t: Path, name: String, vararg entries: Pair<String, String>) {
        ZipOutputStream(t.resolve(name).toFile().outputStream()).use { zip ->
            entries.forEach { (entryName, content) ->
                zip.putNextEntry(ZipEntry(entryName))
                zip.write(content.toByteArray())
                zip.closeEntry()
            }
        }
    }

    @Test
    fun unpackLaysOutAndRequiresManifest(@TempDir t: Path) {
        zipWith(t, "ext.zip", "manifest.json" to "{}", "bg/worker.js" to "//")
        val dest = t.resolve("out").toFile()
        assertTrue(ExtensionInstaller.unpack(t.resolve("ext.zip").toFile(), dest), "valid zip unpacks")
        assertTrue(dest.resolve("manifest.json").isFile, "manifest lands")
        assertTrue(dest.resolve("bg/worker.js").isFile, "subfolders kept")
    }

    @Test
    fun unpackRejectsZipSlipAndManifestLess(@TempDir t: Path) {
        zipWith(t, "evil.zip", "../evil.txt" to "x", "manifest.json" to "{}")
        assertTrue(!ExtensionInstaller.unpack(t.resolve("evil.zip").toFile(), t.resolve("out1").toFile()), "slip fails")
        assertTrue(!t.resolve("evil.txt").toFile().exists(), "nothing escapes")
        zipWith(t, "nomanifest.zip", "bg.js" to "//")
        assertTrue(!ExtensionInstaller.unpack(t.resolve("nomanifest.zip").toFile(), t.resolve("out2").toFile()), "no manifest fails")
    }
}
