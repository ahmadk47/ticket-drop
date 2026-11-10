package com.pdl.ticketdrop.fakedao.promo

import com.pdl.ticketdrop.dao.PromoCodeDao
import com.pdl.ticketdrop.dto.promo.PromoCodeDto

class FakePromoCodeDao : PromoCodeDao {
    private val codes = linkedMapOf<String, PromoCodeDto>()

    override fun upsert(promoCode: PromoCodeDto): Boolean = codes.put(promoCode.code, promoCode) == null
    override fun findByCode(code: String): PromoCodeDto? = codes[code]

    private val used = mutableMapOf<String, Int>()

    override fun redeem(code: String, eventId: Long): Int? {
        val promo = codes[code]?.takeIf { it.eventId == eventId && used.getOrDefault(code, 0) < it.maxUses } ?: return null
        used.merge(code, 1, Int::plus)
        return promo.discountPct
    }
}
