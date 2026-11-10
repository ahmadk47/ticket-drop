package com.pdl.ticketdrop.usecase.order

import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.exception.NotFoundException
import com.pdl.ticketdrop.usecase.order.request.GetOrderUseCaseReq
import com.pdl.ticketdrop.usecase.order.response.GetOrderUseCaseRes

class GetOrderUseCaseImpl(private val orderDao: OrderDao) : GetOrderUseCase {
    override fun execute(request: GetOrderUseCaseReq): GetOrderUseCaseRes {
        // Someone else's order looks exactly like a missing one, so order ids can't be probed.
        val order = orderDao.findById(request.orderId)
            ?.takeIf { it.customerRef == request.requesterRef }
            ?: throw NotFoundException("Order ${request.orderId} not found")
        return GetOrderUseCaseRes(order)
    }
}
