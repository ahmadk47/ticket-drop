package com.pdl.ticketdrop.validation.rules

import com.pdl.ticketdrop.exception.ValidationException
import com.pdl.ticketdrop.usecase.reservation.request.ReserveSeatsUseCaseReq
import com.pdl.ticketdrop.validation.Validator

class MaxSeatsPerOrderRule : Validator<ReserveSeatsUseCaseReq> {
    override fun validate(target: ReserveSeatsUseCaseReq) {
        if (target.eventSeatIds.size > MAX_SEATS_PER_ORDER) {
            throw ValidationException("at most $MAX_SEATS_PER_ORDER seats per order")
        }
    }

    companion object {
        const val MAX_SEATS_PER_ORDER = 6
    }
}
