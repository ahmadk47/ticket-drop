package com.pdl.ticketdrop.fakeport.payment

import com.pdl.ticketdrop.dto.seat.SeatEventDto
import com.pdl.ticketdrop.port.SeatEventPort

class FakeSeatEventPort : SeatEventPort {
    val events = mutableListOf<SeatEventDto>()

    override fun publish(event: SeatEventDto) {
        events += event
    }
}
