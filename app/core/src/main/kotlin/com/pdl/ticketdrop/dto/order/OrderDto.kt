package com.pdl.ticketdrop.dto.order

import com.pdl.ticketdrop.dto.common.PriceDto
import com.pdl.ticketdrop.enums.OrderStatus
import java.time.Instant

data class OrderDto(
    val id: Long,
    val eventId: Long,
    val customerRef: String,
    val status: OrderStatus,
    val total: PriceDto,
    val items: List<OrderItemDto>,
    val createdAt: Instant,
)
