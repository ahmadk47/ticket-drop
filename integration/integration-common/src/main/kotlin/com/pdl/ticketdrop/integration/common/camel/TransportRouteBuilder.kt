package com.pdl.ticketdrop.integration.common.camel

import org.apache.camel.Exchange
import org.apache.camel.LoggingLevel
import org.apache.camel.builder.RouteBuilder
import org.apache.camel.model.OnExceptionDefinition

abstract class TransportRouteBuilder(private val retry: TransportRetryProperties) : RouteBuilder() {

    final override fun configure() {
        val onFailure = onException(Exception::class.java)
            .maximumRedeliveries(retry.maximumRedeliveries)
            .redeliveryDelay(retry.redeliveryDelay.toMillis())
            .useExponentialBackOff()
            .backOffMultiplier(retry.backoffMultiplier)
            .maximumRedeliveryDelay(retry.maximumRedeliveryDelay.toMillis())
            .retryAttemptedLogLevel(LoggingLevel.WARN)
        onTransportFailure(onFailure)
        configureRoutes()
    }

    protected abstract fun onTransportFailure(definition: OnExceptionDefinition)

    protected abstract fun configureRoutes()

    protected val exhaustedAttempts: Int get() = retry.maximumRedeliveries + 1

    companion object {
        fun attempts(exchange: Exchange): Int =
            1 + (exchange.message.getHeader(Exchange.REDELIVERY_COUNTER, Int::class.javaObjectType) ?: 0)
    }
}
