package com.pdl.ticketdrop.dto.payment

import java.math.BigDecimal

data class PaymentRequestDto(
    val orderId: Long,
    val amount: BigDecimal,
    val currency: String,
    val customerRef: String,
)
