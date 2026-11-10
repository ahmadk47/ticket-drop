package com.pdl.ticketdrop.launcher.config

import com.pdl.ticketdrop.dao.EventSeatDao
import com.pdl.ticketdrop.dao.IntegrationLogDao
import com.pdl.ticketdrop.port.AttendanceExportPort
import com.pdl.ticketdrop.usecase.admin.ExportAttendanceUseCase
import com.pdl.ticketdrop.usecase.admin.ExportAttendanceUseCaseImpl
import com.pdl.ticketdrop.usecase.admin.GetEventStatsUseCase
import com.pdl.ticketdrop.usecase.admin.GetEventStatsUseCaseImpl
import com.pdl.ticketdrop.usecase.admin.ListIntegrationLogUseCase
import com.pdl.ticketdrop.usecase.admin.ListIntegrationLogUseCaseImpl
import com.pdl.ticketdrop.usecase.event.GetEventUseCase
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class AdminUseCaseConfig {

    @Bean
    fun getEventStatsUseCase(getEventUseCase: GetEventUseCase, eventSeatDao: EventSeatDao): GetEventStatsUseCase =
        GetEventStatsUseCaseImpl(getEventUseCase, eventSeatDao)

    @Bean
    fun listIntegrationLogUseCase(integrationLogDao: IntegrationLogDao): ListIntegrationLogUseCase =
        ListIntegrationLogUseCaseImpl(integrationLogDao)

    @Bean
    fun exportAttendanceUseCase(
        getEventUseCase: GetEventUseCase,
        eventSeatDao: EventSeatDao,
        attendanceExportPort: AttendanceExportPort,
    ): ExportAttendanceUseCase = ExportAttendanceUseCaseImpl(getEventUseCase, eventSeatDao, attendanceExportPort)
}
