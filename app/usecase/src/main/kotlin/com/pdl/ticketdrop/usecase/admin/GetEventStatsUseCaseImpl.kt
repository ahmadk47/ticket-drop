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

        val counts: Map<SeatStatus, Long> = eventSeatDao.countByStatus(request.eventId)
        val free: Long = countOf(counts, SeatStatus.FREE)
        val held: Long = countOf(counts, SeatStatus.HELD)
        val sold: Long = countOf(counts, SeatStatus.SOLD)

        return GetEventStatsUseCaseRes(EventStatsDto(request.eventId, free, held, sold))
    }

    private fun countOf(counts: Map<SeatStatus, Long>, status: SeatStatus): Long {
        val count: Long? = counts[status]
        if (count == null) {
            return 0L
        }
        return count
    }
}
