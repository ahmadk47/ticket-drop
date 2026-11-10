package com.pdl.ticketdrop.integration.messaging

import com.fasterxml.jackson.databind.ObjectMapper
import com.pdl.ticketdrop.dto.seat.SeatEventDto
import com.pdl.ticketdrop.port.SeatEventPort
import org.apache.camel.ProducerTemplate
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component

/** Observer: every interested consumer subscribes to the seat events topic. */
@Component
class CamelSeatEventPort(
    private val producerTemplate: ProducerTemplate,
    private val objectMapper: ObjectMapper,
    @Value("\${ticketdrop.messaging.seat-events-uri:jms:topic:seat.events}") private val endpointUri: String,
) : SeatEventPort {

    override fun publish(event: SeatEventDto) {
        producerTemplate.sendBody(endpointUri, objectMapper.writeValueAsString(event))
    }
}
