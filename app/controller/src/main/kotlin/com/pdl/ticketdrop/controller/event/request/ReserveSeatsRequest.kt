package com.pdl.ticketdrop.controller.event.request

data class ReserveSeatsRequest(val customerRef: String = "", val seatIds: List<Long> = emptyList())
