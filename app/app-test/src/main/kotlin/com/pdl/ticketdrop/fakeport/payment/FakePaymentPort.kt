package com.pdl.ticketdrop.fakeport.payment

import com.pdl.ticketdrop.dto.payment.PaymentRequestDto
import com.pdl.ticketdrop.port.PaymentPort

class FakePaymentPort : PaymentPort {
    val requests = mutableListOf<PaymentRequestDto>()

    override fun requestPayment(request: PaymentRequestDto) {
        requests += request
    }
}
