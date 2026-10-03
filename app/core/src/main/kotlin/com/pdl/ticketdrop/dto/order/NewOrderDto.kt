package com.pdl.ticketdrop.dto.order

import com.pdl.ticketdrop.dto.common.PriceDto

data class NewOrderDto(
    val eventId: Long,
    val customerRef: String,
    val total: PriceDto,
    val items: List<OrderItemDto>,
)
