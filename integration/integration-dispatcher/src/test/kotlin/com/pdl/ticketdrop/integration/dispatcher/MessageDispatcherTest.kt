package com.pdl.ticketdrop.integration.dispatcher

import com.pdl.ticketdrop.dto.payment.PaymentResultDto
import com.pdl.ticketdrop.enums.IntegrationStatus
import com.pdl.ticketdrop.enums.PaymentOutcome
import com.pdl.ticketdrop.exception.ValidationException
import com.pdl.ticketdrop.fakedao.integration.FakeIntegrationLogDao
import com.pdl.ticketdrop.integration.common.deadletter.DeadLetterPort
import com.pdl.ticketdrop.integration.common.message.InboundMessage
import com.pdl.ticketdrop.integration.common.message.PaymentFailedMessage
import com.pdl.ticketdrop.integration.common.message.PaymentResultMessage
import com.pdl.ticketdrop.integration.dispatcher.handler.MessageHandler
import com.pdl.ticketdrop.integration.dispatcher.retry.RetryPolicies
import com.pdl.ticketdrop.integration.dispatcher.retry.RetryPolicy
import com.pdl.ticketdrop.integration.dispatcher.retry.Sleeper
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.dao.TransientDataAccessResourceException
import java.time.Duration
import java.util.concurrent.Executor

class MessageDispatcherTest {

    private val log = FakeIntegrationLogDao()
    private val deadLetters = mutableListOf<Pair<InboundMessage, Throwable>>()
    private val deadLetterPort = object : DeadLetterPort {
        override fun send(message: InboundMessage, error: Throwable) {
            deadLetters += message to error
        }
    }
    private val sleeps = mutableListOf<Duration>()
    private val sleeper = Sleeper { sleeps += it }
    private val inline = Executor { it.run() }
    private val message = PaymentResultMessage(PaymentResultDto(5, PaymentOutcome.PAID, "pay-1"))

    private class ScriptedHandler(private val failures: List<Exception>) : MessageHandler<PaymentResultMessage> {
        val handled = mutableListOf<PaymentResultMessage>()
        private var calls = 0
        override val messageType = PaymentResultMessage::class
        override val pool = "payments"
        override val retryPolicy: RetryPolicy = RetryPolicies.transientDataErrors()
        override fun handle(message: PaymentResultMessage) {
            if (calls < failures.size) throw failures[calls++]
            handled += message
        }
    }

    private fun dispatcher(vararg handlers: MessageHandler<*>) =
        MessageDispatcher(handlers.toList(), mapOf("payments" to inline, "imports" to inline), log, deadLetterPort, sleeper)

    @Test
    fun `routes the message to the handler for its type and logs success`() {
        val handler = ScriptedHandler(emptyList())

        val outcome = dispatcher(handler).dispatch(message).join()

        assertThat(outcome).isEqualTo(DispatchOutcome.HANDLED)
        assertThat(handler.handled).containsExactly(message)
        assertThat(log.entries.single().status).isEqualTo(IntegrationStatus.SUCCESS)
        assertThat(log.entries.single().attempts).isEqualTo(1)
        assertThat(log.entries.single().channel).isEqualTo("jms:payments.results")
    }

    @Test
    fun `retries transient database errors with backoff`() {
        val transient = TransientDataAccessResourceException("deadlock")
        val handler = ScriptedHandler(listOf(transient, transient))

        val outcome = dispatcher(handler).dispatch(message).join()

        assertThat(outcome).isEqualTo(DispatchOutcome.HANDLED)
        assertThat(sleeps).containsExactly(Duration.ofMillis(200), Duration.ofMillis(400))
        assertThat(log.entries.single().attempts).isEqualTo(3)
    }

    @Test
    fun `never retries validation errors`() {
        val handler = ScriptedHandler(listOf(ValidationException("bad")))

        val outcome = dispatcher(handler).dispatch(message).join()

        assertThat(outcome).isEqualTo(DispatchOutcome.DEAD_LETTERED)
        assertThat(sleeps).isEmpty()
        assertThat(deadLetters.single().second).isInstanceOf(ValidationException::class.java)
        assertThat(log.entries.single().status).isEqualTo(IntegrationStatus.DEAD_LETTERED)
        assertThat(log.entries.single().attempts).isEqualTo(1)
    }

    @Test
    fun `dead-letters after the last attempt`() {
        val transient = TransientDataAccessResourceException("deadlock")
        val handler = ScriptedHandler(List(5) { transient })

        val outcome = dispatcher(handler).dispatch(message).join()

        assertThat(outcome).isEqualTo(DispatchOutcome.DEAD_LETTERED)
        assertThat(handler.handled).isEmpty()
        assertThat(log.entries.single().attempts).isEqualTo(3)
        assertThat(deadLetters).hasSize(1)
    }

    @Test
    fun `dead-letters a message nobody handles`() {
        val outcome = dispatcher(ScriptedHandler(emptyList())).dispatch(PaymentFailedMessage(9, "x")).join()

        assertThat(outcome).isEqualTo(DispatchOutcome.DEAD_LETTERED)
        assertThat(deadLetters.single().second).isInstanceOf(UnroutableMessageException::class.java)
        assertThat(log.entries.single().attempts).isEqualTo(0)
    }

    @Test
    fun `rejects two handlers for one type and handlers on unknown pools`() {
        assertThatThrownBy { dispatcher(ScriptedHandler(emptyList()), ScriptedHandler(emptyList())) }
            .isInstanceOf(IllegalArgumentException::class.java)

        val orphan = object : MessageHandler<PaymentFailedMessage> {
            override val messageType = PaymentFailedMessage::class
            override val pool = "nowhere"
            override val retryPolicy: RetryPolicy = RetryPolicies.transientDataErrors()
            override fun handle(message: PaymentFailedMessage) = Unit
        }
        assertThatThrownBy { dispatcher(orphan) }.isInstanceOf(IllegalArgumentException::class.java)
    }
}
