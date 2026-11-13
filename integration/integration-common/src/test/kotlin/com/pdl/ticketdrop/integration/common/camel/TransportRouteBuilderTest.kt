package com.pdl.ticketdrop.integration.common.camel

import org.apache.camel.impl.DefaultCamelContext
import org.apache.camel.model.OnExceptionDefinition
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.io.IOException
import java.time.Duration
import java.util.concurrent.atomic.AtomicInteger

class TransportRouteBuilderTest {

    private val retry = TransportRetryProperties(
        maximumRedeliveries = 3,
        redeliveryDelay = Duration.ofMillis(1),
        maximumRedeliveryDelay = Duration.ofMillis(5),
    )

    private class FlakyRoute(retry: TransportRetryProperties, private val failuresBeforeSuccess: Int) : TransportRouteBuilder(retry) {
        val calls = AtomicInteger()
        var failedAfterAttempts: Int? = null
        var succeededAfterAttempts: Int? = null

        override fun onTransportFailure(definition: OnExceptionDefinition) {
            definition.handled(true).process { failedAfterAttempts = exhaustedAttempts() }
        }

        override fun configureRoutes() {
            from("direct:flaky")
                .process { if (calls.incrementAndGet() <= failuresBeforeSuccess) throw IOException("down") }
                .process { succeededAfterAttempts = attempts(it) }
        }
    }

    private fun run(route: FlakyRoute) {
        DefaultCamelContext().use { context ->
            context.addRoutes(route)
            context.start()
            context.createProducerTemplate().sendBody("direct:flaky", "x")
        }
    }

    @Test
    fun `retries the failing step with redeliveries, then hands over to the failure handler`() {
        val route = FlakyRoute(retry, failuresBeforeSuccess = 99)
        run(route)

        assertThat(route.calls.get()).isEqualTo(4)
        assertThat(route.failedAfterAttempts).isEqualTo(4)
        assertThat(route.succeededAfterAttempts).isNull()
    }

    @Test
    fun `succeeds after transient failures and counts the attempts`() {
        val route = FlakyRoute(retry, failuresBeforeSuccess = 2)
        run(route)

        assertThat(route.calls.get()).isEqualTo(3)
        assertThat(route.succeededAfterAttempts).isEqualTo(3)
        assertThat(route.failedAfterAttempts).isNull()
    }
}
