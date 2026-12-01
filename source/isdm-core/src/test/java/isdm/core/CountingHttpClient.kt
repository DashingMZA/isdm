// Copyright (C) 2026 Don PELY
// SPDX-License-Identifier: GPL-3.0-or-later

package isdm.core

import isdm.core.network.http.HeaderMap
import isdm.core.network.http.HttpResponse
import isdm.core.network.http.PoolingHttpClient
import isdm.core.network.http.Range
import isdm.core.network.http.impl.HttpClientImpl
import java.util.concurrent.atomic.AtomicInteger

/** Real [HttpClientImpl] that records how many times the downloader closed it. */
class CountingHttpClient(private val delegate: HttpClientImpl = HttpClientImpl(8)) : PoolingHttpClient {
    val closeCount = AtomicInteger(0)

    override fun close() {
        closeCount.incrementAndGet()
        delegate.close()
    }

    override fun getResponse(url: String, headers: HeaderMap?, cookie: String?, range: Range?): Result<HttpResponse> =
        delegate.getResponse(url, headers, cookie, range)
}

/**
 * A real client with the given read timeout. Uses the `readTimeoutSeconds` constructor parameter
 * when it exists; otherwise (code before B11) the client has no read timeout at all.
 */
fun httpClientWithReadTimeout(seconds: Int): HttpClientImpl {
    val ctor = HttpClientImpl::class.java.constructors.firstOrNull {
        it.parameterCount == 4 && it.parameterTypes[3] == Int::class.javaPrimitiveType
    }
    return ctor?.newInstance(8, null, null, seconds) as HttpClientImpl? ?: HttpClientImpl(8)
}
