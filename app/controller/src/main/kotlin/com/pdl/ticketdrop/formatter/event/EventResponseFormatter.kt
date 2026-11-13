package com.pdl.ticketdrop.formatter.event

import com.pdl.ticketdrop.controller.event.response.EventResponse
import com.pdl.ticketdrop.dto.event.EventDto
import org.springframework.stereotype.Component

@Component
class EventResponseFormatter {

    fun format(event: EventDto): EventResponse {
        return EventResponse(
            id = event.id,
            name = event.name,
            startsAt = event.startsAt,
            saleOpensAt = event.saleOpensAt,
            status = event.status.name,
        )
    }
}
