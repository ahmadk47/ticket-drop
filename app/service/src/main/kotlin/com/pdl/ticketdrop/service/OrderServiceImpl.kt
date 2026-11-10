package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.dto.order.OrderDto
import com.pdl.ticketdrop.usecase.order.GetOrderUseCase
import com.pdl.ticketdrop.usecase.order.request.GetOrderUseCaseReq
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class OrderServiceImpl(private val getOrderUseCase: GetOrderUseCase) : OrderService {

    @Transactional(readOnly = true)
    override fun getOrder(orderId: Long, requesterRef: String): OrderDto =
        getOrderUseCase.execute(GetOrderUseCaseReq(orderId, requesterRef)).order
}
