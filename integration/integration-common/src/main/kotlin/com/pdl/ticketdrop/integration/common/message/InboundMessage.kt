package com.pdl.ticketdrop.integration.common.message

/** Everything that enters the system from outside and is handed to the dispatcher. */
sealed interface InboundMessage {
    /** Where it came from, e.g. "jms:payments.results"; written to TD_INTEGRATION_LOG.channel. */
    val channel: String

    /** Short business reference, e.g. "order:42"; written to TD_INTEGRATION_LOG.payload_ref. */
    val payloadRef: String
}
