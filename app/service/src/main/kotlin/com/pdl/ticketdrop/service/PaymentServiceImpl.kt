package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.usecase.payment.PayOrderUseCase
import com.pdl.ticketdrop.usecase.payment.request.PayOrderUseCaseReq
import com.pdl.ticketdrop.usecase.payment.response.PayOrderUseCaseRes
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class PaymentServiceImpl(private val payOrderUseCase: PayOrderUseCase) : PaymentService {

    @Transactional(readOnly = true)
    override fun pay(orderId: Long, requesterRef: String): PayOrderUseCaseRes =
        payOrderUseCase.execute(PayOrderUseCaseReq(orderId, requesterRef))
}
