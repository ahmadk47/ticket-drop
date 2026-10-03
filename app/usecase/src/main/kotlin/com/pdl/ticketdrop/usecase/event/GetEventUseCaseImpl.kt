package com.pdl.ticketdrop.usecase.event

import com.pdl.ticketdrop.dao.EventDao
import com.pdl.ticketdrop.exception.NotFoundException
import com.pdl.ticketdrop.usecase.event.request.GetEventUseCaseReq
import com.pdl.ticketdrop.usecase.event.response.GetEventUseCaseRes

class GetEventUseCaseImpl(private val eventDao: EventDao) : GetEventUseCase {
    override fun execute(request: GetEventUseCaseReq): GetEventUseCaseRes {
        val event = eventDao.findById(request.eventId)
            ?: throw NotFoundException("Event ${request.eventId} not found")
        return GetEventUseCaseRes(event)
    }
}
