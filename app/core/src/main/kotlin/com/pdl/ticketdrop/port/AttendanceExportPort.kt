package com.pdl.ticketdrop.port

import com.pdl.ticketdrop.dto.admin.AttendanceLineDto

interface AttendanceExportPort {
    fun export(eventId: Long, lines: List<AttendanceLineDto>)
}
