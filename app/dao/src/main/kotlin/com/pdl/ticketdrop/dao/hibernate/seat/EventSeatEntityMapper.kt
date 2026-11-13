package com.pdl.ticketdrop.dao.hibernate.seat

import com.pdl.ticketdrop.dto.seat.EventSeatDto
import com.pdl.ticketdrop.entities.TD_EventSeat
import com.pdl.ticketdrop.entities.TD_Seat
import com.pdl.ticketdrop.entities.TD_VenueSection
import com.pdl.ticketdrop.enums.SeatStatus
import org.springframework.stereotype.Component

@Component
class EventSeatEntityMapper {

    fun toDto(entity: TD_EventSeat): EventSeatDto {
        val seat: TD_Seat? = entity.seat
        if (seat == null) {
            throw IllegalStateException("event_seat ${entity.id} has no seat")
        }
        val section: TD_VenueSection? = seat.section
        if (section == null) {
            throw IllegalStateException("seat ${seat.id} has no section")
        }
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
