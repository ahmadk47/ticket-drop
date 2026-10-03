package com.pdl.ticketdrop.dto.event

import com.pdl.ticketdrop.enums.EventStatus
import java.time.Instant

data class EventDto(
    val id: Long,
    val venueId: Long,
    val name: String,
    val startsAt: Instant,
    val saleOpensAt: Instant,
    val status: EventStatus,
)
