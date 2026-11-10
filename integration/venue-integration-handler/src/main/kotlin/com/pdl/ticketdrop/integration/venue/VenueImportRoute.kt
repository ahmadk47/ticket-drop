package com.pdl.ticketdrop.integration.venue

import com.pdl.ticketdrop.integration.common.message.VenueSeatingMapMessage
import com.pdl.ticketdrop.integration.dispatcher.MessageDispatcher
import org.apache.camel.Exchange
import org.apache.camel.builder.RouteBuilder
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component

/** Seating maps from the venues' SFTP inbox; each file becomes one message for the dispatcher. */
@Component
class VenueImportRoute(
    private val dispatcher: MessageDispatcher,
    @Value("\${ticketdrop.venues.inbound-uri}") private val inboundUri: String,
) : RouteBuilder() {

    override fun configure() {
        from(inboundUri)
            .routeId(ROUTE_ID)
            .process { exchange ->
                val fileName = exchange.message.getHeader(Exchange.FILE_NAME, String::class.java)
                dispatcher.dispatch(VenueSeatingMapMessage(fileName, exchange.message.getBody(String::class.java)))
            }
    }

    companion object {
        const val ROUTE_ID = "venue-import"
    }
}
