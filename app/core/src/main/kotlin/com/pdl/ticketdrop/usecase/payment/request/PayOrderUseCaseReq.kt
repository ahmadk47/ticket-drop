package com.pdl.ticketdrop.usecase.payment.request

data class PayOrderUseCaseReq(val orderId: Long, val requesterRef: String, val promoCode: String? = null)
