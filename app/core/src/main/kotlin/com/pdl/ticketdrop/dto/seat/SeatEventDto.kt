package com.pdl.ticketdrop.dto.seat

import com.pdl.ticketdrop.enums.SeatEventType
import java.time.Instant

data class SeatEventDto(
    val eventId: Long,
    val eventSeatIds: List<Long>,
    val type: SeatEventType,
    val occurredAt: Instant,
)
