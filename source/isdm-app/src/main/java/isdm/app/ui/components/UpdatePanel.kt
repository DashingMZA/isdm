package isdm.app.ui.components

import isdm.app.update.UpdateChecker
import isdm.app.update.UpdateInfo
import isdm.app.update.UpdateInstaller
import isdm.app.utils.RemixIcon
import isdm.app.utils.openInDefaultBrowser
import java.io.File
import javax.swing.SwingUtilities

/**
 * A slim banner shown at the bottom of the main window when a newer release is
 * available. Hidden by default; [showUpdate] arms it. The button downloads the
 * matching installer inside the app, then asks for a restart to install it — the
 * browser only opens as a fallback when no installer fits this machine (or the
 * download keeps failing). Must be mutated on the EDT, except [startDownload]'s
 * worker thread which marshals back for every UI touch.
 */
class UpdatePanel : BannerPanel(RemixIcon.INSTALL_FILL, "BTN_UPDATE_NOW", "BTN_UPDATE_DISMISS") {

    private enum class State { IDLE, AVAILABLE, DOWNLOADING, READY }

    private var info: UpdateInfo? = null
    private var state = State.IDLE
    private var installer: File? = null

    init {
        actionButton.apply {
            text = "Update"
            toolTipText = "Download and install the update inside ISDM"
            addActionListener { onAction() }
        }
        badgeLabel.apply {
            text = "Pre-release"
            toolTipText = "This is a pre-release (beta) build and may be less stable"
        }
    }

    /**
     * Shows the banner for [newInfo] and arms the button: in-app download when the
     * release carries an installer for this machine, else the download page.
     */
    fun showUpdate(newInfo: UpdateInfo) {
        info = newInfo
        installer = null
        state = State.AVAILABLE
        messageLabel.text = if (newInfo.isPreRelease) {
            "A new pre-release version (${newInfo.latestVersion}) of ISDM is available."
        } else {
            "A new version (${newInfo.latestVersion}) of ISDM is available."
        }
        actionButton.text = "Update"
        actionButton.isEnabled = true
        badgeLabel.isVisible = newInfo.isPreRelease
        setShown(true)
    }

    /** Menu entry point: starts the pending download, if one waits. EDT only. */
    fun startDownload() {
        if (state == State.AVAILABLE) {
            onAction()
        }
    }

    private fun onAction() {
        when (state) {
            State.AVAILABLE -> {
                val pending = info ?: return
                if (pending.assetUrl == null || pending.assetName == null) {
                    if (pending.downloadUrl.isNotBlank()) openInDefaultBrowser(pending.downloadUrl)
                    return
                }
                downloadInBackground(pending.assetUrl, pending.assetName, pending.latestVersion, pending.checksumsUrl)
            }
            State.READY -> askRestartAndInstall()
            State.IDLE, State.DOWNLOADING -> {}
        }
    }

    private fun downloadInBackground(url: String, name: String, version: String, checksumsUrl: String?) {
        state = State.DOWNLOADING
        actionButton.isEnabled = false
        actionButton.text = "Downloading…"
        messageLabel.text = "Downloading ISDM $version…"
        Thread({
            val file = UpdateInstaller.downloadInstaller(url, name) { downloaded, total ->
                SwingUtilities.invokeLater {
                    if (state == State.DOWNLOADING) {
                        messageLabel.text = if (total != null && total > 0) {
                            "Downloading ISDM $version… ${(downloaded * 100 / total).toInt()}%"
                        } else {
                            "Downloading ISDM $version… ${downloaded / 1024} KB"
                        }
                    }
                }
            }
            SwingUtilities.invokeLater {
                if (file != null) {
                    installer = file
                    state = State.READY
                    messageLabel.text = "ISDM $version is downloaded and ready to install."
                    actionButton.text = "Restart to install"
                    actionButton.isEnabled = true
                    setShown(true)
                } else if (state == State.DOWNLOADING) {
                    state = State.AVAILABLE
                    messageLabel.text = "The update download failed. Check your connection and retry."
                    actionButton.text = "Retry"
                    actionButton.isEnabled = true
                    setShown(true)
                }
            }
        }, "isdm-update-download").apply { isDaemon = true }.start()
    }

    private fun askRestartAndInstall() {
        val file = installer ?: return
        val version = info?.latestVersion ?: return
        val window = SwingUtilities.getWindowAncestor(this)
        if (!MessageBox.confirm(window, "ISDM", "Restart ISDM now to install version $version?")) {
            return
        }
        state = State.DOWNLOADING
        actionButton.isEnabled = false
        messageLabel.text = "Installing ISDM $version…"
        Thread({
            val ok = UpdateInstaller.installAndRestart(file)
            // Success never returns here (the process exits); anything landing here failed.
            if (!ok) {
                SwingUtilities.invokeLater {
                    state = State.READY
                    installer = file
                    messageLabel.text = "Could not start the installer. " +
                            "Run it by hand: ${file.absolutePath}"
                    actionButton.text = "Retry"
                    actionButton.isEnabled = true
                }
            }
        }, "isdm-update-install").apply { isDaemon = true }.start()
    }

    /** Re-checks on demand (menu); the result flows back through [showUpdate] like always. */
    fun checkNow() {
        if (state == State.DOWNLOADING || state == State.READY) {
            setShown(true)
            return
        }
        UpdateChecker.checkForUpdate { found ->
            SwingUtilities.invokeLater {
                if (found != null) {
                    showUpdate(found)
                } else {
                    val current = UpdateChecker.loadConfig()?.currentVersion?.let { " (version $it)" } ?: ""
                    MessageBox.show(
                        SwingUtilities.getWindowAncestor(this),
                        "ISDM",
                        "You're up to date$current."
                    )
                }
            }
        }
    }
}
