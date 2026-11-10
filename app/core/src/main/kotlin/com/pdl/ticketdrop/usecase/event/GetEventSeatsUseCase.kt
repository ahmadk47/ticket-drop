package com.pdl.ticketdrop.usecase.event

import com.pdl.ticketdrop.usecase.event.request.GetEventSeatsUseCaseReq
import com.pdl.ticketdrop.usecase.event.response.GetEventSeatsUseCaseRes

interface GetEventSeatsUseCase {
    fun execute(request: GetEventSeatsUseCaseReq): GetEventSeatsUseCaseRes
}
