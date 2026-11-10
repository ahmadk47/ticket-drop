package com.pdl.ticketdrop.integration.dispatcher.retry

import com.pdl.ticketdrop.exception.ValidationException
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.dao.CannotAcquireLockException
import java.time.Duration

class ExponentialBackoffRetryPolicyTest {

    private val policy = RetryPolicies.transientDataErrors()

    @Test
    fun `doubles the delay before each further attempt`() {
        assertThat(policy.maxAttempts).isEqualTo(3)
        assertThat(policy.delayBeforeAttempt(2)).isEqualTo(Duration.ofMillis(200))
        assertThat(policy.delayBeforeAttempt(3)).isEqualTo(Duration.ofMillis(400))
    }

    @Test
    fun `retries lock problems, also when wrapped, but not business errors`() {
        assertThat(policy.isRetryable(CannotAcquireLockException("lock timeout"))).isTrue()
        assertThat(policy.isRetryable(RuntimeException("wrapped", CannotAcquireLockException("lock")))).isTrue()
        assertThat(policy.isRetryable(ValidationException("bad"))).isFalse()
        assertThat(policy.isRetryable(IllegalStateException("bug"))).isFalse()
    }
}
