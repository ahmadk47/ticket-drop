package com.pdl.ticketdrop.paymentmock

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test
import org.springframework.jms.core.JmsTemplate
import java.math.BigDecimal
import java.time.Duration

class PaymentResultPublisherTest {

    private val jms = mockk<JmsTemplate>(relaxed = true)
    private val delays = mutableListOf<Duration>()
    private val runNow = DelayedRunner { delay, task -> delays += delay; task() }
    private val properties = MockProperties(minDelay = Duration.ofSeconds(1), maxDelay = Duration.ofSeconds(3))
    private val publisher = PaymentResultPublisher(jms, jacksonObjectMapper(), properties, runNow)

    @Test
    fun `publishes PAID for a normal customer after a delay in range`() {
        publisher.schedule(PaymentRequest(7, BigDecimal("300.00"), "JOD", "customer1"), "pay-1")

        verify { jms.convertAndSend("payments.results", """{"orderId":7,"outcome":"PAID","paymentRef":"pay-1"}""") }
        assert(delays.single() in Duration.ofSeconds(1)..Duration.ofSeconds(3))
    }

    @Test
    fun `declines configured customers`() {
        publisher.schedule(PaymentRequest(8, BigDecimal("50.00"), "JOD", "customer2"), "pay-2")

        verify { jms.convertAndSend("payments.results", """{"orderId":8,"outcome":"FAILED","paymentRef":"pay-2"}""") }
    }
}
