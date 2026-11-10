package com.pdl.ticketdrop.integration.dispatcher

import com.pdl.ticketdrop.integration.common.message.InboundMessage

class UnroutableMessageException(message: InboundMessage) :
    RuntimeException("No handler for ${message::class.simpleName}")
