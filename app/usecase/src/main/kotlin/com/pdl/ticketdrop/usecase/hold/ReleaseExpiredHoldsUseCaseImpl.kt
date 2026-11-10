package com.pdl.ticketdrop.usecase.hold

import com.pdl.ticketdrop.dao.EventSeatDao
import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.dto.seat.SeatEventDto
import com.pdl.ticketdrop.enums.OrderStatus
import com.pdl.ticketdrop.enums.SeatEventType
import com.pdl.ticketdrop.port.SeatEventPort
import com.pdl.ticketdrop.usecase.hold.response.ReleaseExpiredHoldsUseCaseRes
import java.time.Clock

class ReleaseExpiredHoldsUseCaseImpl(
    private val orderDao: OrderDao,
    private val eventSeatDao: EventSeatDao,
    private val seatEventPort: SeatEventPort,
    private val clock: Clock,
) : ReleaseExpiredHoldsUseCase {

    override fun execute(): ReleaseExpiredHoldsUseCaseRes {
        val now = clock.instant()
        val expired = eventSeatDao.findOrderIdsWithExpiredHolds(now).filter { orderId ->
            // Conditional: an order paid a moment ago keeps its seats.
            orderDao.updateStatus(orderId, OrderStatus.PENDING_PAYMENT, OrderStatus.EXPIRED, null, now)
        }
        expired.forEach { orderId ->
            val order = orderDao.findById(orderId) ?: return@forEach
            eventSeatDao.releaseForOrder(orderId)
            seatEventPort.publish(SeatEventDto(order.eventId, order.items.map { it.eventSeatId }, SeatEventType.RELEASED, now))
        }
        return ReleaseExpiredHoldsUseCaseRes(expired)
    }
}
