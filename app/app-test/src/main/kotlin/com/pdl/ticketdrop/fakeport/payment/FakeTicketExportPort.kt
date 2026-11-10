package com.pdl.ticketdrop.fakeport.payment

import com.pdl.ticketdrop.dto.ticket.ETicketDto
import com.pdl.ticketdrop.port.TicketExportPort

class FakeTicketExportPort : TicketExportPort {
    val exported = mutableListOf<ETicketDto>()

    override fun export(tickets: List<ETicketDto>) {
        exported += tickets
    }
}
