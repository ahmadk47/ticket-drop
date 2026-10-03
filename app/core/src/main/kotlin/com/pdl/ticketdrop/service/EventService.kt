package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.dto.event.EventDto
import com.pdl.ticketdrop.dto.seat.EventSeatDto

interface EventService {
    fun listEvents(): List<EventDto>
    fun getEvent(eventId: Long): EventDto
    fun getSeats(eventId: Long): List<EventSeatDto>
}
