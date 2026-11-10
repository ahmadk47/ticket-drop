package com.pdl.ticketdrop.fakedao.promo

import com.pdl.ticketdrop.dao.PromoCodeDao
import com.pdl.ticketdrop.dto.promo.PromoCodeDto

class FakePromoCodeDao : PromoCodeDao {
    private val codes = linkedMapOf<String, PromoCodeDto>()

    override fun upsert(promoCode: PromoCodeDto): Boolean = codes.put(promoCode.code, promoCode) == null
    override fun findByCode(code: String): PromoCodeDto? = codes[code]
}
