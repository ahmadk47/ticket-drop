package com.pdl.ticketdrop.usecase.ticket

import java.security.MessageDigest

object TicketCodeGenerator {

    /** Deterministic, hard-to-guess ticket code: first 12 hex chars of SHA-256(order:seat:paymentRef). */
    fun codeFor(orderId: Long, eventSeatId: Long, paymentRef: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest("$orderId:$eventSeatId:$paymentRef".toByteArray())
        return digest.joinToString("") { "%02X".format(it) }.take(12)
    }
}
