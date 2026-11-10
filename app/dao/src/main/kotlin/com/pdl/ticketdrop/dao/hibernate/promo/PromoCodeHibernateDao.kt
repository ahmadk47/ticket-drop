package com.pdl.ticketdrop.dao.hibernate.promo

import com.pdl.ticketdrop.dao.PromoCodeDao
import com.pdl.ticketdrop.dao.hibernate.repository.PromoCodeRepository
import com.pdl.ticketdrop.dto.promo.PromoCodeDto
import com.pdl.ticketdrop.entities.TD_PromoCode
import org.springframework.stereotype.Component

@Component
class PromoCodeHibernateDao(
    private val promoCodeRepository: PromoCodeRepository,
    private val promoCodeEntityMapper: PromoCodeEntityMapper,
) : PromoCodeDao {

    override fun upsert(promoCode: PromoCodeDto): Boolean {
        val existing = promoCodeRepository.findByCode(promoCode.code)
        promoCodeRepository.save(promoCodeEntityMapper.copyInto(existing ?: TD_PromoCode(), promoCode))
        return existing == null
    }

    override fun redeem(code: String, eventId: Long): Int? =
        if (promoCodeRepository.redeemIfAvailable(code, eventId) == 1) promoCodeRepository.findByCode(code)?.discountPct else null

    override fun findByCode(code: String): PromoCodeDto? = promoCodeRepository.findByCode(code)?.let(promoCodeEntityMapper::toDto)
}
