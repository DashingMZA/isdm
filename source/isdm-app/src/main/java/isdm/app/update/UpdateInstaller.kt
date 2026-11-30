package isdm.app.update

import isdm.app.AppContext
import isdm.app.utils.AppExit
import isdm.core.network.http.impl.HttpClientImpl
import isdm.core.util.Logger
import java.io.File

/**
 * In-app updates: pick this machine's installer from a release's assets, download it
 * with progress, then install and restart — no browser involved. When no asset matches
 * (Flatpak installs, unknown distro or architecture) the caller falls back to opening
 * the download page instead.
 *
 * Only failures before the installer launches are recoverable: once it runs, the app
 * exits and the installer owns the outcome, like every other updater.
 */
object UpdateInstaller {

    enum class OsKind { WINDOWS, MACOS, LINUX, OTHER }
    enum class LinuxFlavor { DEB, RPM, ARCH, UNKNOWN }

    fun detectOs(osName: String = System.getProperty("os.name", "")): OsKind = when {
        osName.startsWith("Windows", ignoreCase = true) -> OsKind.WINDOWS
        osName.startsWith("Mac", ignoreCase = true) -> OsKind.MACOS
        osName.startsWith("Linux", ignoreCase = true) -> OsKind.LINUX
        else -> OsKind.OTHER
    }

    /** Normalized to `x64`/`arm64`; anything else passes through and only matches unmarked files. */
    fun detectArch(osArch: String = System.getProperty("os.arch", "")): String = when (osArch.lowercase()) {
        "amd64", "x86_64", "x64" -> "x64"
        "aarch64", "arm64" -> "arm64"
        else -> osArch.lowercase()
    }

    fun detectLinuxFlavor(): LinuxFlavor = when {
        File("/.flatpak-info").exists() -> LinuxFlavor.UNKNOWN
        File("/usr/bin/dpkg").exists() || File("/bin/dpkg").exists() -> LinuxFlavor.DEB
        File("/usr/bin/rpm").exists() || File("/bin/rpm").exists() -> LinuxFlavor.RPM
        File("/usr/bin/pacman").exists() -> LinuxFlavor.ARCH
        else -> LinuxFlavor.UNKNOWN
    }

    /**
     * The release asset to install: an (asset file name, download URL) pair, or null when
     * nothing fits this machine. Pure in [names]; the environment defaults make the UI call
     * site trivial and the tests pass explicit values.
     */
    fun selectAsset(
        names: List<Pair<String, String>>,
        os: OsKind = detectOs(),
        arch: String = detectArch(),
        linuxFlavor: LinuxFlavor = detectLinuxFlavor(),
    ): Pair<String, String>? {
        fun archRank(name: String): Int? {
            val lower = name.lowercase()
            val isX64 = listOf("x64", "amd64", "x86_64").any { lower.contains(it) }
            val isArm64 = listOf("arm64", "aarch64").any { lower.contains(it) }
            return when {
                !isX64 && !isArm64 -> 1 // unmarked: fits any CPU
                arch == "x64" && isX64 && !isArm64 -> 0
                arch == "arm64" && isArm64 && !isX64 -> 0
                else -> null // wrong CPU, never pick
            }
        }
        fun best(candidates: List<Pair<String, String>>): Pair<String, String>? =
            candidates.mapNotNull { c -> archRank(c.first)?.let { it to c } }
                .minByOrNull { it.first }?.second

        return when (os) {
            OsKind.WINDOWS ->
                best(names.filter { it.first.endsWith(".msi", ignoreCase = true) })
                    ?: best(names.filter { it.first.endsWith(".exe", ignoreCase = true) })
            OsKind.MACOS ->
                best(names.filter { it.first.endsWith(".dmg", ignoreCase = true) })
            OsKind.LINUX -> when (linuxFlavor) {
                LinuxFlavor.DEB -> best(names.filter { it.first.endsWith(".deb", ignoreCase = true) })
                LinuxFlavor.RPM -> best(names.filter { it.first.endsWith(".rpm", ignoreCase = true) })
                LinuxFlavor.ARCH -> best(names.filter { it.first.endsWith(".pkg.tar.zst", ignoreCase = true) })
                LinuxFlavor.UNKNOWN -> null
            }
            OsKind.OTHER -> null
        }
    }

