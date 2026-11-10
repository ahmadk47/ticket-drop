package com.pdl.ticketdrop.usecase.payment

import com.pdl.ticketdrop.usecase.payment.request.ConfirmPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.response.ConfirmPurchaseUseCaseRes

interface ConfirmPurchaseUseCase {
    fun execute(request: ConfirmPurchaseUseCaseReq): ConfirmPurchaseUseCaseRes
}
