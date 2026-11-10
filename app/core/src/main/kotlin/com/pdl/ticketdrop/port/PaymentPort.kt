package com.pdl.ticketdrop.port

import com.pdl.ticketdrop.dto.payment.PaymentRequestDto

interface PaymentPort {
    /** Hands the request to the payment provider asynchronously; the outcome arrives later as a message. */
    fun requestPayment(request: PaymentRequestDto)
}
