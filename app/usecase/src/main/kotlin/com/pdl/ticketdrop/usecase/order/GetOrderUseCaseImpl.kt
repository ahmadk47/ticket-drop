package com.pdl.ticketdrop.usecase.order

import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.dto.order.OrderDto
import com.pdl.ticketdrop.usecase.lookup.Lookups
import com.pdl.ticketdrop.usecase.order.request.GetOrderUseCaseReq
import com.pdl.ticketdrop.usecase.order.response.GetOrderUseCaseRes

class GetOrderUseCaseImpl(private val orderDao: OrderDao) : GetOrderUseCase {

    override fun execute(request: GetOrderUseCaseReq): GetOrderUseCaseRes {
        val order: OrderDto = Lookups.requireOrder(orderDao, request.orderId)
        return GetOrderUseCaseRes(order)
    }
}
