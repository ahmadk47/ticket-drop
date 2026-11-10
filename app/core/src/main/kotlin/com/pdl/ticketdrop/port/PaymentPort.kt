package com.pdl.ticketdrop.port

import com.pdl.ticketdrop.dto.payment.PaymentRequestDto

interface PaymentPort {
    fun requestPayment(request: PaymentRequestDto)
}
