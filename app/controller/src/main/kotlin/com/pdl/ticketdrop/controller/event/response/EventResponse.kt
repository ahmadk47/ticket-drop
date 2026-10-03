package com.pdl.ticketdrop.controller.event.response

import java.time.Instant

data class EventResponse(
    val id: Long,
    val name: String,
    val startsAt: Instant,
    val saleOpensAt: Instant,
    val status: String,
)
