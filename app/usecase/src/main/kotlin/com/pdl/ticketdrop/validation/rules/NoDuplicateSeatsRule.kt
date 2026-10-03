package com.pdl.ticketdrop.validation.rules

import com.pdl.ticketdrop.exception.ValidationException
import com.pdl.ticketdrop.usecase.reservation.request.ReserveSeatsUseCaseReq
import com.pdl.ticketdrop.validation.Validator

class NoDuplicateSeatsRule : Validator<ReserveSeatsUseCaseReq> {
    override fun validate(target: ReserveSeatsUseCaseReq) {
        if (target.eventSeatIds.toSet().size != target.eventSeatIds.size) {
            throw ValidationException("duplicate seats in request")
        }
    }
}
