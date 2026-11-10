package com.pdl.ticketdrop.integration.common.deadletter

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.pdl.ticketdrop.integration.common.message.PaymentFailedMessage
import org.apache.camel.component.mock.MockEndpoint
import org.apache.camel.impl.DefaultCamelContext
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class CamelDeadLetterPublisherTest {

    @Test
    fun `publishes the message and the error as json`() {
        DefaultCamelContext().use { context ->
            context.start()
            val publisher = CamelDeadLetterPublisher(context.createProducerTemplate(), jacksonObjectMapper(), "mock:dlq")

            publisher.send(PaymentFailedMessage(7, "provider down"), IllegalStateException("gave up"))

            val dlq = context.getEndpoint("mock:dlq", MockEndpoint::class.java)
            val body = dlq.receivedExchanges.single().message.getBody(String::class.java)
            assertThat(body).contains("\"messageType\":\"PaymentFailedMessage\"", "\"payloadRef\":\"order:7\"", "\"error\":\"gave up\"")
        }
    }
}
