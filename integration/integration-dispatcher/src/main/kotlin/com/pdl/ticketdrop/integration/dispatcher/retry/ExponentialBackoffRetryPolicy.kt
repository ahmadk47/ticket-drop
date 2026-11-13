package com.pdl.ticketdrop.integration.dispatcher.retry

import java.time.Duration
import java.util.function.Predicate

class ExponentialBackoffRetryPolicy(
    override val maxAttempts: Int,
    private val initialDelay: Duration,
    private val multiplier: Double,
    private val retryOn: Predicate<Throwable>,
) : RetryPolicy {

    init {
        if (maxAttempts < 1) {
            throw IllegalArgumentException("maxAttempts must be at least 1")
        }
    }

    override fun isRetryable(error: Throwable): Boolean {
        return retryOn.test(error)
    }

    override fun delayBeforeAttempt(attempt: Int): Duration {
        val factor: Double = Math.pow(multiplier, (attempt - 2).toDouble())
        val millis: Long = (initialDelay.toMillis() * factor).toLong()
        return Duration.ofMillis(millis)
    }
}

object RetryPolicies {
    fun transientDataErrors(maxAttempts: Int = 3, initialDelay: Duration = Duration.ofMillis(200)): RetryPolicy {
        val onlyTransient = Predicate<Throwable> { error -> TransientErrors.isTransient(error) }
        return ExponentialBackoffRetryPolicy(maxAttempts, initialDelay, 2.0, onlyTransient)
    }
}
