package com.pdl.ticketdrop.controller.order.response

import java.math.BigDecimal

data class PaymentAcceptedResponse(val orderId: Long, val status: String, val chargedAmount: BigDecimal, val currency: String)
