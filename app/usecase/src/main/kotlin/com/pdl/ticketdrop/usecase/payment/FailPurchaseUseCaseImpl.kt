package com.pdl.ticketdrop.usecase.payment

import com.pdl.ticketdrop.dao.EventSeatDao
import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.dto.order.OrderDto
import com.pdl.ticketdrop.enums.OrderStatus
import com.pdl.ticketdrop.usecase.lookup.Lookups
import com.pdl.ticketdrop.usecase.payment.request.FailPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.response.FailPurchaseUseCaseRes
import java.time.Clock
import java.time.Instant

class FailPurchaseUseCaseImpl(
    private val orderDao: OrderDao,
    private val eventSeatDao: EventSeatDao,
    private val clock: Clock,
) : FailPurchaseUseCase {

    override fun execute(request: FailPurchaseUseCaseReq): FailPurchaseUseCaseRes {
        val now: Instant = clock.instant()
        val order: OrderDto = Lookups.requireOrder(orderDao, request.orderId)

        val changed: Boolean = orderDao.updateStatus(order.id, OrderStatus.PENDING_PAYMENT, OrderStatus.FAILED, null, now)
        if (!changed) {
            return FailPurchaseUseCaseRes(false)
        }

        eventSeatDao.releaseForOrder(order.id)
        return FailPurchaseUseCaseRes(true)
    }
}
