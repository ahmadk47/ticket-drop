package com.pdl.ticketdrop.usecase.promo

import com.pdl.ticketdrop.usecase.promo.request.UpsertPromoCodeUseCaseReq
import com.pdl.ticketdrop.usecase.promo.response.UpsertPromoCodeUseCaseRes

interface UpsertPromoCodeUseCase {
    fun execute(request: UpsertPromoCodeUseCaseReq): UpsertPromoCodeUseCaseRes
}
