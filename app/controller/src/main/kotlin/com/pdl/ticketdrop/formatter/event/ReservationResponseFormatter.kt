package com.pdl.ticketdrop.formatter.event

import com.pdl.ticketdrop.controller.event.response.ReservationResponse
import com.pdl.ticketdrop.usecase.reservation.response.ReserveSeatsUseCaseRes
import org.springframework.stereotype.Component

@Component
class ReservationResponseFormatter {

    fun format(res: ReserveSeatsUseCaseRes): ReservationResponse {
        return ReservationResponse(
            orderId = res.orderId,
            expiresAt = res.expiresAt,
            totalAmount = res.total.amount,
            currency = res.total.currency,
        )
    }
}
