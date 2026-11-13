package com.pdl.ticketdrop.paymentmock

import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.jms.core.JmsTemplate
import org.springframework.stereotype.Component
import java.math.BigDecimal
import java.time.Duration
import kotlin.random.Random

data class PaymentRequest(val orderId: Long, val amount: BigDecimal, val currency: String, val customerRef: String)

@Component
class PaymentResultPublisher(
    private val jmsTemplate: JmsTemplate,
    private val objectMapper: ObjectMapper,
    private val properties: MockProperties,
    private val delayedRunner: DelayedRunner,
) {

    fun schedule(request: PaymentRequest, paymentRef: String) {
        val outcome = if (request.customerRef in properties.declineCustomers) "FAILED" else "PAID"
        val body = objectMapper.writeValueAsString(
            linkedMapOf("orderId" to request.orderId, "outcome" to outcome, "paymentRef" to paymentRef),
        )
        delayedRunner.runAfter(randomDelay()) { jmsTemplate.convertAndSend(properties.resultsQueue, body) }
    }

    private fun randomDelay(): Duration {
        return Duration.ofMillis(Random.nextLong(properties.minDelay.toMillis(), properties.maxDelay.toMillis() + 1))
    }
}
