package com.pdl.ticketdrop.dao.hibernate.seat

import com.pdl.ticketdrop.dao.EventSeatDao
import com.pdl.ticketdrop.dao.hibernate.repository.EventSeatRepository
import com.pdl.ticketdrop.dto.seat.EventSeatDto
import com.pdl.ticketdrop.dto.seat.SeatHoldDto
import com.pdl.ticketdrop.entities.TD_EventSeat
import com.pdl.ticketdrop.enums.SeatStatus
import org.springframework.stereotype.Component
import java.time.Instant

@Component
class EventSeatHibernateDao(
    private val eventSeatRepository: EventSeatRepository,
    private val eventSeatEntityMapper: EventSeatEntityMapper,
) : EventSeatDao {

    override fun findByEvent(eventId: Long): List<EventSeatDto> {
        return toDtos(eventSeatRepository.findByEventWithSeat(eventId))
    }

    override fun findByIds(eventId: Long, ids: Collection<Long>): List<EventSeatDto> {
        if (ids.isEmpty()) {
            return emptyList()
        }
        return toDtos(eventSeatRepository.findByEventAndIdsWithSeat(eventId, ids))
    }

    override fun tryHold(eventId: Long, eventSeatId: Long, hold: SeatHoldDto): Boolean {
        val updatedRows: Int = eventSeatRepository.holdIfFree(eventId, eventSeatId, hold.orderId, hold.customerRef, hold.expiresAt)
        return updatedRows == 1
    }

    override fun markSoldForOrder(orderId: Long): Int {
        return eventSeatRepository.markSoldForOrder(orderId)
    }

    override fun releaseForOrder(orderId: Long): Int {
        return eventSeatRepository.releaseForOrder(orderId)
    }

    override fun findOrderIdsWithExpiredHolds(now: Instant): List<Long> {
        return eventSeatRepository.findOrderIdsWithExpiredHolds(now)
    }

    override fun countByStatus(eventId: Long): Map<SeatStatus, Long> {
        val counts = HashMap<SeatStatus, Long>()
        for (row: Array<Any> in eventSeatRepository.countByStatus(eventId)) {
            val status: SeatStatus = SeatStatus.valueOf(row[0] as String)
            val count: Long = (row[1] as Number).toLong()
            counts[status] = count
        }
        return counts
    }

    private fun toDtos(entities: List<TD_EventSeat>): List<EventSeatDto> {
        val seats = ArrayList<EventSeatDto>()
        for (entity: TD_EventSeat in entities) {
            seats.add(eventSeatEntityMapper.toDto(entity))
        }
        return seats
    }
}
