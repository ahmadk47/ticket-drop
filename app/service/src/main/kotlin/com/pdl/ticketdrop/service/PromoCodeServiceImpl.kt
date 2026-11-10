package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.usecase.promo.UpsertPromoCodeUseCase
import com.pdl.ticketdrop.usecase.promo.request.UpsertPromoCodeUseCaseReq
import com.pdl.ticketdrop.usecase.promo.response.UpsertPromoCodeUseCaseRes
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class PromoCodeServiceImpl(private val upsertPromoCodeUseCase: UpsertPromoCodeUseCase) : PromoCodeService {

    @Transactional
    override fun upsert(request: UpsertPromoCodeUseCaseReq): UpsertPromoCodeUseCaseRes = upsertPromoCodeUseCase.execute(request)
}
