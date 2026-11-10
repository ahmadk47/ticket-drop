package com.pdl.ticketdrop.usecase.payment.response

/** applied = false when the order was no longer waiting for payment (duplicate or late message). */
data class ConfirmPurchaseUseCaseRes(val applied: Boolean, val ticketCount: Int)
