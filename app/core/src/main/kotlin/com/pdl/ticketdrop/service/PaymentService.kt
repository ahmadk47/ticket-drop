package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.usecase.payment.response.PayOrderUseCaseRes

interface PaymentService {
    fun pay(orderId: Long, requesterRef: String, promoCode: String?): PayOrderUseCaseRes
}
