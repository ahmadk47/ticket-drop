package com.pdl.ticketdrop.validation.rules

import com.pdl.ticketdrop.exception.ValidationException
import com.pdl.ticketdrop.usecase.promo.request.UpsertPromoCodeUseCaseReq
import com.pdl.ticketdrop.validation.Validator

class PromoCodeFormatRule : Validator<UpsertPromoCodeUseCaseReq> {
    override fun validate(target: UpsertPromoCodeUseCaseReq) {
        if (!target.code.matches(CODE)) throw ValidationException("promo code must be 3-30 of A-Z, 0-9 or '-': '${target.code}'")
        if (target.discountPct !in 1..90) throw ValidationException("discount must be between 1 and 90 percent")
        if (target.maxUses < 1) throw ValidationException("maxUses must be at least 1")
    }

    companion object {
        private val CODE = Regex("[A-Z0-9-]{3,30}")
    }
}
