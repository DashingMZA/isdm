// Copyright (C) 2026 Don PELY
// SPDX-License-Identifier: GPL-3.0-or-later

package isdm.core.downloaders

interface Proxy {
    data class Proxy(val host: String, val port: Int, val userName: String, val password: String?)
    class None
}


data class AuthInfo(val userName: String, val password: String?)