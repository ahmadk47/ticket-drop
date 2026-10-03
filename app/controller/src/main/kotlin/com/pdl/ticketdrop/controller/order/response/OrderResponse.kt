package com.pdl.ticketdrop.controller.order.response

import java.math.BigDecimal
import java.time.Instant

data class OrderResponse(
    val id: Long,
    val eventId: Long,
    val customerRef: String,
    val status: String,
    val totalAmount: BigDecimal,
    val currency: String,
    val seatIds: List<Long>,
    val createdAt: Instant,
)
