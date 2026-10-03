package com.pdl.ticketdrop.controller.event.response

data class SeatResponse(
    val id: Long,
    val section: String,
    val row: String,
    val number: Int,
    val priceTier: String,
    val status: String,
)
