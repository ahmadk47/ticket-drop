package com.pdl.ticketdrop.dao

import com.pdl.ticketdrop.dto.promo.PromoCodeDto

interface PromoCodeDao {
    /** Inserts the code or updates discount / max uses of an existing one. Returns true if it was new. */
    fun upsert(promoCode: PromoCodeDto): Boolean
    fun findByCode(code: String): PromoCodeDto?
}
