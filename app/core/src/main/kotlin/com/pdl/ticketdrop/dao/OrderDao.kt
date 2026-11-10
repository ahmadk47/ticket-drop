package com.pdl.ticketdrop.dao

import com.pdl.ticketdrop.dto.order.NewOrderDto
import com.pdl.ticketdrop.dto.order.OrderDto
import com.pdl.ticketdrop.enums.OrderStatus
import java.time.Instant

interface OrderDao {
    fun create(order: NewOrderDto, createdAt: Instant): Long
    fun findById(id: Long): OrderDto?

    /** Moves the order from `from` to `to`. Returns false (and changes nothing) if it is not in `from`. */
    fun updateStatus(orderId: Long, from: OrderStatus, to: OrderStatus, paymentRef: String?, at: Instant): Boolean
}
