package com.pdl.ticketdrop.integration.common.message

data class PaymentFailedMessage(val orderId: Long, val reason: String) : InboundMessage {
    override val channel: String
        get() {
            return "http:payment-provider"
        }
    override val payloadRef: String
        get() {
            return "order:$orderId"
        }
}
