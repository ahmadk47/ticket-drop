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
        var errorText: String? = error.message
        if (errorText == null) {
            errorText = error.javaClass.simpleName
        }

        val record = LinkedHashMap<String, Any?>()
        record["messageType"] = message.javaClass.simpleName
        record["channel"] = message.channel
        record["payloadRef"] = message.payloadRef
        record["error"] = errorText
        record["message"] = message

        val json: String = objectMapper.writeValueAsString(record)
        producerTemplate.sendBody(endpointUri, json)
    }
}
