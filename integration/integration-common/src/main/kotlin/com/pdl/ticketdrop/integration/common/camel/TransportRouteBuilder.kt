package com.pdl.ticketdrop.integration.common.camel

import org.apache.camel.Exchange
import org.apache.camel.LoggingLevel
import org.apache.camel.builder.RouteBuilder
import org.apache.camel.model.OnExceptionDefinition

/**
 * Template Method: every route talking to an outside system gets the same transport retry
 * (exponential redelivery of the failing step). Subclasses decide what happens once retries
 * run out and define their routes.
 */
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

    /** Called once; mark the definition `handled(true)` and add what to do after the last attempt. */
    protected abstract fun onTransportFailure(definition: OnExceptionDefinition)

    protected abstract fun configureRoutes()

    /** Attempts made when the failure handler runs: every exception is redelivered, so it is always the maximum. */
    protected val exhaustedAttempts: Int get() = retry.maximumRedeliveries + 1

    companion object {
        /** Total attempts so far on the success path: the first try plus Camel's redeliveries. */
        fun attempts(exchange: Exchange): Int =
            1 + (exchange.message.getHeader(Exchange.REDELIVERY_COUNTER, Int::class.javaObjectType) ?: 0)
    }
}
