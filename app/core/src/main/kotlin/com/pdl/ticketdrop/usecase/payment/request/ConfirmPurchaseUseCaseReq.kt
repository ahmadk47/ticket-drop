package com.pdl.ticketdrop.usecase.payment.request

data class ConfirmPurchaseUseCaseReq(val orderId: Long, val paymentRef: String)
