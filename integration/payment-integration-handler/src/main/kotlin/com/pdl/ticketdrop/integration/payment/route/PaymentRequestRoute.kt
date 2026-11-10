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
import com.pdl.ticketdrop.integration.payment.CamelPaymentPort
import com.pdl.ticketdrop.integration.payment.config.PaymentIntegrationConfig
import com.pdl.ticketdrop.integration.payment.config.PaymentProperties
import org.apache.camel.Exchange
import org.apache.camel.model.OnExceptionDefinition
import org.springframework.stereotype.Component

/** seda:payments → JSON → HTTPS POST to the provider, with transport retry; gives up by failing the order. */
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
            val orderId = exchange.message.getHeader(ORDER_ID_HEADER, Long::class.javaObjectType)
            val error = exchange.getProperty(Exchange.EXCEPTION_CAUGHT, Exception::class.java)?.message ?: "unknown error"
            log(orderId, IntegrationStatus.FAILED, error, exhaustedAttempts)
            dispatcher.dispatch(PaymentFailedMessage(orderId, "payment provider unreachable: $error"))
        }
    }

    override fun configureRoutes() {
        from("${CamelPaymentPort.ENDPOINT}&concurrentConsumers=${properties.consumers}")
            .routeId(ROUTE_ID)
            .process { exchange ->
                val request = exchange.message.getBody(PaymentRequestDto::class.java)
                exchange.message.setHeader(ORDER_ID_HEADER, request.orderId)
                exchange.message.body = objectMapper.writeValueAsString(request)
            }
            .setHeader(Exchange.HTTP_METHOD, constant("POST"))
            .setHeader(Exchange.CONTENT_TYPE, constant("application/json"))
            .to(providerUri())
            .process { exchange ->
                log(exchange.message.getHeader(ORDER_ID_HEADER, Long::class.javaObjectType), IntegrationStatus.SUCCESS, null, attempts(exchange))
            }
    }

    private fun providerUri() =
        if (properties.tlsEnabled) "${properties.providerUrl}?sslContextParameters=#${PaymentIntegrationConfig.PAYMENT_SSL_CONTEXT}"
        else properties.providerUrl

    private fun log(orderId: Long, status: IntegrationStatus, error: String?, attempts: Int) =
        integrationLogDao.record(IntegrationLogDto(CHANNEL, IntegrationDirection.OUT, "order:$orderId", status, error, attempts))

    companion object {
        const val ROUTE_ID = "payment-request"
        const val CHANNEL = "http:payment-provider"
        const val ORDER_ID_HEADER = "TicketDropOrderId"
    }
}
