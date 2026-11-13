package com.pdl.ticketdrop.integration.venue

import com.pdl.ticketdrop.integration.common.message.VenueSeatingMapMessage
import com.pdl.ticketdrop.integration.dispatcher.MessageDispatcher
import org.apache.camel.Exchange
import org.apache.camel.builder.RouteBuilder
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component

@Component
class VenueImportRoute(
    private val dispatcher: MessageDispatcher,
    @Value("\${ticketdrop.venues.inbound-uri}") private val inboundUri: String,
) : RouteBuilder() {

    override fun configure() {
        from(inboundUri)
            .routeId("venue-import")
            .process { exchange ->
                val fileName: String = exchange.message.getHeader(Exchange.FILE_NAME, String::class.java)
                val content: String = exchange.message.getBody(String::class.java)
                dispatcher.dispatch(VenueSeatingMapMessage(fileName, content))
            }
    }
}
