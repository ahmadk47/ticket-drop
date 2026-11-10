package com.pdl.ticketdrop.controller.event.request

/** The customer is the authenticated caller; it is not part of the payload. */
data class ReserveSeatsRequest(val seatIds: List<Long> = emptyList())
