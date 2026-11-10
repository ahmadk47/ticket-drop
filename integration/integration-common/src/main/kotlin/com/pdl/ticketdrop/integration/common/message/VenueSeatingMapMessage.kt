package com.pdl.ticketdrop.integration.common.message

data class VenueSeatingMapMessage(val fileName: String, val content: String) : InboundMessage {
    override val channel get() = "sftp:venues"
    override val payloadRef get() = fileName
}
