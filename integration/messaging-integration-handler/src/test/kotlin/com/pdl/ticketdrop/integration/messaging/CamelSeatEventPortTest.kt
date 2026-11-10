package com.pdl.ticketdrop.integration.messaging

import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.pdl.ticketdrop.dto.seat.SeatEventDto
import com.pdl.ticketdrop.enums.SeatEventType
import org.apache.camel.component.mock.MockEndpoint
import org.apache.camel.impl.DefaultCamelContext
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.Instant

class CamelSeatEventPortTest {

    @Test
    fun `publishes the seat event as json`() {
        val mapper = jacksonObjectMapper().registerModule(JavaTimeModule()).disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
        DefaultCamelContext().use { context ->
            context.start()
            val port = CamelSeatEventPort(context.createProducerTemplate(), mapper, "mock:seat-events")

            port.publish(SeatEventDto(1, listOf(10, 11), SeatEventType.SOLD, Instant.parse("2026-11-10T10:00:00Z")))

            val body = context.getEndpoint("mock:seat-events", MockEndpoint::class.java)
                .receivedExchanges.single().message.getBody(String::class.java)
            assertThat(body).contains("\"type\":\"SOLD\"", "\"eventSeatIds\":[10,11]", "\"occurredAt\":\"2026-11-10T10:00:00Z\"")
        }
    }
}
