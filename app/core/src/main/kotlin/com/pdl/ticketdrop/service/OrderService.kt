package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.dto.order.OrderDto

interface OrderService {
    fun getOrder(orderId: Long, requesterRef: String): OrderDto
}
