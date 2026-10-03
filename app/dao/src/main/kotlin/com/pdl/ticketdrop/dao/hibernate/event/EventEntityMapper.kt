package com.pdl.ticketdrop.dao.hibernate.event

import com.pdl.ticketdrop.dto.event.EventDto
import com.pdl.ticketdrop.entities.EventEntity
import com.pdl.ticketdrop.enums.EventStatus
import org.springframework.stereotype.Component

@Component
class EventEntityMapper {

    fun toDto(entity: EventEntity) = EventDto(
        id = entity.id!!,
        venueId = entity.venueId,
        name = entity.name,
        startsAt = entity.startsAt,
        saleOpensAt = entity.saleOpensAt,
        status = EventStatus.valueOf(entity.status),
    )
}
