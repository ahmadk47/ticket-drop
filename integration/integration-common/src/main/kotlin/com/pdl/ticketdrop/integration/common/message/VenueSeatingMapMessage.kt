package com.pdl.ticketdrop.integration.common.message

/** A venue seating-map CSV uploaded by a venue over SFTP; parsed by its handler. */
data class VenueSeatingMapMessage(val fileName: String, val content: String) : InboundMessage {
    override val channel get() = "sftp:venues"
    override val payloadRef get() = fileName
}
