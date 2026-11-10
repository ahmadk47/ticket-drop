package com.pdl.ticketdrop.usecase.promo.request

data class UpsertPromoCodeUseCaseReq(val eventId: Long, val code: String, val discountPct: Int, val maxUses: Int)
