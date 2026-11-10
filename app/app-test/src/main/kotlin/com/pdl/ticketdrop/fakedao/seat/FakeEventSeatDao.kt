package com.pdl.ticketdrop.fakedao.seat

import com.pdl.ticketdrop.dao.EventSeatDao
import com.pdl.ticketdrop.dto.seat.EventSeatDto
import com.pdl.ticketdrop.dto.seat.SeatHoldDto
import com.pdl.ticketdrop.enums.SeatStatus
import java.time.Instant

class FakeEventSeatDao(vararg seats: EventSeatDto) : EventSeatDao {
    private val seats = seats.associateBy { it.id }.toMutableMap()
    private val holds = mutableMapOf<Long, SeatHoldDto>()

    override fun findByEvent(eventId: Long): List<EventSeatDto> =
        seats.values.filter { it.eventId == eventId }.sortedBy { it.id }

    override fun findByIds(eventId: Long, ids: Collection<Long>): List<EventSeatDto> =
        findByEvent(eventId).filter { it.id in ids }

    override fun tryHold(eventId: Long, eventSeatId: Long, hold: SeatHoldDto): Boolean {
        val seat = seats[eventSeatId] ?: return false
        if (seat.eventId != eventId || seat.status != SeatStatus.FREE) return false
        seats[eventSeatId] = seat.copy(status = SeatStatus.HELD)
        holds[eventSeatId] = hold
        return true
    }

    override fun markSoldForOrder(orderId: Long): Int = heldBy(orderId).onEach { id ->
        seats[id] = seats.getValue(id).copy(status = SeatStatus.SOLD)
    }.size

    override fun releaseForOrder(orderId: Long): Int = heldBy(orderId).onEach { id ->
        seats[id] = seats.getValue(id).copy(status = SeatStatus.FREE)
        holds.remove(id)
    }.size

    private fun heldBy(orderId: Long): List<Long> =
        holds.filter { (id, hold) -> hold.orderId == orderId && seats.getValue(id).status == SeatStatus.HELD }.keys.toList()

    override fun findOrderIdsWithExpiredHolds(now: Instant): List<Long> =
        holds.filter { (id, hold) -> seats.getValue(id).status == SeatStatus.HELD && hold.expiresAt.isBefore(now) }
            .values.map { it.orderId }.distinct()

    override fun countByStatus(eventId: Long): Map<SeatStatus, Long> =
        findByEvent(eventId).groupingBy { it.status }.eachCount().mapValues { it.value.toLong() }

    fun statusOf(id: Long): SeatStatus = seats.getValue(id).status
    fun holdOf(id: Long): SeatHoldDto? = holds[id]
}
