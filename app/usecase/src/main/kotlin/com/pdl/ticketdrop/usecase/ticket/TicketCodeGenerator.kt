package com.pdl.ticketdrop.usecase.ticket

import java.security.MessageDigest

object TicketCodeGenerator {

    fun codeFor(orderId: Long, eventSeatId: Long, paymentRef: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest("$orderId:$eventSeatId:$paymentRef".toByteArray())
        return digest.joinToString("") { "%02X".format(it) }.take(12)
    }
}
