package com.pdl.ticketdrop.usecase.event

import com.pdl.ticketdrop.usecase.event.request.GetEventSeatsUseCaseReq
import com.pdl.ticketdrop.usecase.event.response.GetEventSeatsUseCaseRes

interface GetEventSeatsUseCase {
    /** Throws NotFoundException when the event does not exist. */
    fun execute(request: GetEventSeatsUseCaseReq): GetEventSeatsUseCaseRes
}
