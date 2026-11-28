package isdm

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import isdm.app.utils.AppLauncher
import isdm.app.utils.AutoStart
import java.io.File
import java.nio.file.Files

/**
 * The launch command that goes into the login entry and the `isdm-app://` handler. Quoting is the
 * part that has to be right: these strings are handed to Explorer and to the desktop's exec
 * parser, and a Windows install path has spaces in it far more often than not.
 */
class AppLauncherTest {

    @Test
    fun tokensWithSpacesAreQuoted() {
        assertEquals(
            """"C:\Program Files\ISDM\isdm-app.exe" --minimized""",
            AppLauncher.commandLine(listOf("""C:\Program Files\ISDM\isdm-app.exe""", "--minimized"))
        )
    }

    @Test
    fun tokensWithoutSpacesAreLeftAlone() {
        assertEquals(
            "/opt/isdm-app/bin/isdm-app --minimized",
            AppLauncher.commandLine(listOf("/opt/isdm-app/bin/isdm-app", "--minimized"))
        )
    }

    @Test
    fun plainDesktopExecArgumentsAreLeftAlone() {
        assertEquals(
            "/opt/xdm/bin/isdm-app --minimized",
            AppLauncher.desktopExec(listOf("/opt/xdm/bin/isdm-app", "--minimized"))
        )
    }

    /**
     * The Desktop Entry spec quotes with `"`, escapes `"` `` ` `` `$` `\` inside the quotes, then
     * applies the string escape (every `\` doubled) and turns `%` into `%%`.
     */
    @Test
    fun desktopExecEscapesPerTheDesktopEntrySpec() {
        assertEquals(
            """"/home/a b/isdm-app" --minimized""",
            AppLauncher.desktopExec(listOf("/home/a b/isdm-app", "--minimized"))
        )
        assertEquals(
            """"/opt/\\${'$'}x\\"q\\`/isdm-app"""",
            AppLauncher.desktopExec(listOf("/opt/\$x\"q`/isdm-app"))
        )
        assertEquals(""""/opt/a\\\\b/isdm-app"""", AppLauncher.desktopExec(listOf("""/opt/a\b/isdm-app""")))
        assertEquals("/opt/100%%/isdm-app", AppLauncher.desktopExec(listOf("/opt/100%/isdm-app")))
    }

    @Test
    fun isPackagedFollowsTheJpackageProperty() {
        withAppPath("isdm-app", siblings = emptyList()) {
            assertTrue(AppLauncher.isPackaged, "jpackage.app-path is set, yet not packaged")
        }
        assertFalse(AppLauncher.isPackaged, "a Surefire run is not a packaged build")
    }

    /**
     * A packaged run starts from whichever launcher the user clicked - usually
     * "Internet Supreme Download Manager.exe" - but what gets written into the registry / login entry has to
     * be the stable `isdm-app` name beside it.
     */
    @Test
    fun theStableLauncherIsPreferredOverTheOneThatStartedUs() {
        withAppPath("Internet Supreme Download Manager.exe", siblings = listOf("isdm-app.exe")) { dir ->
            assertEquals(File(dir, "isdm-app.exe").absolutePath, AppLauncher.command()?.single())
        }
        withAppPath("Internet Supreme Download Manager", siblings = listOf("isdm-app")) { dir ->
            assertEquals(File(dir, "isdm-app").absolutePath, AppLauncher.command()?.single())
        }
    }

    /** An older install, or an image built before the extra launcher existed. */
    @Test
    fun theStartingLauncherIsUsedWhenThereIsNoSibling() {
        withAppPath("Internet Supreme Download Manager.exe", siblings = emptyList()) { dir ->
            assertEquals(
                File(dir, "Internet Supreme Download Manager.exe").absolutePath,
                AppLauncher.command()?.single()
            )
        }
    }

    @Test
    fun startingFromTheStableLauncherKeepsIt() {
        withAppPath("isdm-app.exe", siblings = listOf("Internet Supreme Download Manager.exe")) { dir ->
            assertEquals(File(dir, "isdm-app.exe").absolutePath, AppLauncher.command()?.single())
        }
    }

    private fun withAppPath(started: String, siblings: List<String>, check: (File) -> Unit) {
        val dir = Files.createTempDirectory("xdm-launcher-test").toFile()
        val previous = System.getProperty(APP_PATH)
        try {
            (siblings + started).forEach { File(dir, it).writeText("") }
            System.setProperty(APP_PATH, File(dir, started).absolutePath)
            check(dir)
        } finally {
            if (previous == null) System.clearProperty(APP_PATH) else System.setProperty(APP_PATH, previous)
            dir.deleteRecursively()
        }
    }

    /**
     * There is no launcher to point at when the classes come from a directory (Surefire, an IDE),
     * so resolution returns null rather than inventing something - callers skip registration and
     * log. What must never happen is a throw on the startup path.
     */
    @Test
    fun resolutionNeverThrowsAndPointsAtSomethingRealWhenItSucceeds() {
        val command = AppLauncher.command()
        if (command != null) {
            assertTrue(command.isNotEmpty(), "resolved an empty command")
            assertTrue(File(command[0]).exists(), "resolved a launcher that does not exist: ${command[0]}")
        }
    }

    @Test
    fun flatpakIdComesFromTheEnvironment() {
        assertEquals("io.github.yourbossdonpely.ISDM",
            AppLauncher.flatpakId { if (it == "FLATPAK_ID") "io.github.yourbossdonpely.ISDM" else null })
        assertEquals(null, AppLauncher.flatpakId { null }, "no FLATPAK_ID outside a sandbox")
        assertEquals(null, AppLauncher.flatpakId { " " }, "a blank FLATPAK_ID is ignored")
    }

    @Test
    fun flatpakLoginEntryStartsTheAppThroughFlatpak() {
        val id = "io.github.yourbossdonpely.ISDM"
        val content = AutoStart.linuxDesktopContent(AppLauncher.flatpakCommand(id) + "--minimized", id)
        assertTrue(content.contains("\nExec=flatpak run $id --minimized\n"), content)
        assertTrue(content.contains("\nIcon=$id\n"), "a Flatpak exports its icon under the app ID")
        assertTrue(
            AutoStart.linuxDesktopContent(listOf("/opt/isdm-app/bin/isdm-app"), null).contains("\nIcon=isdm-app\n"),
            "a deb/rpm install keeps the isdm-app icon"
        )
    }

    private companion object {
        const val APP_PATH = "jpackage.app-path"
    }
}
