package com.pdl.ticketdrop.usecase.event

import com.pdl.ticketdrop.usecase.event.response.ListEventsUseCaseRes

interface ListEventsUseCase {
    fun execute(): ListEventsUseCaseRes
}