    /**
     * Downloads [url] to a temp file, blocking; [onProgress] gets (downloaded, total-or-null)
     * from this thread. Proxy-aware like the update check. Null on any failure.
     */
    fun downloadInstaller(
        url: String,
        fileName: String,
        onProgress: (downloaded: Long, total: Long?) -> Unit,
    ): File? {
        val config = AppContext.config
        val client = HttpClientImpl(
            1, config.toProxy(), readTimeoutSeconds = 30,
            proxyUser = config.proxyUser, proxyPassword = config.proxyPass,
        )
        try {
            val dir = File(System.getProperty("java.io.tmpdir"), "isdm-update").apply { mkdirs() }
            val dest = File(dir, fileName)
            client.getResponse(url, mapOf("User-Agent" to listOf("ISDM-Updater")), null, null)
                .getOrThrow().use { response ->
                    if (response.statusCode !in 200..299) {
                        Logger.info("UPDATE", "Installer download HTTP ${response.statusCode}")
                        return null
                    }
                    val total = response.contentLength?.takeIf { it > 0 }
                    var downloaded = 0L
                    var lastReport = 0L
                    response.inputStream.use { input ->
                        dest.outputStream().use { output ->
                            val buf = ByteArray(64 * 1024)
                            while (true) {
                                val n = input.read(buf)
                                if (n < 0) break
                                output.write(buf, 0, n)
                                downloaded += n
                                val now = System.currentTimeMillis()
                                if (now - lastReport >= 250) {
                                    lastReport = now
                                    onProgress(downloaded, total)
                                }
                            }
                        }
                    }
                    onProgress(downloaded, total)
                    if (total != null && dest.length() != total) {
                        Logger.info("UPDATE", "Installer download short: ${dest.length()} of $total bytes")
                        dest.delete()
                        return null
                    }
                    return dest
                }
        } catch (e: Exception) {
            Logger.error("UPDATE", "Installer download failed", e)
            return null
        } finally {
            client.close()
        }
    }

    /**
     * Installs [installer] and restarts into it: launches the platform installer detached
     * and exits this process. Returns false without exiting when anything fails.
     */
    fun installAndRestart(installer: File): Boolean {
        return runCatching {
            when (detectOs()) {
                OsKind.WINDOWS -> {
                    // Passive MSI: progress bar, no prompts except UAC for a per-machine install.
                    ProcessBuilder("msiexec.exe", "/i", installer.absolutePath, "/passive", "REBOOT=ReallySuppress")
                        .start()
                    AppExit.exit()
                    true
                }
                OsKind.MACOS -> installMacAndRestart(installer)
                OsKind.LINUX -> installLinuxAndRestart(installer)
                OsKind.OTHER -> false
            }
        }.getOrElse {
            Logger.error("UPDATE", "Install-and-restart failed", it)
            false
        }
    }

    private fun runCommand(vararg args: String): Boolean = runCatching {
        ProcessBuilder(*args).inheritIO().start().waitFor() == 0
    }.getOrDefault(false)

    /**
     * Mounts the DMG, replaces the running bundle and reopens it. Refuses when not running
     * from an installed bundle (a dev launch from a jar has nowhere to install to).
     */
    private fun installMacAndRestart(dmg: File): Boolean {
        val command = ProcessHandle.current().info().command().orElse(null) ?: return false
        val bundle = Regex("^(.*\\.app)/").find(command)?.groupValues?.get(1) ?: return false
        val mount = File(System.getProperty("java.io.tmpdir"), "isdm-update-mnt").apply { mkdirs() }
        try {
            if (!runCommand("hdiutil", "attach", "-nobrowse", "-mountpoint", mount.absolutePath, dmg.absolutePath)) {
                return false
            }
            try {
                val staged = mount.listFiles()?.firstOrNull { it.extension == "app" && it.isDirectory }
                    ?: return false
                val target = File("/Applications", staged.name)
                val writable = runCatching {
                    (if (target.exists()) target else File("/Applications")).canWrite()
                }.getOrDefault(false)
                val copied = if (writable) {
                    runCommand("ditto", staged.absolutePath, "$bundle-ditto-tmp") &&
                            runCommand("rm", "-rf", bundle) &&
                            runCommand("ditto", "$bundle-ditto-tmp", bundle)
                } else {
                    runCommand(
                        "osascript", "-e",
                        "do shell script \"ditto '${staged.absolutePath}' '$bundle'\" " +
                            "with administrator privileges with prompt \"ISDM needs permission to update itself.\""
                    )
                }
                if (!copied) return false
            } finally {
                runCommand("hdiutil", "detach", mount.absolutePath)
            }
            ProcessBuilder("open", bundle).start()
            AppExit.exit()
            return true
        } catch (e: Exception) {
            Logger.error("UPDATE", "macOS update failed", e)
            return false
        }
    }

    private fun installLinuxAndRestart(installer: File): Boolean {
        val name = installer.name.lowercase()
        val installed = when {
            name.endsWith(".deb") -> runCommand("pkexec", "dpkg", "-i", installer.absolutePath)
            name.endsWith(".rpm") -> runCommand("pkexec", "rpm", "-Uvh", installer.absolutePath)
            name.endsWith(".pkg.tar.zst") -> runCommand("pkexec", "pacman", "-U", "--noconfirm", installer.absolutePath)
            else -> false
        }
        if (!installed) return false
        runCatching { ProcessBuilder("isdm-app").start() }
        AppExit.exit()
        return true
    }
}
