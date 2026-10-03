package com.pdl.ticketdrop.dto.seat

import com.pdl.ticketdrop.enums.SeatStatus

data class EventSeatDto(
    val id: Long,
    val eventId: Long,
    val section: String,
    val rowLabel: String,
    val seatNumber: Int,
    val priceTier: String,
    val status: SeatStatus,
)
