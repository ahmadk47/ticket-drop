package com.pdl.ticketdrop.integration.dispatcher

import com.pdl.ticketdrop.dao.IntegrationLogDao
import com.pdl.ticketdrop.dto.integration.IntegrationLogDto
import com.pdl.ticketdrop.enums.IntegrationDirection
import com.pdl.ticketdrop.enums.IntegrationStatus
import com.pdl.ticketdrop.integration.common.deadletter.DeadLetterPort
import com.pdl.ticketdrop.integration.common.message.InboundMessage
import com.pdl.ticketdrop.integration.dispatcher.handler.MessageHandler
import com.pdl.ticketdrop.integration.dispatcher.retry.Sleeper
import com.pdl.ticketdrop.integration.dispatcher.retry.ThreadSleeper
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor
import kotlin.reflect.KClass

/**
 * Routes each inbound message to the handler registered for its type and runs it on that
 * handler's pool, so one busy message type cannot starve the others. Applies the handler's
 * retry policy, logs every outcome and dead-letters what fails for good.
 */
class MessageDispatcher(
    handlers: List<MessageHandler<*>>,
    private val pools: Map<String, Executor>,
    private val integrationLogDao: IntegrationLogDao,
    private val deadLetterPort: DeadLetterPort,
    private val sleeper: Sleeper = ThreadSleeper,
) {
    private val registry: Map<KClass<*>, MessageHandler<*>> = handlers.associateBy { it.messageType }

    init {
        require(registry.size == handlers.size) { "More than one handler for the same message type" }
        handlers.forEach { require(it.pool in pools) { "${it::class.simpleName} uses unknown pool '${it.pool}'" } }
    }

    fun dispatch(message: InboundMessage): CompletableFuture<DispatchOutcome> {
        val handler = registry[message::class]
            ?: return CompletableFuture.completedFuture(deadLetter(message, UnroutableMessageException(message), attempts = 0))
        return CompletableFuture.supplyAsync({ handleWithRetry(handler, message) }, pools.getValue(handler.pool))
    }

    private fun handleWithRetry(handler: MessageHandler<*>, message: InboundMessage): DispatchOutcome {
        val policy = handler.retryPolicy
        var attempt = 1
        while (true) {
            try {
                @Suppress("UNCHECKED_CAST") // the registry key guarantees the handler matches the message type
                (handler as MessageHandler<InboundMessage>).handle(message)
                log(message, IntegrationStatus.SUCCESS, null, attempt)
                return DispatchOutcome.HANDLED
            } catch (e: Exception) {
                if (attempt >= policy.maxAttempts || !policy.isRetryable(e)) return deadLetter(message, e, attempt)
                attempt++
                sleeper.sleep(policy.delayBeforeAttempt(attempt))
            }
        }
    }

    private fun deadLetter(message: InboundMessage, error: Throwable, attempts: Int): DispatchOutcome {
        deadLetterPort.send(message, error)
        log(message, IntegrationStatus.DEAD_LETTERED, error.message ?: error::class.simpleName, attempts)
        return DispatchOutcome.DEAD_LETTERED
    }

    private fun log(message: InboundMessage, status: IntegrationStatus, error: String?, attempts: Int) =
        integrationLogDao.record(IntegrationLogDto(message.channel, IntegrationDirection.IN, message.payloadRef, status, error, attempts))
}
