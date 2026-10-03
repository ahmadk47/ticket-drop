package com.pdl.ticketdrop.usecase.event

import com.pdl.ticketdrop.usecase.event.request.GetEventUseCaseReq
import com.pdl.ticketdrop.usecase.event.response.GetEventUseCaseRes

interface GetEventUseCase {
    /** Throws NotFoundException when the event does not exist. */
    fun execute(request: GetEventUseCaseReq): GetEventUseCaseRes
}
