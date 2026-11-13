package com.pdl.ticketdrop.validation.rules

import com.pdl.ticketdrop.exception.ValidationException
import com.pdl.ticketdrop.usecase.reservation.request.ReserveSeatsUseCaseReq
import com.pdl.ticketdrop.validation.Validator

class SeatsNotEmptyRule : Validator<ReserveSeatsUseCaseReq> {
    override fun validate(target: ReserveSeatsUseCaseReq) {
        if (target.eventSeatIds.isEmpty()) {
            throw ValidationException("at least one seat is required")
        }
    }
}
