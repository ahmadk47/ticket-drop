package com.pdl.ticketdrop.integration.common.deadletter

import com.pdl.ticketdrop.integration.common.message.InboundMessage

interface DeadLetterPort {
    fun send(message: InboundMessage, error: Throwable)
}
