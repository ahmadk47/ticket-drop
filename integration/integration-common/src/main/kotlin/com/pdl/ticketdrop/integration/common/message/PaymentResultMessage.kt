package com.pdl.ticketdrop.integration.common.message

import com.pdl.ticketdrop.dto.payment.PaymentResultDto

data class PaymentResultMessage(val result: PaymentResultDto) : InboundMessage {
    override val channel get() = "jms:payments.results"
    override val payloadRef get() = "order:${result.orderId}"
}
