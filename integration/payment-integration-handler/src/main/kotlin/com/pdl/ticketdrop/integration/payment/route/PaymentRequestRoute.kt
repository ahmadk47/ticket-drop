package com.pdl.ticketdrop.integration.payment.route

import com.fasterxml.jackson.databind.ObjectMapper
import com.pdl.ticketdrop.dao.IntegrationLogDao
import com.pdl.ticketdrop.dto.integration.IntegrationLogDto
import com.pdl.ticketdrop.dto.payment.PaymentRequestDto
import com.pdl.ticketdrop.enums.IntegrationDirection
import com.pdl.ticketdrop.enums.IntegrationStatus
import com.pdl.ticketdrop.integration.common.camel.TransportRetryProperties
import com.pdl.ticketdrop.integration.common.camel.TransportRouteBuilder
import com.pdl.ticketdrop.integration.common.message.PaymentFailedMessage
import com.pdl.ticketdrop.integration.dispatcher.MessageDispatcher
import com.pdl.ticketdrop.integration.payment.config.PaymentIntegrationConfig
import com.pdl.ticketdrop.integration.payment.config.PaymentProperties
import org.apache.camel.Exchange
import org.apache.camel.model.OnExceptionDefinition
import org.springframework.stereotype.Component

@Component
class PaymentRequestRoute(
    retry: TransportRetryProperties,
    private val properties: PaymentProperties,
    private val objectMapper: ObjectMapper,
    private val integrationLogDao: IntegrationLogDao,
    private val dispatcher: MessageDispatcher,
) : TransportRouteBuilder(retry) {

    override fun onTransportFailure(definition: OnExceptionDefinition) {
        definition.handled(true).process { exchange ->
            val orderId: Long = exchange.message.getHeader(ORDER_ID_HEADER, Long::class.javaObjectType)
            val error: String = errorMessageOf(exchange)
            log(orderId, IntegrationStatus.FAILED, error, exhaustedAttempts())
            dispatcher.dispatch(PaymentFailedMessage(orderId, "payment provider unreachable: $error"))
        }
    }

    override fun configureRoutes() {
        from("seda:payments?size=1000&concurrentConsumers=${properties.consumers}")
            .routeId(ROUTE_ID)
            .process { exchange ->
                val request: PaymentRequestDto = exchange.message.getBody(PaymentRequestDto::class.java)
                exchange.message.setHeader(ORDER_ID_HEADER, request.orderId)
                exchange.message.body = objectMapper.writeValueAsString(request)
            }
            .setHeader(Exchange.HTTP_METHOD, constant("POST"))
            .setHeader(Exchange.CONTENT_TYPE, constant("application/json"))
            .to(providerUri())
            .process { exchange ->
                val orderId: Long = exchange.message.getHeader(ORDER_ID_HEADER, Long::class.javaObjectType)
                log(orderId, IntegrationStatus.SUCCESS, null, attempts(exchange))
            }
    }

    private fun providerUri(): String {
        if (properties.tlsEnabled) {
            return "${properties.providerUrl}?sslContextParameters=#${PaymentIntegrationConfig.PAYMENT_SSL_CONTEXT}"
        }
        return properties.providerUrl
    }

    private fun errorMessageOf(exchange: Exchange): String {
        val caught: Exception? = exchange.getProperty(Exchange.EXCEPTION_CAUGHT, Exception::class.java)
        if (caught == null || caught.message == null) {
            return "unknown error"
        }
        return caught.message!!
    }

    private fun log(orderId: Long, status: IntegrationStatus, error: String?, attempts: Int) {
        val entry = IntegrationLogDto(CHANNEL, IntegrationDirection.OUT, "order:$orderId", status, error, attempts)
        integrationLogDao.record(entry)
    }

    companion object {
        const val ROUTE_ID = "payment-request"
        const val CHANNEL = "http:payment-provider"
        const val ORDER_ID_HEADER = "TicketDropOrderId"
    }
}
