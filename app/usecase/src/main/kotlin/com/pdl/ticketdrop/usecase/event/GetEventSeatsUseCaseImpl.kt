package com.pdl.ticketdrop.usecase.event

import com.pdl.ticketdrop.dao.EventSeatDao
import com.pdl.ticketdrop.usecase.event.request.GetEventSeatsUseCaseReq
import com.pdl.ticketdrop.usecase.event.request.GetEventUseCaseReq
import com.pdl.ticketdrop.usecase.event.response.GetEventSeatsUseCaseRes

class GetEventSeatsUseCaseImpl(
    private val getEventUseCase: GetEventUseCase,
    private val eventSeatDao: EventSeatDao,
) : GetEventSeatsUseCase {

    override fun execute(request: GetEventSeatsUseCaseReq): GetEventSeatsUseCaseRes {
        getEventUseCase.execute(GetEventUseCaseReq(request.eventId))
        return GetEventSeatsUseCaseRes(eventSeatDao.findByEvent(request.eventId))
    }
}
