package com.pdl.ticketdrop.validation.rules

import com.pdl.ticketdrop.exception.ValidationException
import com.pdl.ticketdrop.usecase.reservation.request.ReserveSeatsUseCaseReq
import com.pdl.ticketdrop.validation.Validator

class CustomerRefRequiredRule : Validator<ReserveSeatsUseCaseReq> {
    override fun validate(target: ReserveSeatsUseCaseReq) {
        if (target.customerRef.isBlank()) {
            throw ValidationException("customerRef is required")
        }
    }
}
