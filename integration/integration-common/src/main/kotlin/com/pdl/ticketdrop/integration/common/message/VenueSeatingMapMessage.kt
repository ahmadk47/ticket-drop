package com.pdl.ticketdrop.integration.common.message

data class VenueSeatingMapMessage(val fileName: String, val content: String) : InboundMessage {
    override val channel: String
        get() {
            return "sftp:venues"
        }
    override val payloadRef: String
        get() {
            return fileName
        }
}
