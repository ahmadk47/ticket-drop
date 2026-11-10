package com.pdl.ticketdrop.usecase.admin

import com.pdl.ticketdrop.usecase.admin.request.ExportAttendanceUseCaseReq
import com.pdl.ticketdrop.usecase.admin.response.ExportAttendanceUseCaseRes

interface ExportAttendanceUseCase {
    fun execute(request: ExportAttendanceUseCaseReq): ExportAttendanceUseCaseRes
}
