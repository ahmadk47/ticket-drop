package com.pdl.ticketdrop.usecase.admin

import com.pdl.ticketdrop.usecase.admin.request.GetEventStatsUseCaseReq
import com.pdl.ticketdrop.usecase.admin.response.GetEventStatsUseCaseRes

interface GetEventStatsUseCase {
    fun execute(request: GetEventStatsUseCaseReq): GetEventStatsUseCaseRes
}
