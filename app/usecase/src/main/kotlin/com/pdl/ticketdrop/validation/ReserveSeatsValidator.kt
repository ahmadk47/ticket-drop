package com.pdl.ticketdrop.validation

import com.pdl.ticketdrop.usecase.reservation.request.ReserveSeatsUseCaseReq
import com.pdl.ticketdrop.validation.rules.CustomerRefRequiredRule
import com.pdl.ticketdrop.validation.rules.MaxSeatsPerOrderRule
import com.pdl.ticketdrop.validation.rules.NoDuplicateSeatsRule
import com.pdl.ticketdrop.validation.rules.SeatsNotEmptyRule

/** Chain of request rules; the first failing rule stops the chain. */
class ReserveSeatsValidator(
    private val rules: List<Validator<ReserveSeatsUseCaseReq>> = listOf(
        CustomerRefRequiredRule(),
        SeatsNotEmptyRule(),
        MaxSeatsPerOrderRule(),
        NoDuplicateSeatsRule(),
    ),
) : Validator<ReserveSeatsUseCaseReq> {

    override fun validate(target: ReserveSeatsUseCaseReq) = rules.forEach { it.validate(target) }
}
