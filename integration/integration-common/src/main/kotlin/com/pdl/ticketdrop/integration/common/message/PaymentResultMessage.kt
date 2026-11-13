package com.pdl.ticketdrop.integration.common.message

import com.pdl.ticketdrop.dto.payment.PaymentResultDto

data class PaymentResultMessage(val result: PaymentResultDto) : InboundMessage {
    override val channel: String
        get() {
            return "jms:payments.results"
        }
    override val payloadRef: String
        get() {
            return "order:${result.orderId}"
        }
}
