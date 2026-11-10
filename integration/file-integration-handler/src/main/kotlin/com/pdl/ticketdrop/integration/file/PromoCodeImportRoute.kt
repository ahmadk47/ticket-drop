package com.pdl.ticketdrop.integration.file

import com.pdl.ticketdrop.integration.common.message.PromoCodeLineMessage
import com.pdl.ticketdrop.integration.dispatcher.MessageDispatcher
import org.apache.camel.Exchange
import org.apache.camel.builder.RouteBuilder
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component

/** Picks up promo-code CSV files and dispatches each data line; processed files move to .done. */
@Component
class PromoCodeImportRoute(
    private val dispatcher: MessageDispatcher,
    @Value("\${ticketdrop.promo.inbound-dir:data/promo/inbound}") private val inboundDir: String,
) : RouteBuilder() {

    override fun configure() {
        from("file:$inboundDir?include=.*\\.csv&move=.done&moveFailed=.error")
            .routeId(ROUTE_ID)
            .process { exchange ->
                val fileName = exchange.message.getHeader(Exchange.FILE_NAME, String::class.java)
                exchange.message.getBody(String::class.java).lineSequence()
                    .mapIndexed { index, line -> index + 1 to line.trim() }
                    .filter { (number, line) -> line.isNotEmpty() && !(number == 1 && line.startsWith("eventId")) }
                    .forEach { (number, line) -> dispatcher.dispatch(PromoCodeLineMessage(fileName, number, line)) }
            }
    }

    companion object {
        const val ROUTE_ID = "promo-import"
    }
}
