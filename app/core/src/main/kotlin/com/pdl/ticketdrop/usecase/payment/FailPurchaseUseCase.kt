package com.pdl.ticketdrop.usecase.payment

import com.pdl.ticketdrop.usecase.payment.request.FailPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.response.FailPurchaseUseCaseRes

interface FailPurchaseUseCase {
    fun execute(request: FailPurchaseUseCaseReq): FailPurchaseUseCaseRes
}
