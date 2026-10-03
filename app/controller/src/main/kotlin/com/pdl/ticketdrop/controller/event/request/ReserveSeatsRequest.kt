package com.pdl.ticketdrop.controller.event.request

data class ReserveSeatsRequest(
    val seatIds: List<Long> = emptyList(),
    val customerRef: String = "",
)
