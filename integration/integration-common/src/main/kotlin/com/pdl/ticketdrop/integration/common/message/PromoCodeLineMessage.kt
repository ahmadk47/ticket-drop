package com.pdl.ticketdrop.integration.common.message

/** One raw line of a promo-code CSV (eventId,code,discountPct,maxUses); parsed and validated by its handler. */
data class PromoCodeLineMessage(val fileName: String, val lineNumber: Int, val line: String) : InboundMessage {
    override val channel get() = "file:promo-codes"
    override val payloadRef get() = "$fileName:$lineNumber"
}
