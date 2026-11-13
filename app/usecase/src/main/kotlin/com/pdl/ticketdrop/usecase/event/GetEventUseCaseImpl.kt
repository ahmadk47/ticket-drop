package com.pdl.ticketdrop.usecase.event

import com.pdl.ticketdrop.dao.EventDao
import com.pdl.ticketdrop.dto.event.EventDto
import com.pdl.ticketdrop.usecase.event.request.GetEventUseCaseReq
import com.pdl.ticketdrop.usecase.event.response.GetEventUseCaseRes
import com.pdl.ticketdrop.usecase.lookup.Lookups

class GetEventUseCaseImpl(private val eventDao: EventDao) : GetEventUseCase {

    override fun execute(request: GetEventUseCaseReq): GetEventUseCaseRes {
        val event: EventDto = Lookups.requireEvent(eventDao, request.eventId)
        return GetEventUseCaseRes(event)
    }
}
