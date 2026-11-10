package com.pdl.ticketdrop.usecase.payment

import com.pdl.ticketdrop.usecase.payment.request.PayOrderUseCaseReq
import com.pdl.ticketdrop.usecase.payment.response.PayOrderUseCaseRes

interface PayOrderUseCase {
    fun execute(request: PayOrderUseCaseReq): PayOrderUseCaseRes
}
