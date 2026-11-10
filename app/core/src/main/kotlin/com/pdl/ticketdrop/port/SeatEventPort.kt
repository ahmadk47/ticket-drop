package com.pdl.ticketdrop.port

import com.pdl.ticketdrop.dto.seat.SeatEventDto

interface SeatEventPort {
    fun publish(event: SeatEventDto)
}
