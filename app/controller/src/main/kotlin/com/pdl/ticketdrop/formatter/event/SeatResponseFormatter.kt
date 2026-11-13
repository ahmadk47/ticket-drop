package com.pdl.ticketdrop.formatter.event

import com.pdl.ticketdrop.controller.event.response.SeatResponse
import com.pdl.ticketdrop.dto.seat.EventSeatDto
import org.springframework.stereotype.Component

@Component
class SeatResponseFormatter {

    fun format(seat: EventSeatDto): SeatResponse {
        return SeatResponse(
            id = seat.id,
            section = seat.section,
            row = seat.rowLabel,
            number = seat.seatNumber,
            priceTier = seat.priceTier,
            status = seat.status.name,
        )
    }
}
