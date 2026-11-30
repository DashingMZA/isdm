package isdm.app.ui.components

import isdm.app.I8N
import isdm.app.utils.Browser
import isdm.app.utils.RemixIcon
import javax.swing.SwingUtilities

/**
 * A slim banner at the bottom of the main window saying the ISDM extension in [browser] is out of
 * date. The button re-runs the one-click install flow (fresh download over the old copy), which
 * ends on that browser's extensions page. Hidden by default. Must be mutated on the EDT.
 */
class ExtensionUpdatePanel(private val browser: Browser) :
    BannerPanel(RemixIcon.INSTALL_FILL, "BTN_EXTENSION_UPDATE", "BTN_EXTENSION_UPDATE_DISMISS") {

    private val url = BrowserExtensionPanel.extensionPageUrl(
        when (browser) {
            Browser.FIREFOX -> "firefox"
            Browser.EDGE -> "edge"
            else -> "chrome"
        }
    )

    init {
        messageLabel.text = String.format(I8N.text("EXT_UPDATE_MSG"), browser.displayName)
        actionButton.apply {
            text = I8N.text("EXT_UPDATE_BTN")
            toolTipText = String.format(I8N.text("EXT_UPDATE_TIP"), browser.displayName)
            addActionListener { openExtensionPage() }
        }
    }

    fun showBanner() = setShown(true)

    private fun openExtensionPage() {
        ExtensionInstallFlow.run(SwingUtilities.getWindowAncestor(this), this, browser, url)
    }
}
