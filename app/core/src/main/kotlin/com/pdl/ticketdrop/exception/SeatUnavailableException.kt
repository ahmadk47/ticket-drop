package com.pdl.ticketdrop.exception

class SeatUnavailableException(val eventSeatIds: List<Long>) :
    TicketDropException("Seats not available: $eventSeatIds")
