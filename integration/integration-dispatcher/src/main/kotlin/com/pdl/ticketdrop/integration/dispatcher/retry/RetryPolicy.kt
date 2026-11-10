package com.pdl.ticketdrop.integration.dispatcher.retry

import java.time.Duration

interface RetryPolicy {
    val maxAttempts: Int

    fun isRetryable(error: Throwable): Boolean

    fun delayBeforeAttempt(attempt: Int): Duration
}
