package com.pdl.ticketdrop.dao

import com.pdl.ticketdrop.dto.seat.EventSeatDto
import com.pdl.ticketdrop.dto.seat.SeatHoldDto
import com.pdl.ticketdrop.enums.SeatStatus
import java.time.Instant

interface EventSeatDao {
    fun findByEvent(eventId: Long): List<EventSeatDto>
    fun findByIds(eventId: Long, ids: Collection<Long>): List<EventSeatDto>

    fun tryHold(eventId: Long, eventSeatId: Long, hold: SeatHoldDto): Boolean

    fun markSoldForOrder(orderId: Long): Int

    fun releaseForOrder(orderId: Long): Int

    fun findOrderIdsWithExpiredHolds(now: Instant): List<Long>

    fun countByStatus(eventId: Long): Map<SeatStatus, Long>
}
