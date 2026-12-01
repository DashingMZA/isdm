// Copyright (C) 2026 Don PELY
// SPDX-License-Identifier: GPL-3.0-or-later

package isdm.core.downloaders.web

import isdm.core.CoreConfig
import isdm.core.util.Logger
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

import kotlin.math.ceil

/**
 * Keeps one download under [CoreConfig.speedLimit] KB/s.
 *
 * Every segment thread of a download reports the task's total bytes here after it writes them, several
 * times a second; the limit is on the download, not on a connection. The accounting is a bucket of
 * time, not a window: the time the reported bytes were allowed to take, minus the time that has
 * actually passed since the last report, is added to the bucket, and a thread that finds it overdrawn
 * waits until the debt is paid. What is left over (a fast run, or no bytes at all for a while) is kept
 * as credit, capped at a short burst, so a stall is not spent at full speed all at once.
 *
 * The earlier version dropped that leftover on every call (`lastTick` moved whether or not the call
 * slept), so the more often segments reported, the more of the allowance it forgot: a 4-segment
 * download of 2 MB at 512 KB/s finished in ~2 s instead of ~4 s, and by how much depended on the
 * schedule (TestHttpDownloadEdgeCases.speedLimit_isRespectedOnPlainDownload caught it).
 */
class SpeedLimiter(val config: CoreConfig) {
    @Suppress("PLATFORM_CLASS_MAPPED_TO_KOTLIN")
    private val lock: CountDownLatch = CountDownLatch(1)
    private var lastTick: Long = 0
    private var lastBytes: Long = 0

    /** Milliseconds still allowed before a call has to wait; negative while overdrawn. */
    private var creditMs: Double = 0.0
    private val disabled = AtomicBoolean(false)

    fun throttleIfNeeded(downloaded: Long) {
        val speedLimit = getSpeedLimit()
        if (speedLimit < 1) {
            // Forget the baseline while off: turned back on, the limit measures from then, not from when it
            // was last on, which would mean sleeping for everything downloaded in between.
            synchronized(this) {
                lastBytes = 0
                lastTick = 0
                creditMs = 0.0
            }
            return
        }
        val bytesPerMs = speedLimit.toDouble() * 1024 / 1000
        synchronized(this) {
            try {
                val now = System.currentTimeMillis()
                if (lastBytes == 0L || lastTick == 0L) {
                    lastBytes = downloaded
                    lastTick = now
                    creditMs = 0.0
                    return
                }
                val diff = downloaded - lastBytes
                val elapsed = (now - lastTick).toDouble()
                lastBytes = downloaded
                lastTick = now
                if (diff <= 0) return
                // Bytes this report may take, against the time since the last one: positive is unspent time.
                creditMs = (creditMs + elapsed - diff / bytesPerMs).coerceIn(MAX_DEBT_MS, MAX_BURST_MS)
                while (creditMs < 0 && !disabled.get()) {
                    val wait = ceil(-creditMs).toLong()
                    sleep(wait)
                    creditMs += wait
                    lastTick = System.currentTimeMillis()
                }
            } catch (e: Exception) {
                Logger.error(e)
            }
        }
    }

    fun disable() {
        try {
            lock.countDown()
        } catch (e: Exception) {
            Logger.error(e)
        }
        disabled.set(true)
    }

    private fun sleep(interval: Long) {
        try {
            if (!disabled.get() && lock.await(interval, TimeUnit.MILLISECONDS)) {
                Logger.info("Speed limiter wait cancelled!")
            }
        } catch (e: Exception) {
            Logger.error(e)
        }
    }

    private fun getSpeedLimit(): Int {
        if (config.speedLimiterEnabled && config.speedLimit > 0) {
            return config.speedLimit
        }
        return 0
    }

    private companion object {
        /** A stall may be spent again at once, but only this much of it: a third of a second. */
        const val MAX_BURST_MS = 333.0

        /** Debt beyond a second is dropped: waiting longer for one report would stall the download for nothing. */
        const val MAX_DEBT_MS = -1000.0
    }
}
