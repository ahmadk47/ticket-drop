package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.usecase.payment.PayOrderUseCase
import com.pdl.ticketdrop.usecase.payment.request.PayOrderUseCaseReq
import com.pdl.ticketdrop.usecase.payment.response.PayOrderUseCaseRes
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class PaymentServiceImpl(private val payOrderUseCase: PayOrderUseCase) : PaymentService {

    @Transactional
    override fun pay(orderId: Long, requesterRef: String, promoCode: String?): PayOrderUseCaseRes =
        payOrderUseCase.execute(PayOrderUseCaseReq(orderId, requesterRef, promoCode))
}
