package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.dto.event.EventDto
import com.pdl.ticketdrop.dto.seat.EventSeatDto
import com.pdl.ticketdrop.usecase.event.GetEventSeatsUseCase
import com.pdl.ticketdrop.usecase.event.GetEventUseCase
import com.pdl.ticketdrop.usecase.event.ListEventsUseCase
import com.pdl.ticketdrop.usecase.event.request.GetEventSeatsUseCaseReq
import com.pdl.ticketdrop.usecase.event.request.GetEventUseCaseReq
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class EventServiceImpl(
    private val listEventsUseCase: ListEventsUseCase,
    private val getEventUseCase: GetEventUseCase,
    private val getEventSeatsUseCase: GetEventSeatsUseCase,
) : EventService {

    @Transactional(readOnly = true)
    override fun listEvents(): List<EventDto> {
        return listEventsUseCase.execute().events
    }

    @Transactional(readOnly = true)
    override fun getEvent(eventId: Long): EventDto {
        return getEventUseCase.execute(GetEventUseCaseReq(eventId)).event
    }

    @Transactional(readOnly = true)
    override fun getSeats(eventId: Long): List<EventSeatDto> {
        return getEventSeatsUseCase.execute(GetEventSeatsUseCaseReq(eventId)).seats
    }
}
