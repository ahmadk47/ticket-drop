package com.pdl.ticketdrop.integration.payment.route

import com.fasterxml.jackson.databind.ObjectMapper
import com.pdl.ticketdrop.dto.payment.PaymentResultDto
import com.pdl.ticketdrop.integration.common.message.PaymentResultMessage
import com.pdl.ticketdrop.integration.dispatcher.MessageDispatcher
import com.pdl.ticketdrop.integration.payment.config.PaymentProperties
import org.apache.camel.builder.RouteBuilder
import org.springframework.stereotype.Component

/** Provider results from Artemis → dispatcher. Parsing failures are redelivered by the broker. */
@Component
class PaymentResultRoute(
    private val properties: PaymentProperties,
    private val objectMapper: ObjectMapper,
    private val dispatcher: MessageDispatcher,
) : RouteBuilder() {

    override fun configure() {
        from(properties.resultsEndpoint)
            .routeId(ROUTE_ID)
            .process { exchange ->
                val result = objectMapper.readValue(exchange.message.getBody(String::class.java), PaymentResultDto::class.java)
                dispatcher.dispatch(PaymentResultMessage(result))
            }
    }

    companion object {
        const val ROUTE_ID = "payment-result"
    }
}
