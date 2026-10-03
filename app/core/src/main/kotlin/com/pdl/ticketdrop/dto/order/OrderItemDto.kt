package com.pdl.ticketdrop.dto.order

import java.math.BigDecimal

data class OrderItemDto(val eventSeatId: Long, val price: BigDecimal)
