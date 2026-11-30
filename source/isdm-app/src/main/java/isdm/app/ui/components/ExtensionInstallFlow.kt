package isdm.app.ui.components

import isdm.app.I8N
import isdm.app.update.ExtensionInstaller
import isdm.app.utils.Browser
import isdm.app.utils.BrowserLauncher
import isdm.app.utils.ScaledEmptyBorder
import java.awt.Component
import java.awt.Cursor
import java.awt.Window
import java.io.File
import javax.swing.Box
import javax.swing.JLabel
import javax.swing.SwingUtilities
import kotlin.concurrent.thread

/**
 * One-click extension install flow, shared by the browser tiles and the update banner:
 * downloads and unpacks the build for [browser] on a worker thread, opens that browser
 * on its extensions page, then shows the two manual steps with the folder to pick.
 * Failures show the download link to copy instead; nothing here can throw to callers.
 */
object ExtensionInstallFlow {

    fun run(owner: Window?, host: Component, browser: Browser, downloadUrl: String) {
        val firefoxBased = browser == Browser.FIREFOX
        val previousCursor = host.cursor
        host.cursor = Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR)
        thread(isDaemon = true, name = "extension-install") {
            val dir = ExtensionInstaller.install(firefoxBased, downloadUrl)
            SwingUtilities.invokeLater {
                host.cursor = previousCursor
                if (dir == null) {
                    showFailed(owner, browser, downloadUrl)
                } else {
                    val page = ExtensionInstaller.extensionsPage(browser)
                    if (!BrowserLauncher.launch(browser, page)) {
                        showNotInstalled(owner, browser, page)
                    } else {
                        showGuide(owner, browser, dir)
                    }
                }
            }
        }
    }

    private fun showGuide(owner: Window?, browser: Browser, dir: File) {
        val steps = if (browser == Browser.FIREFOX) {
            "<html>The add-ons page just opened in ${browser.displayName}.<br>" +
                "1. This build needs <b>Firefox Developer Edition</b> or <b>Nightly</b> " +
                "(release Firefox only installs store-signed extensions).<br>" +
                "2. Open <b>about:debugging#/runtime/this-firefox</b>, Load Temporary Add-on,<br>" +
                "pick this folder's <b>manifest.json</b>:</html>"
        } else {
            "<html>The extensions page just opened in ${browser.displayName}.<br>" +
                "1. Enable <b>Developer mode</b>.<br>" +
                "2. Click <b>Load unpacked</b> and pick this folder:</html>"
        }
        MessageBox.show(
            owner,
            String.format(I8N.text("BROWSER_EXT_INSTALLED_TITLE"), browser.displayName),
            arrayOf(
                JLabel(steps),
                Box.createVerticalStrut(6),
                LinkRow().apply { url = dir.absolutePath },
            ),
        )
    }

    private fun showFailed(owner: Window?, browser: Browser, downloadUrl: String) {
        MessageBox.show(
            owner,
            String.format(I8N.text("BROWSER_EXT_FAILED_TITLE"), browser.displayName),
            arrayOf(
                JLabel(I8N.text("BROWSER_EXT_FAILED")),
                Box.createVerticalStrut(6),
                LinkRow().apply { url = downloadUrl },
            ),
        )
    }

    private fun showNotInstalled(owner: Window?, browser: Browser, page: String) {
        MessageBox.show(
            owner,
            String.format(I8N.text("BROWSER_NOT_INSTALLED_TITLE"), browser.displayName),
            arrayOf(
                JLabel(String.format(I8N.text("BROWSER_NOT_INSTALLED"), browser.displayName)),
                Box.createVerticalStrut(6),
                LinkRow().apply { url = page },
            ),
        )
    }
}
