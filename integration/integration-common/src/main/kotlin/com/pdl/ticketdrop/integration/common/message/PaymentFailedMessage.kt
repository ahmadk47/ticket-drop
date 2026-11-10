package com.pdl.ticketdrop.integration.common.message

data class PaymentFailedMessage(val orderId: Long, val reason: String) : InboundMessage {
    override val channel get() = "http:payment-provider"
    override val payloadRef get() = "order:$orderId"
}
