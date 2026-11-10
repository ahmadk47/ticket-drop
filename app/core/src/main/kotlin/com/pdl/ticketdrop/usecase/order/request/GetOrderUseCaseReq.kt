package com.pdl.ticketdrop.usecase.order.request

/** requesterRef = username of the caller; only the order's owner may read it. */
data class GetOrderUseCaseReq(val orderId: Long, val requesterRef: String)
