package com.pdl.ticketdrop.integration.dispatcher.retry

import java.time.Duration
import kotlin.math.pow

class ExponentialBackoffRetryPolicy(
    override val maxAttempts: Int,
    private val initialDelay: Duration,
    private val multiplier: Double,
    private val retryOn: (Throwable) -> Boolean,
) : RetryPolicy {

    init {
        require(maxAttempts >= 1) { "maxAttempts must be at least 1" }
    }

    override fun isRetryable(error: Throwable) = retryOn(error)

    override fun delayBeforeAttempt(attempt: Int): Duration =
        Duration.ofMillis((initialDelay.toMillis() * multiplier.pow(attempt - 2)).toLong())
}

object RetryPolicies {
    /** Payment and import handlers: retry only deadlocks / lock timeouts and other transient DB errors. */
    fun transientDataErrors(maxAttempts: Int = 3, initialDelay: Duration = Duration.ofMillis(200)): RetryPolicy =
        ExponentialBackoffRetryPolicy(maxAttempts, initialDelay, 2.0, TransientErrors::isTransient)
}
