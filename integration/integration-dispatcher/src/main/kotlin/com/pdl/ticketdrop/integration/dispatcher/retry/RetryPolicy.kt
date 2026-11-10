package com.pdl.ticketdrop.integration.dispatcher.retry

import java.time.Duration

/** Strategy deciding whether and when a failed handler call is tried again. */
interface RetryPolicy {
    /** Total attempts including the first one. */
    val maxAttempts: Int

    fun isRetryable(error: Throwable): Boolean

    /** Wait before attempt number `attempt` (2 = first retry). */
    fun delayBeforeAttempt(attempt: Int): Duration
}
