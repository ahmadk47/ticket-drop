package com.pdl.ticketdrop.integration.dispatcher.retry

import java.time.Duration

object NoRetryPolicy : RetryPolicy {
    override val maxAttempts: Int = 1
    override fun isRetryable(error: Throwable): Boolean {
        return false
    }
    override fun delayBeforeAttempt(attempt: Int): Duration {
        return Duration.ZERO
    }
}
