package com.pdl.ticketdrop.formatter.order

import com.pdl.ticketdrop.controller.order.response.PaymentAcceptedResponse
import com.pdl.ticketdrop.usecase.payment.response.PayOrderUseCaseRes
import org.springframework.stereotype.Component

@Component
class PaymentAcceptedResponseFormatter {
    fun format(res: PayOrderUseCaseRes): PaymentAcceptedResponse {
        return PaymentAcceptedResponse(res.orderId, res.status.name, res.charged.amount, res.charged.currency)
    }
}
