package com.pdl.ticketdrop.dto.promo

data class PromoCodeDto(
    val eventId: Long,
    val code: String,
    val discountPct: Int,
    val maxUses: Int,
)
