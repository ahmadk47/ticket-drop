package com.pdl.ticketdrop.usecase.payment

import com.pdl.ticketdrop.dao.EventSeatDao
import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.dto.seat.SeatEventDto
import com.pdl.ticketdrop.enums.OrderStatus
import com.pdl.ticketdrop.enums.SeatEventType
import com.pdl.ticketdrop.exception.NotFoundException
import com.pdl.ticketdrop.port.SeatEventPort
import com.pdl.ticketdrop.usecase.payment.request.FailPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.response.FailPurchaseUseCaseRes
import java.time.Clock

class FailPurchaseUseCaseImpl(
    private val orderDao: OrderDao,
    private val eventSeatDao: EventSeatDao,
    private val seatEventPort: SeatEventPort,
    private val clock: Clock,
) : FailPurchaseUseCase {

    override fun execute(request: FailPurchaseUseCaseReq): FailPurchaseUseCaseRes {
        val now = clock.instant()
        val order = orderDao.findById(request.orderId) ?: throw NotFoundException("Order ${request.orderId} not found")
        if (!orderDao.updateStatus(order.id, OrderStatus.PENDING_PAYMENT, OrderStatus.FAILED, null, now)) {
            return FailPurchaseUseCaseRes(applied = false)
        }

        eventSeatDao.releaseForOrder(order.id)
        seatEventPort.publish(SeatEventDto(order.eventId, order.items.map { it.eventSeatId }, SeatEventType.RELEASED, now))
        return FailPurchaseUseCaseRes(applied = true)
    }
}
