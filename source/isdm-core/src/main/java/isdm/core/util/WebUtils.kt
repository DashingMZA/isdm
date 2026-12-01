// Copyright (C) 2026 Don PELY
// SPDX-License-Identifier: GPL-3.0-or-later

package isdm.core.util

fun getQuery(url: String): String? {
    val idx = url.indexOf('?')
    return if (idx != -1) {
        url.substring(idx)
    } else {
        null
    }
}

fun appendQuery(url: String, query: String): String {
    return if (!url.contains('?')) {
        url + query
    } else {
        url
    }
}