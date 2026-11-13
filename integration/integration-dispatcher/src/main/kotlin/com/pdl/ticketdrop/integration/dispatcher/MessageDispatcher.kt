package com.pdl.ticketdrop.integration.dispatcher

import com.pdl.ticketdrop.dao.IntegrationLogDao
import com.pdl.ticketdrop.dto.integration.IntegrationLogDto
import com.pdl.ticketdrop.enums.IntegrationDirection
import com.pdl.ticketdrop.enums.IntegrationStatus
import com.pdl.ticketdrop.integration.common.deadletter.DeadLetterPort
import com.pdl.ticketdrop.integration.common.message.InboundMessage
import com.pdl.ticketdrop.integration.dispatcher.handler.MessageHandler
import com.pdl.ticketdrop.integration.dispatcher.retry.RetryPolicy
import com.pdl.ticketdrop.integration.dispatcher.retry.Sleeper
import com.pdl.ticketdrop.integration.dispatcher.retry.ThreadSleeper
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor
import kotlin.reflect.KClass

class MessageDispatcher(
    handlers: List<MessageHandler<*>>,
    private val pools: Map<String, Executor>,
    private val integrationLogDao: IntegrationLogDao,
    private val deadLetterPort: DeadLetterPort,
    private val sleeper: Sleeper = ThreadSleeper,
) {
    private val registry = HashMap<KClass<*>, MessageHandler<*>>()

    init {
        for (handler: MessageHandler<*> in handlers) {
            if (registry.containsKey(handler.messageType)) {
                throw IllegalArgumentException("More than one handler for the same message type")
            }
            if (!pools.containsKey(handler.pool)) {
                throw IllegalArgumentException("${handler.javaClass.simpleName} uses unknown pool '${handler.pool}'")
            }
            registry[handler.messageType] = handler
        }
    }

    fun dispatch(message: InboundMessage): CompletableFuture<DispatchOutcome> {
        val handler: MessageHandler<*>? = registry[message::class]
        if (handler == null) {
            val outcome: DispatchOutcome = deadLetter(message, UnroutableMessageException(message), 0)
            return CompletableFuture.completedFuture(outcome)
        }

        val pool: Executor = pools.getValue(handler.pool)
        return CompletableFuture.supplyAsync({ handleWithRetry(handler, message) }, pool)
    }

    private fun handleWithRetry(handler: MessageHandler<*>, message: InboundMessage): DispatchOutcome {
        val policy: RetryPolicy = handler.retryPolicy
        var attempt = 1
        while (true) {
            try {
                @Suppress("UNCHECKED_CAST")
                (handler as MessageHandler<InboundMessage>).handle(message)
                log(message, IntegrationStatus.SUCCESS, null, attempt)
                return DispatchOutcome.HANDLED
            } catch (e: Exception) {
                if (attempt >= policy.maxAttempts || !policy.isRetryable(e)) {
                    return deadLetter(message, e, attempt)
                }
                attempt++
                sleeper.sleep(policy.delayBeforeAttempt(attempt))
            }
        }
    }

    private fun deadLetter(message: InboundMessage, error: Throwable, attempts: Int): DispatchOutcome {
        deadLetterPort.send(message, error)
        var errorText: String? = error.message
        if (errorText == null) {
            errorText = error.javaClass.simpleName
        }
        log(message, IntegrationStatus.DEAD_LETTERED, errorText, attempts)
        return DispatchOutcome.DEAD_LETTERED
    }

    private fun log(message: InboundMessage, status: IntegrationStatus, error: String?, attempts: Int) {
        val entry = IntegrationLogDto(message.channel, IntegrationDirection.IN, message.payloadRef, status, error, attempts)
        integrationLogDao.record(entry)
    }
}
