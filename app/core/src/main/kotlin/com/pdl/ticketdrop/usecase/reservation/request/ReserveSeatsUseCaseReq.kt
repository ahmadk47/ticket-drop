package com.pdl.ticketdrop.usecase.reservation.request

data class ReserveSeatsUseCaseReq(
    val eventId: Long,
    val eventSeatIds: List<Long>,
    val customerRef: String,
)
