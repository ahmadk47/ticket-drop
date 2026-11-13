package com.pdl.ticketdrop.usecase.event

import com.pdl.ticketdrop.dao.EventDao
import com.pdl.ticketdrop.dto.event.EventDto
import com.pdl.ticketdrop.usecase.event.response.ListEventsUseCaseRes

class ListEventsUseCaseImpl(private val eventDao: EventDao) : ListEventsUseCase {

    override fun execute(): ListEventsUseCaseRes {
        val events: List<EventDto> = eventDao.findAll()
        return ListEventsUseCaseRes(events)
    }
}
