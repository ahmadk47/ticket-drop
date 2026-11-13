package com.pdl.ticketdrop.validation

import com.pdl.ticketdrop.usecase.reservation.request.ReserveSeatsUseCaseReq
import com.pdl.ticketdrop.validation.rules.CustomerRefRequiredRule
import com.pdl.ticketdrop.validation.rules.MaxSeatsPerOrderRule
import com.pdl.ticketdrop.validation.rules.NoDuplicateSeatsRule
import com.pdl.ticketdrop.validation.rules.SeatsNotEmptyRule

class ReserveSeatsValidator(
    private val rules: List<Validator<ReserveSeatsUseCaseReq>> = listOf(
        CustomerRefRequiredRule(),
        SeatsNotEmptyRule(),
        MaxSeatsPerOrderRule(),
        NoDuplicateSeatsRule(),
    ),
) : Validator<ReserveSeatsUseCaseReq> {

    override fun validate(target: ReserveSeatsUseCaseReq) {
        for (rule: Validator<ReserveSeatsUseCaseReq> in rules) {
            rule.validate(target)
        }
    }
}
