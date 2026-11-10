package com.pdl.ticketdrop.dao

import com.pdl.ticketdrop.dto.promo.PromoCodeDto

interface PromoCodeDao {
    fun upsert(promoCode: PromoCodeDto): Boolean
    fun findByCode(code: String): PromoCodeDto?
    fun redeem(code: String, eventId: Long): Int?
}
