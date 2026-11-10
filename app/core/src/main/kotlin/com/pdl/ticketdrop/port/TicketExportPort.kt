package com.pdl.ticketdrop.port

import com.pdl.ticketdrop.dto.ticket.ETicketDto

interface TicketExportPort {
    fun export(tickets: List<ETicketDto>)
}
