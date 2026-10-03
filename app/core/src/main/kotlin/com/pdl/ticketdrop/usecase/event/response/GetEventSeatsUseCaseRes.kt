package com.pdl.ticketdrop.usecase.event.response

import com.pdl.ticketdrop.dto.seat.EventSeatDto

data class GetEventSeatsUseCaseRes(val seats: List<EventSeatDto>)
