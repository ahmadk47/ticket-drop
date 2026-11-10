package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.dto.admin.EventStatsDto
import com.pdl.ticketdrop.dto.integration.IntegrationLogEntryDto
import com.pdl.ticketdrop.usecase.admin.ExportAttendanceUseCase
import com.pdl.ticketdrop.usecase.admin.GetEventStatsUseCase
import com.pdl.ticketdrop.usecase.admin.ListIntegrationLogUseCase
import com.pdl.ticketdrop.usecase.admin.request.ExportAttendanceUseCaseReq
import com.pdl.ticketdrop.usecase.admin.request.GetEventStatsUseCaseReq
import com.pdl.ticketdrop.usecase.admin.request.ListIntegrationLogUseCaseReq
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class AdminServiceImpl(
    private val getEventStatsUseCase: GetEventStatsUseCase,
    private val listIntegrationLogUseCase: ListIntegrationLogUseCase,
    private val exportAttendanceUseCase: ExportAttendanceUseCase,
) : AdminService {

    @Transactional(readOnly = true)
    override fun eventStats(eventId: Long): EventStatsDto = getEventStatsUseCase.execute(GetEventStatsUseCaseReq(eventId)).stats

    @Transactional(readOnly = true)
    override fun integrationLog(limit: Int): List<IntegrationLogEntryDto> =
        listIntegrationLogUseCase.execute(ListIntegrationLogUseCaseReq(limit)).entries

    @Transactional(readOnly = true)
    override fun exportAttendance(eventId: Long): Int = exportAttendanceUseCase.execute(ExportAttendanceUseCaseReq(eventId)).exportedLines
}
