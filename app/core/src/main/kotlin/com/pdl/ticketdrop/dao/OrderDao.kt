package com.pdl.ticketdrop.dao

import com.pdl.ticketdrop.dto.order.NewOrderDto
import com.pdl.ticketdrop.dto.order.OrderDto
import java.time.Instant

interface OrderDao {
    fun create(order: NewOrderDto, createdAt: Instant): Long
    fun findById(id: Long): OrderDto?
}
