package com.pdl.ticketdrop.integration.file

import com.fasterxml.jackson.databind.ObjectMapper
import com.pdl.ticketdrop.dto.ticket.ETicketDto
import com.pdl.ticketdrop.port.TicketExportPort
import org.apache.camel.Exchange
import org.apache.camel.ProducerTemplate
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component

@Component
class CamelTicketExportPort(
    private val producerTemplate: ProducerTemplate,
    private val objectMapper: ObjectMapper,
    @Value("\${ticketdrop.tickets.outbound-dir:data/tickets/outbound}") private val outboundDir: String,
) : TicketExportPort {

    override fun export(tickets: List<ETicketDto>) {
        for (ticket: ETicketDto in tickets) {
            val folder: String = "file:$outboundDir/${ticket.eventId}"
            val fileName: String = "${ticket.orderId}-${ticket.code}.json"
            val json: String = objectMapper.writeValueAsString(ticket)
            producerTemplate.sendBodyAndHeader(folder, json, Exchange.FILE_NAME, fileName)
        }
    }
}
