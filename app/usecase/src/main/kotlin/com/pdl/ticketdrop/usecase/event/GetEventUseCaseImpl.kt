package com.pdl.ticketdrop.usecase.event

import com.pdl.ticketdrop.dao.EventDao
import com.pdl.ticketdrop.usecase.event.request.GetEventUseCaseReq
import com.pdl.ticketdrop.usecase.event.response.GetEventUseCaseRes
import com.pdl.ticketdrop.usecase.lookup.requireEvent

class GetEventUseCaseImpl(private val eventDao: EventDao) : GetEventUseCase {
    override fun execute(request: GetEventUseCaseReq): GetEventUseCaseRes {
        return GetEventUseCaseRes(eventDao.requireEvent(request.eventId))
    }
}
