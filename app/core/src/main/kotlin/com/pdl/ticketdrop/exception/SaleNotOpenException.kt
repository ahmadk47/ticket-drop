package com.pdl.ticketdrop.exception

class SaleNotOpenException(val eventId: Long) : TicketDropException("Sale is not open for event $eventId")
