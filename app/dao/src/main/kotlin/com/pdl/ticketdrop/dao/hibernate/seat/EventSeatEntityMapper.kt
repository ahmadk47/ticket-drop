package com.pdl.ticketdrop.dao.hibernate.seat

import com.pdl.ticketdrop.dto.seat.EventSeatDto
import com.pdl.ticketdrop.entities.EventSeatEntity
import com.pdl.ticketdrop.enums.SeatStatus
import org.springframework.stereotype.Component

@Component
class EventSeatEntityMapper {

    fun toDto(entity: EventSeatEntity): EventSeatDto {
        val seat = requireNotNull(entity.seat) { "event_seat ${entity.id} has no seat" }
        val section = requireNotNull(seat.section) { "seat ${seat.id} has no section" }
        return EventSeatDto(
            id = entity.id!!,
            eventId = entity.eventId,
            section = section.name,
            rowLabel = seat.rowLabel,
            seatNumber = seat.seatNumber,
            priceTier = section.priceTier,
            status = SeatStatus.valueOf(entity.status),
        )
    }
}
