package com.pdl.ticketdrop.formatter.event

import com.pdl.ticketdrop.controller.event.request.ReserveSeatsRequest
import com.pdl.ticketdrop.usecase.reservation.request.ReserveSeatsUseCaseReq
import org.springframework.stereotype.Component

@Component
class ReserveSeatsRequestFormatter {

    fun format(eventId: Long, request: ReserveSeatsRequest): ReserveSeatsUseCaseReq {
        return ReserveSeatsUseCaseReq(eventId = eventId, eventSeatIds = request.seatIds, customerRef = request.customerRef.trim())
    }
}
