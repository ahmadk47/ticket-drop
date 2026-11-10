package com.pdl.ticketdrop.usecase.order

import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.usecase.lookup.requireOwnedOrder
import com.pdl.ticketdrop.usecase.order.request.GetOrderUseCaseReq
import com.pdl.ticketdrop.usecase.order.response.GetOrderUseCaseRes

class GetOrderUseCaseImpl(private val orderDao: OrderDao) : GetOrderUseCase {
    override fun execute(request: GetOrderUseCaseReq): GetOrderUseCaseRes {
        return GetOrderUseCaseRes(orderDao.requireOwnedOrder(request.orderId, request.requesterRef))
    }
}
