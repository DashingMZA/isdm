// Copyright (C) 2026 Don PELY
// SPDX-License-Identifier: GPL-3.0-or-later

package isdm.core

import isdm.core.util.RetryPolicy
import isdm.core.util.RetryTimings

/**
 * [RetryPolicy]'s timings scaled down for tests: "stalled" after 2 s without data instead of 15 s, a busy server
 * given up after 8 s instead of 5 minutes, backoff 0.2–1 s instead of 1–10 s. The proportions stay those of the
 * real values, so the same rules decide.
 */
object FastRetries {
    val TIMINGS = RetryTimings(
        stallMs = 2_000,
        budgetMs = 8_000,
        maxWaitMs = 8_000,
        firstBackoffMs = 200,
        maxBackoffMs = 1_000,
        stepMs = 50,
    )

    fun install() {
        RetryPolicy.timings = TIMINGS
    }

    fun reset() {
        RetryPolicy.timings = RetryTimings()
    }
}
