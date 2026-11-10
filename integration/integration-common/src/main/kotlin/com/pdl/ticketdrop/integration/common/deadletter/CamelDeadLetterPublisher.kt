package com.pdl.ticketdrop.integration.common.deadletter

import com.fasterxml.jackson.databind.ObjectMapper
import com.pdl.ticketdrop.integration.common.message.InboundMessage
import org.apache.camel.ProducerTemplate
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component

@Component
class CamelDeadLetterPublisher(
    private val producerTemplate: ProducerTemplate,
    private val objectMapper: ObjectMapper,
    @Value("\${ticketdrop.integration.dlq-uri:jms:queue:dlq}") private val endpointUri: String,
) : DeadLetterPort {

    override fun send(message: InboundMessage, error: Throwable) {
        val record = mapOf(
            "messageType" to message::class.simpleName,
            "channel" to message.channel,
            "payloadRef" to message.payloadRef,
            "error" to (error.message ?: error::class.simpleName),
            "message" to message,
        )
        producerTemplate.sendBody(endpointUri, objectMapper.writeValueAsString(record))
    }
}
