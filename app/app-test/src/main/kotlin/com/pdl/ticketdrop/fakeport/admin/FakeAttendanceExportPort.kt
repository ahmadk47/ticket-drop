package com.pdl.ticketdrop.fakeport.admin

import com.pdl.ticketdrop.dto.admin.AttendanceLineDto
import com.pdl.ticketdrop.port.AttendanceExportPort

class FakeAttendanceExportPort : AttendanceExportPort {
    val exports = mutableMapOf<Long, List<AttendanceLineDto>>()

    override fun export(eventId: Long, lines: List<AttendanceLineDto>) {
        exports[eventId] = lines
    }
}
