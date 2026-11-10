package com.pdl.ticketdrop.dao.hibernate.seat

import com.pdl.ticketdrop.dao.EventSeatDao
import com.pdl.ticketdrop.dao.hibernate.repository.EventSeatRepository
import com.pdl.ticketdrop.dto.seat.EventSeatDto
import com.pdl.ticketdrop.dto.seat.SeatHoldDto
import com.pdl.ticketdrop.enums.SeatStatus
import org.springframework.stereotype.Component
import java.time.Instant

@Component
class EventSeatHibernateDao(
    private val eventSeatRepository: EventSeatRepository,
    private val eventSeatEntityMapper: EventSeatEntityMapper,
) : EventSeatDao {

    override fun findByEvent(eventId: Long): List<EventSeatDto> =
        eventSeatRepository.findByEventWithSeat(eventId).map(eventSeatEntityMapper::toDto)

    override fun findByIds(eventId: Long, ids: Collection<Long>): List<EventSeatDto> =
        if (ids.isEmpty()) emptyList()
        else eventSeatRepository.findByEventAndIdsWithSeat(eventId, ids).map(eventSeatEntityMapper::toDto)

    override fun tryHold(eventId: Long, eventSeatId: Long, hold: SeatHoldDto): Boolean =
        eventSeatRepository.holdIfFree(eventId, eventSeatId, hold.orderId, hold.customerRef, hold.expiresAt) == 1

    override fun markSoldForOrder(orderId: Long): Int = eventSeatRepository.markSoldForOrder(orderId)

    override fun releaseForOrder(orderId: Long): Int = eventSeatRepository.releaseForOrder(orderId)

    override fun findOrderIdsWithExpiredHolds(now: Instant): List<Long> = eventSeatRepository.findOrderIdsWithExpiredHolds(now)

    override fun countByStatus(eventId: Long): Map<SeatStatus, Long> =
        eventSeatRepository.countByStatus(eventId).associate { (status, count) -> SeatStatus.valueOf(status as String) to (count as Number).toLong() }
}
