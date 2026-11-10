package com.pdl.ticketdrop.dao

import com.pdl.ticketdrop.dto.seat.EventSeatDto
import com.pdl.ticketdrop.dto.seat.SeatHoldDto
import com.pdl.ticketdrop.enums.SeatStatus
import java.time.Instant

interface EventSeatDao {
    fun findByEvent(eventId: Long): List<EventSeatDto>
    fun findByIds(eventId: Long, ids: Collection<Long>): List<EventSeatDto>

    /** Atomically moves a FREE seat to HELD. Returns false when the seat is not FREE. */
    fun tryHold(eventId: Long, eventSeatId: Long, hold: SeatHoldDto): Boolean

    /** HELD seats of the order become SOLD. Returns the number of seats changed. */
    fun markSoldForOrder(orderId: Long): Int

    /** HELD seats of the order become FREE and lose their hold. Returns the number of seats changed. */
    fun releaseForOrder(orderId: Long): Int

    /** Orders that still hold seats whose hold ran out before `now`. */
    fun findOrderIdsWithExpiredHolds(now: Instant): List<Long>

    fun countByStatus(eventId: Long): Map<SeatStatus, Long>
}
