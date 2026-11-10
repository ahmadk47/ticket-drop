package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.usecase.promo.request.UpsertPromoCodeUseCaseReq
import com.pdl.ticketdrop.usecase.promo.response.UpsertPromoCodeUseCaseRes

interface PromoCodeService {
    fun upsert(request: UpsertPromoCodeUseCaseReq): UpsertPromoCodeUseCaseRes
}
