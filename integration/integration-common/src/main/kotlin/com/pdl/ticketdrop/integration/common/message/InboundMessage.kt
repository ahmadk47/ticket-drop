package com.pdl.ticketdrop.integration.common.message

sealed interface InboundMessage {
    val channel: String

    val payloadRef: String
}
