package com.pdl.ticketdrop.dao

import com.pdl.ticketdrop.dto.seat.EventSeatDto
import com.pdl.ticketdrop.dto.seat.SeatHoldDto

interface EventSeatDao {
    fun findByEvent(eventId: Long): List<EventSeatDto>
    fun findByIds(eventId: Long, ids: Collection<Long>): List<EventSeatDto>

    /** Atomically moves a FREE seat to HELD. Returns false when the seat is not FREE. */
    fun tryHold(eventId: Long, eventSeatId: Long, hold: SeatHoldDto): Boolean
}
