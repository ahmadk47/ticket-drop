package com.pdl.ticketdrop.integration.dispatcher.retry

import java.time.Duration

object NoRetryPolicy : RetryPolicy {
    override val maxAttempts = 1
    override fun isRetryable(error: Throwable) = false
    override fun delayBeforeAttempt(attempt: Int): Duration = Duration.ZERO
}
