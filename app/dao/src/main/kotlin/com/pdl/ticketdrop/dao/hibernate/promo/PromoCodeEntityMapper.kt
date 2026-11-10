package com.pdl.ticketdrop.dao.hibernate.promo

import com.pdl.ticketdrop.dto.promo.PromoCodeDto
import com.pdl.ticketdrop.entities.TD_PromoCode
import org.springframework.stereotype.Component

@Component
class PromoCodeEntityMapper {

    fun toDto(entity: TD_PromoCode) = PromoCodeDto(entity.eventId, entity.code, entity.discountPct, entity.maxUses)

    fun copyInto(entity: TD_PromoCode, dto: PromoCodeDto) = entity.apply {
        eventId = dto.eventId
        code = dto.code
        discountPct = dto.discountPct
        maxUses = dto.maxUses
    }
}
