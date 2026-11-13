package com.pdl.ticketdrop.integration.payment

import com.pdl.ticketdrop.dto.payment.PaymentRequestDto
import com.pdl.ticketdrop.port.PaymentPort
import org.apache.camel.ProducerTemplate
import org.springframework.stereotype.Component

@Component
class CamelPaymentPort(private val producerTemplate: ProducerTemplate) : PaymentPort {

    override fun requestPayment(request: PaymentRequestDto) {
        producerTemplate.sendBody("seda:payments?size=1000", request)
    }
}
