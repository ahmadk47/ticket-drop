package com.pdl.ticketdrop.integration.payment.route

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.pdl.ticketdrop.dto.payment.PaymentResultDto
import com.pdl.ticketdrop.enums.PaymentOutcome
import com.pdl.ticketdrop.integration.common.message.PaymentResultMessage
import com.pdl.ticketdrop.integration.dispatcher.DispatchOutcome
import com.pdl.ticketdrop.integration.dispatcher.MessageDispatcher
import com.pdl.ticketdrop.integration.payment.config.PaymentProperties
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.apache.camel.impl.DefaultCamelContext
import org.junit.jupiter.api.Test
import java.util.concurrent.CompletableFuture

class PaymentResultRouteTest {

    @Test
    fun `turns a provider result into a dispatched message`() {
        val dispatcher = mockk<MessageDispatcher> {
            every { dispatch(any()) } returns CompletableFuture.completedFuture(DispatchOutcome.HANDLED)
        }
        val properties = PaymentProperties(providerUrl = "mock:unused", resultsEndpoint = "direct:results")

        DefaultCamelContext().use { context ->
            context.addRoutes(PaymentResultRoute(properties, jacksonObjectMapper(), dispatcher))
            context.start()
            context.createProducerTemplate().sendBody("direct:results", """{"orderId":5,"outcome":"PAID","paymentRef":"pay-9"}""")
        }

        verify { dispatcher.dispatch(PaymentResultMessage(PaymentResultDto(5, PaymentOutcome.PAID, "pay-9"))) }
    }
}
