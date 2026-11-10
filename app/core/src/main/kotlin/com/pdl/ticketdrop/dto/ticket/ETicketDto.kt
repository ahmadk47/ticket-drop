package com.pdl.ticketdrop.dto.ticket

data class ETicketDto(
    val code: String,
    val orderId: Long,
    val eventId: Long,
    val eventSeatId: Long,
    val section: String,
    val rowLabel: String,
    val seatNumber: Int,
    val customerRef: String,
)
