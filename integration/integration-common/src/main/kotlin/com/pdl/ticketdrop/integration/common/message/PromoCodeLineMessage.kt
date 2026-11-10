package com.pdl.ticketdrop.integration.common.message

data class PromoCodeLineMessage(val fileName: String, val lineNumber: Int, val line: String) : InboundMessage {
    override val channel get() = "file:promo-codes"
    override val payloadRef get() = "$fileName:$lineNumber"
}
