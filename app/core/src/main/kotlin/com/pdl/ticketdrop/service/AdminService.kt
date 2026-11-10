package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.dto.admin.EventStatsDto
import com.pdl.ticketdrop.dto.integration.IntegrationLogEntryDto

interface AdminService {
    fun eventStats(eventId: Long): EventStatsDto
    fun integrationLog(limit: Int): List<IntegrationLogEntryDto>
    fun exportAttendance(eventId: Long): Int
}
