package com.pdl.ticketdrop.fakedao.seat

import com.pdl.ticketdrop.dao.EventSeatDao
import com.pdl.ticketdrop.dto.seat.EventSeatDto
import com.pdl.ticketdrop.dto.seat.SeatHoldDto
import com.pdl.ticketdrop.enums.SeatStatus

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

    fun statusOf(id: Long): SeatStatus = seats.getValue(id).status
    fun holdOf(id: Long): SeatHoldDto? = holds[id]
}
