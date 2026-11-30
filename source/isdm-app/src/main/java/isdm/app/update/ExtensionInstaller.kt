package isdm.app.update

import isdm.app.AppContext
import isdm.app.utils.Browser
import java.io.File
import java.util.zip.ZipFile

/**
 * One-click browser-extension installs: download the matching build from the release,
 * unpack it under the config dir (where it survives updates), and hand the caller the
 * folder to point the browser at. No browser on earth lets an app install silently,
 * so the UI still walks the user through its two clicks; this does everything before.
 */
object ExtensionInstaller {

    /** The add-ons page to open in [browser] after the files land. */
    fun extensionsPage(browser: Browser): String = when (browser) {
        Browser.FIREFOX -> "about:addons"
        Browser.EDGE -> "edge://extensions"
        Browser.BRAVE -> "brave://extensions"
        else -> "chrome://extensions"
    }

    /** Permanent home of the unpacked [firefoxBased] build. Null when it cannot be made. */
    fun installDir(firefoxBased: Boolean): File? = runCatching {
        File(AppContext.configDir, "extensions/" + if (firefoxBased) "firefox" else "chrome")
            .apply { mkdirs() }.takeIf { it.isDirectory }
    }.getOrNull()

    /**
     * Downloads [downloadUrl] and unpacks it into this browser family's folder, replacing
     * any previous copy, so updates are just a re-run. Null on any failure. Blocking.
     */
    fun install(firefoxBased: Boolean, downloadUrl: String): File? {
        val dir = installDir(firefoxBased) ?: return null
        val fileName = downloadUrl.substringAfterLast('/').substringBefore('?')
            .takeIf { it.endsWith(".zip", ignoreCase = true) } ?: return null
        val zip = UpdateInstaller.downloadInstaller(downloadUrl, fileName, null) { _, _ -> } ?: return null
        return if (unpack(zip, dir)) dir else null
    }

    /**
     * Fresh-unpacks [zip] into [destDir] (only files we put there; Zip Slip entries fail
     * the whole unpack rather than writing outside it) and requires a manifest afterwards.
     */
    fun unpack(zip: File, destDir: File): Boolean = runCatching {
        if (destDir.exists() && !destDir.deleteRecursively()) return false
        if (!destDir.mkdirs()) return false
        val root = destDir.canonicalPath + File.separator
        ZipFile(zip).use { archive ->
            val entries = archive.entries().asSequence().toList()
            entries.forEach { entry ->
                val out = File(destDir, entry.name)
                if (!out.canonicalPath.startsWith(root)) return false
                if (entry.isDirectory) {
                    out.mkdirs()
                } else {
                    out.parentFile?.mkdirs()
                    archive.getInputStream(entry).use { input -> out.outputStream().use { input.copyTo(it) } }
                }
            }
        }
        File(destDir, "manifest.json").isFile
    }.getOrDefault(false)
}
