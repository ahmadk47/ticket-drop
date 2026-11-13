package com.pdl.ticketdrop.usecase.ticket

import java.security.MessageDigest

object TicketCodeGenerator {

    private const val CODE_LENGTH = 12

    fun codeFor(orderId: Long, eventSeatId: Long, paymentRef: String): String {
        val input: String = "$orderId:$eventSeatId:$paymentRef"
        val digest: ByteArray = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())

        val hex = StringBuilder()
        for (b: Byte in digest) {
            hex.append(String.format("%02X", b))
        }
        return hex.substring(0, CODE_LENGTH)
    }
}
