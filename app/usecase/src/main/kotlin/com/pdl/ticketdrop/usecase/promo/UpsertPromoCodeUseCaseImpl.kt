package com.pdl.ticketdrop.usecase.promo

import com.pdl.ticketdrop.dao.EventDao
import com.pdl.ticketdrop.dao.PromoCodeDao
import com.pdl.ticketdrop.dto.promo.PromoCodeDto
import com.pdl.ticketdrop.exception.NotFoundException
import com.pdl.ticketdrop.usecase.promo.request.UpsertPromoCodeUseCaseReq
import com.pdl.ticketdrop.usecase.promo.response.UpsertPromoCodeUseCaseRes
import com.pdl.ticketdrop.validation.Validator
import com.pdl.ticketdrop.validation.rules.PromoCodeFormatRule

class UpsertPromoCodeUseCaseImpl(
    private val eventDao: EventDao,
    private val promoCodeDao: PromoCodeDao,
    private val validator: Validator<UpsertPromoCodeUseCaseReq> = PromoCodeFormatRule(),
) : UpsertPromoCodeUseCase {

    override fun execute(request: UpsertPromoCodeUseCaseReq): UpsertPromoCodeUseCaseRes {
        validator.validate(request)
        eventDao.findById(request.eventId) ?: throw NotFoundException("Event ${request.eventId} not found")
        val created = promoCodeDao.upsert(PromoCodeDto(request.eventId, request.code, request.discountPct, request.maxUses))
        return UpsertPromoCodeUseCaseRes(request.code, created)
    }
}
