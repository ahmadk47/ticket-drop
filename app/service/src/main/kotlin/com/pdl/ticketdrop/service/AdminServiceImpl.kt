package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.dto.admin.EventStatsDto
import com.pdl.ticketdrop.dto.integration.IntegrationLogEntryDto
import com.pdl.ticketdrop.usecase.admin.GetEventStatsUseCase
import com.pdl.ticketdrop.usecase.admin.ListIntegrationLogUseCase
import com.pdl.ticketdrop.usecase.admin.request.GetEventStatsUseCaseReq
import com.pdl.ticketdrop.usecase.admin.request.ListIntegrationLogUseCaseReq
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class AdminServiceImpl(
    private val getEventStatsUseCase: GetEventStatsUseCase,
    private val listIntegrationLogUseCase: ListIntegrationLogUseCase,
) : AdminService {

    @Transactional(readOnly = true)
    override fun eventStats(eventId: Long): EventStatsDto {
        return getEventStatsUseCase.execute(GetEventStatsUseCaseReq(eventId)).stats
    }

    @Transactional(readOnly = true)
    override fun integrationLog(limit: Int): List<IntegrationLogEntryDto> {
        return listIntegrationLogUseCase.execute(ListIntegrationLogUseCaseReq(limit)).entries
    }
}
