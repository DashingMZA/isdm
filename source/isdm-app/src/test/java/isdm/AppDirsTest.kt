package isdm

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledOnOs
import isdm.app.OS
import isdm.app.utils.AppDirs
import java.io.File

/** The per-OS state folder, and the overrides the recording scripts and XDG rely on. */
class AppDirsTest {

    private val home = File("/home/u").path

    private fun resolve(os: OS, override: String? = null, vararg env: Pair<String, String>) =
        AppDirs.resolve(os, override, home, mapOf(*env)::get)

    @Test
    fun windowsUsesLocalAppData() {
        assertEquals(
            File("""C:\Users\u\AppData\Local""", "isdm-app"),
            resolve(OS.Windows, null, "LOCALAPPDATA" to """C:\Users\u\AppData\Local""", "APPDATA" to "roaming"),
        )
    }

    @Test
    fun windowsFallsBackToAppDataThenHome() {
        assertEquals(File("roaming", "isdm-app"), resolve(OS.Windows, null, "APPDATA" to "roaming"))
        assertEquals(File(home, "isdm-app"), resolve(OS.Windows))
    }

    @Test
    fun macUsesApplicationSupport() {
        assertEquals(File(home, "Library/Application Support/isdm-app"), resolve(OS.MacOS))
    }

    // The XDG folders are absolute POSIX paths ("/data/u"); Windows has no path like that (a rooted
    // path there is drive-relative, not absolute), so these runs only mean something on a POSIX host.
    @EnabledOnOs(org.junit.jupiter.api.condition.OS.LINUX, org.junit.jupiter.api.condition.OS.MAC)
    @Test
    fun linuxUsesXdgDataHome() {
        assertEquals(File(home, ".local/share/isdm-app"), resolve(OS.Linux))
        assertEquals(File("/data/u", "isdm-app"), resolve(OS.Linux, null, "XDG_DATA_HOME" to "/data/u"))
        assertEquals(
            File(home, ".local/share/isdm-app"), resolve(OS.Linux, null, "XDG_DATA_HOME" to "rel/dir"),
            "a relative XDG_DATA_HOME is invalid and ignored"
        )
    }

    @Test
    fun propertyOverridesEveryOs() {
        OS.entries.forEach {
            assertEquals(File("/tmp/rec/isdm-app").absoluteFile, resolve(it, "/tmp/rec/isdm-app", "LOCALAPPDATA" to "x"), "$it")
        }
        assertEquals(File(home, ".local/share/isdm-app"), resolve(OS.Linux, " "), "a blank override is ignored")
    }
}
