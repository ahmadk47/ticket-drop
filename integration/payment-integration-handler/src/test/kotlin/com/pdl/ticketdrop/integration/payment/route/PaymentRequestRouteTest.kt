package com.pdl.ticketdrop.integration.payment.route

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.pdl.ticketdrop.dto.payment.PaymentRequestDto
import com.pdl.ticketdrop.enums.IntegrationStatus
import com.pdl.ticketdrop.fakedao.integration.FakeIntegrationLogDao
import com.pdl.ticketdrop.integration.common.camel.TransportRetryProperties
import com.pdl.ticketdrop.integration.common.message.PaymentFailedMessage
import com.pdl.ticketdrop.integration.dispatcher.DispatchOutcome
import com.pdl.ticketdrop.integration.dispatcher.MessageDispatcher
import com.pdl.ticketdrop.integration.payment.CamelPaymentPort
import com.pdl.ticketdrop.integration.payment.config.PaymentProperties
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.apache.camel.component.mock.MockEndpoint
import org.apache.camel.impl.DefaultCamelContext
import org.assertj.core.api.Assertions.assertThat
import org.awaitility.Awaitility.await
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import java.io.IOException
import java.math.BigDecimal
import java.time.Duration
import java.util.concurrent.CompletableFuture

class PaymentRequestRouteTest {

    private val log = FakeIntegrationLogDao()
    private val dispatcher = mockk<MessageDispatcher> {
        every { dispatch(any()) } returns CompletableFuture.completedFuture(DispatchOutcome.HANDLED)
    }
    private val retry = TransportRetryProperties(3, Duration.ofMillis(1), 2.0, Duration.ofMillis(5))
    private val context = DefaultCamelContext().apply {
        addRoutes(PaymentRequestRoute(retry, PaymentProperties(providerUrl = "mock:provider"), jacksonObjectMapper(), log, dispatcher))
        start()
    }
    private val provider = context.getEndpoint("mock:provider", MockEndpoint::class.java)
    private val request = PaymentRequestDto(7, BigDecimal("300.00"), "JOD", "alice")

    @AfterEach
    fun stop() = context.stop()

    private fun send() = context.createProducerTemplate().sendBody(CamelPaymentPort.ENDPOINT, request)

    @Test
    fun `sends the request as json and logs one attempt`() {
        provider.expectedMessageCount(1)

        send()

        provider.assertIsSatisfied(2000)
        assertThat(provider.receivedExchanges.single().message.getBody(String::class.java)).contains("\"orderId\":7", "\"amount\":300.00")
        await().untilAsserted {
            assertThat(log.entries.single().status).isEqualTo(IntegrationStatus.SUCCESS)
            assertThat(log.entries.single().attempts).isEqualTo(1)
        }
    }

    @Test
    fun `retries a flaky provider and succeeds`() {
        provider.expectedMessageCount(3)
        provider.whenExchangeReceived(1) { throw IOException("connection reset") }
        provider.whenExchangeReceived(2) { throw IOException("connection reset") }

        send()

        provider.assertIsSatisfied(2000)
        await().untilAsserted { assertThat(log.entries.single().attempts).isEqualTo(3) }
        verify(exactly = 0) { dispatcher.dispatch(any()) }
    }

    @Test
    fun `fails the order through the dispatcher when the provider stays down`() {
        provider.whenAnyExchangeReceived { throw IOException("connection refused") }

        send()

        await().untilAsserted {
            verify { dispatcher.dispatch(match { it is PaymentFailedMessage && it.orderId == 7L }) }
            assertThat(log.entries.single().status).isEqualTo(IntegrationStatus.FAILED)
            assertThat(log.entries.single().attempts).isEqualTo(4)
        }
    }
}
