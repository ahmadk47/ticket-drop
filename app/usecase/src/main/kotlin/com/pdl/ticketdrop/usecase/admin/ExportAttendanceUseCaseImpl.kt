package com.pdl.ticketdrop.usecase.admin

import com.pdl.ticketdrop.dao.EventSeatDao
import com.pdl.ticketdrop.dto.admin.AttendanceLineDto
import com.pdl.ticketdrop.enums.SeatStatus
import com.pdl.ticketdrop.port.AttendanceExportPort
import com.pdl.ticketdrop.usecase.admin.request.ExportAttendanceUseCaseReq
import com.pdl.ticketdrop.usecase.admin.response.ExportAttendanceUseCaseRes
import com.pdl.ticketdrop.usecase.event.GetEventUseCase
import com.pdl.ticketdrop.usecase.event.request.GetEventUseCaseReq

class ExportAttendanceUseCaseImpl(
    private val getEventUseCase: GetEventUseCase,
    private val eventSeatDao: EventSeatDao,
    private val attendanceExportPort: AttendanceExportPort,
) : ExportAttendanceUseCase {

    override fun execute(request: ExportAttendanceUseCaseReq): ExportAttendanceUseCaseRes {
        getEventUseCase.execute(GetEventUseCaseReq(request.eventId))
        val lines = eventSeatDao.findByEvent(request.eventId)
            .filter { it.status == SeatStatus.SOLD }
            .map { AttendanceLineDto(it.section, it.rowLabel, it.seatNumber) }
        attendanceExportPort.export(request.eventId, lines)
        return ExportAttendanceUseCaseRes(lines.size)
    }
}
