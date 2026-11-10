package com.pdl.ticketdrop.port

import com.pdl.ticketdrop.dto.admin.AttendanceLineDto

interface AttendanceExportPort {
    /** Sends the attendance list of an event to the venue. */
    fun export(eventId: Long, lines: List<AttendanceLineDto>)
}
