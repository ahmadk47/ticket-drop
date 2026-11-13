package com.pdl.ticketdrop.usecase.hold

import com.pdl.ticketdrop.dao.EventSeatDao
import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.enums.OrderStatus
import com.pdl.ticketdrop.usecase.hold.response.ReleaseExpiredHoldsUseCaseRes
import java.time.Clock
import java.time.Instant

class ReleaseExpiredHoldsUseCaseImpl(
    private val orderDao: OrderDao,
    private val eventSeatDao: EventSeatDao,
    private val clock: Clock,
) : ReleaseExpiredHoldsUseCase {

    override fun execute(): ReleaseExpiredHoldsUseCaseRes {
        val now: Instant = clock.instant()
        val candidates: List<Long> = eventSeatDao.findOrderIdsWithExpiredHolds(now)

        val expired = ArrayList<Long>()
        for (orderId: Long in candidates) {
            val changed: Boolean = orderDao.updateStatus(orderId, OrderStatus.PENDING_PAYMENT, OrderStatus.EXPIRED, null, now)
            if (changed) {
                eventSeatDao.releaseForOrder(orderId)
                expired.add(orderId)
            }
        }
        return ReleaseExpiredHoldsUseCaseRes(expired)
    }
}
