package com.pdl.ticketdrop.controller.event.response

import java.math.BigDecimal
import java.time.Instant

data class ReservationResponse(
    val orderId: Long,
    val expiresAt: Instant,
    val totalAmount: BigDecimal,
    val currency: String,
)
