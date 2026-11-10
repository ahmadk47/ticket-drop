package com.pdl.ticketdrop.dto.payment

import com.pdl.ticketdrop.enums.PaymentOutcome

data class PaymentResultDto(
    val orderId: Long,
    val outcome: PaymentOutcome,
    val paymentRef: String?,
)
