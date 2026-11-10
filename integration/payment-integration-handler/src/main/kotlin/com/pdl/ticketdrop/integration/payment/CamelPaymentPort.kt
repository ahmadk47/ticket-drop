package com.pdl.ticketdrop.integration.payment

import com.pdl.ticketdrop.dto.payment.PaymentRequestDto
import com.pdl.ticketdrop.port.PaymentPort
import org.apache.camel.ProducerTemplate
import org.springframework.stereotype.Component

/** Puts the request on the in-memory SEDA queue; the request route sends it on. */
@Component
class CamelPaymentPort(private val producerTemplate: ProducerTemplate) : PaymentPort {

    override fun requestPayment(request: PaymentRequestDto) {
        producerTemplate.sendBody(ENDPOINT, request)
    }

    companion object {
        const val ENDPOINT = "seda:payments?size=1000"
    }
}
