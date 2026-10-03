package com.pdl.ticketdrop.usecase.order

import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.exception.NotFoundException
import com.pdl.ticketdrop.usecase.order.request.GetOrderUseCaseReq
import com.pdl.ticketdrop.usecase.order.response.GetOrderUseCaseRes

class GetOrderUseCaseImpl(private val orderDao: OrderDao) : GetOrderUseCase {
    override fun execute(request: GetOrderUseCaseReq): GetOrderUseCaseRes {
        val order = orderDao.findById(request.orderId)
            ?: throw NotFoundException("Order ${request.orderId} not found")
        return GetOrderUseCaseRes(order)
    }
}
