package com.pdl.ticketdrop.fakedao.seat

import com.pdl.ticketdrop.dao.EventSeatDao
import com.pdl.ticketdrop.dto.seat.EventSeatDto
import com.pdl.ticketdrop.dto.seat.SeatHoldDto
import com.pdl.ticketdrop.enums.SeatStatus
import java.time.Instant

class FakeEventSeatDao(vararg initialSeats: EventSeatDto) : EventSeatDao {
    private val seats = LinkedHashMap<Long, EventSeatDto>()
    private val holds = HashMap<Long, SeatHoldDto>()

    init {
        for (seat: EventSeatDto in initialSeats) {
            seats[seat.id] = seat
        }
    }

    override fun findByEvent(eventId: Long): List<EventSeatDto> {
        val result = ArrayList<EventSeatDto>()
        for (seat: EventSeatDto in seats.values) {
            if (seat.eventId == eventId) {
                result.add(seat)
            }
        }
        result.sortBy { seat -> seat.id }
        return result
    }

    override fun findByIds(eventId: Long, ids: Collection<Long>): List<EventSeatDto> {
        val result = ArrayList<EventSeatDto>()
        for (seat: EventSeatDto in findByEvent(eventId)) {
            if (ids.contains(seat.id)) {
                result.add(seat)
            }
        }
        return result
    }

    override fun tryHold(eventId: Long, eventSeatId: Long, hold: SeatHoldDto): Boolean {
        val seat: EventSeatDto? = seats[eventSeatId]
        if (seat == null || seat.eventId != eventId || seat.status != SeatStatus.FREE) {
            return false
        }
        seats[eventSeatId] = seat.copy(status = SeatStatus.HELD)
        holds[eventSeatId] = hold
        return true
    }

    override fun markSoldForOrder(orderId: Long): Int {
        val seatIds: List<Long> = heldBy(orderId)
        for (id: Long in seatIds) {
            seats[id] = seats.getValue(id).copy(status = SeatStatus.SOLD)
        }
        return seatIds.size
    }

    override fun releaseForOrder(orderId: Long): Int {
        val seatIds: List<Long> = heldBy(orderId)
        for (id: Long in seatIds) {
            seats[id] = seats.getValue(id).copy(status = SeatStatus.FREE)
            holds.remove(id)
        }
        return seatIds.size
    }

    override fun findOrderIdsWithExpiredHolds(now: Instant): List<Long> {
        val orderIds = LinkedHashSet<Long>()
        for ((seatId, hold) in holds) {
            if (seats.getValue(seatId).status == SeatStatus.HELD && hold.expiresAt.isBefore(now)) {
                orderIds.add(hold.orderId)
            }
        }
        return ArrayList(orderIds)
    }

    override fun countByStatus(eventId: Long): Map<SeatStatus, Long> {
        val counts = HashMap<SeatStatus, Long>()
        for (seat: EventSeatDto in findByEvent(eventId)) {
            val current: Long = counts.getOrDefault(seat.status, 0L)
            counts[seat.status] = current + 1
        }
        return counts
    }

    fun statusOf(id: Long): SeatStatus {
        return seats.getValue(id).status
    }

    fun holdOf(id: Long): SeatHoldDto? {
        return holds[id]
    }

    private fun heldBy(orderId: Long): List<Long> {
        val seatIds = ArrayList<Long>()
        for ((seatId, hold) in holds) {
            if (hold.orderId == orderId && seats.getValue(seatId).status == SeatStatus.HELD) {
                seatIds.add(seatId)
            }
        }
        return seatIds
    }
}
