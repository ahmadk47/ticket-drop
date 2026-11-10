package com.pdl.ticketdrop.usecase.payment.request

data class FailPurchaseUseCaseReq(val orderId: Long, val reason: String)
