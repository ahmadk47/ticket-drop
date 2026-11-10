package com.pdl.ticketdrop.formatter.admin

import com.pdl.ticketdrop.controller.admin.response.AttendanceExportResponse
import com.pdl.ticketdrop.controller.admin.response.EventStatsResponse
import com.pdl.ticketdrop.controller.admin.response.IntegrationLogResponse
import com.pdl.ticketdrop.dto.admin.EventStatsDto
import com.pdl.ticketdrop.dto.integration.IntegrationLogEntryDto
import org.springframework.stereotype.Component

@Component
class AdminResponseFormatter {

    fun format(stats: EventStatsDto) = EventStatsResponse(stats.eventId, stats.free, stats.held, stats.sold, stats.total)

    fun format(entry: IntegrationLogEntryDto) = IntegrationLogResponse(
        entry.id, entry.createdAt, entry.channel, entry.direction.name, entry.payloadRef, entry.status.name, entry.error, entry.attempts,
    )

    fun formatExport(eventId: Long, lines: Int) = AttendanceExportResponse(eventId, lines)
}
