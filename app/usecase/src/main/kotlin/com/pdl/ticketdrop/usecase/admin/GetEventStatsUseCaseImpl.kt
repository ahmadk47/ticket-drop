package com.pdl.ticketdrop.usecase.admin

import com.pdl.ticketdrop.dao.EventSeatDao
import com.pdl.ticketdrop.dto.admin.EventStatsDto
import com.pdl.ticketdrop.enums.SeatStatus
import com.pdl.ticketdrop.usecase.admin.request.GetEventStatsUseCaseReq
import com.pdl.ticketdrop.usecase.admin.response.GetEventStatsUseCaseRes
import com.pdl.ticketdrop.usecase.event.GetEventUseCase
import com.pdl.ticketdrop.usecase.event.request.GetEventUseCaseReq

class GetEventStatsUseCaseImpl(
    private val getEventUseCase: GetEventUseCase,
    private val eventSeatDao: EventSeatDao,
) : GetEventStatsUseCase {

    override fun execute(request: GetEventStatsUseCaseReq): GetEventStatsUseCaseRes {
        getEventUseCase.execute(GetEventUseCaseReq(request.eventId))
        val counts = eventSeatDao.countByStatus(request.eventId)
        fun count(status: SeatStatus) = counts[status] ?: 0L
        return GetEventStatsUseCaseRes(EventStatsDto(request.eventId, count(SeatStatus.FREE), count(SeatStatus.HELD), count(SeatStatus.SOLD)))
    }
}
