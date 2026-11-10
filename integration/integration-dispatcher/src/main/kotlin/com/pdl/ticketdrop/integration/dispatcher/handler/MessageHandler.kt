package com.pdl.ticketdrop.integration.dispatcher.handler

import com.pdl.ticketdrop.integration.common.message.InboundMessage
import com.pdl.ticketdrop.integration.dispatcher.retry.RetryPolicy
import kotlin.reflect.KClass

/** Command handler for one inbound message type; runs on the named dispatcher pool. */
interface MessageHandler<T : InboundMessage> {
    val messageType: KClass<T>
    val pool: String
    val retryPolicy: RetryPolicy
    fun handle(message: T)
}
