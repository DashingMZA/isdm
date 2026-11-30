package isdm.app

const val CONFIG_DIR = ".isdm"
const val CONFIG_FILE = "config.json"
const val ISDM_WINDOW_TITLE = "Internet Supreme Download Manager by Don PELY"


/**
 * Start without opening the main window; ISDM sits in the system tray until it is asked for. Passed
 * by the login entry [isdm.app.utils.AutoStart] writes, so starting with the machine is unobtrusive.
 */
const val MINIMIZED_FLAG = "--minimized"
