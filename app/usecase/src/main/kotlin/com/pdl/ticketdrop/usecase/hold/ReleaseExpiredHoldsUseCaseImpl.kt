package com.pdl.ticketdrop.usecase.hold

import com.pdl.ticketdrop.dao.EventSeatDao
import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.enums.OrderStatus
import com.pdl.ticketdrop.usecase.hold.response.ReleaseExpiredHoldsUseCaseRes
import java.time.Clock

class ReleaseExpiredHoldsUseCaseImpl(
    private val orderDao: OrderDao,
    private val eventSeatDao: EventSeatDao,
    private val clock: Clock,
) : ReleaseExpiredHoldsUseCase {

    override fun execute(): ReleaseExpiredHoldsUseCaseRes {
        val now = clock.instant()
        val expired = eventSeatDao.findOrderIdsWithExpiredHolds(now).filter { orderId ->
            orderDao.updateStatus(orderId, OrderStatus.PENDING_PAYMENT, OrderStatus.EXPIRED, null, now)
        }
        expired.forEach(eventSeatDao::releaseForOrder)
        return ReleaseExpiredHoldsUseCaseRes(expired)
    }
}
