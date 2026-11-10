package com.pdl.ticketdrop.integration.dispatcher

import com.pdl.ticketdrop.dto.payment.PaymentResultDto
import com.pdl.ticketdrop.enums.PaymentOutcome
import com.pdl.ticketdrop.fakedao.integration.FakeIntegrationLogDao
import com.pdl.ticketdrop.integration.common.deadletter.DeadLetterPort
import com.pdl.ticketdrop.integration.common.message.InboundMessage
import com.pdl.ticketdrop.integration.common.message.PaymentFailedMessage
import com.pdl.ticketdrop.integration.common.message.PaymentResultMessage
import com.pdl.ticketdrop.integration.dispatcher.handler.MessageHandler
import com.pdl.ticketdrop.integration.dispatcher.retry.NoRetryPolicy
import com.pdl.ticketdrop.integration.dispatcher.retry.RetryPolicy
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class PoolIsolationTest {

    private val paymentsPool = Executors.newSingleThreadExecutor()
    private val importsPool = Executors.newSingleThreadExecutor()
    private val release = CountDownLatch(1)

    @AfterEach
    fun stop() {
        release.countDown()
        paymentsPool.shutdownNow()
        importsPool.shutdownNow()
    }

    private val slowPayments = object : MessageHandler<PaymentResultMessage> {
        override val messageType = PaymentResultMessage::class
        override val pool = "payments"
        override val retryPolicy: RetryPolicy = NoRetryPolicy
        override fun handle(message: PaymentResultMessage) {
            release.await()
        }
    }

    private val threadOfImport = mutableListOf<String>()
    private val imports = object : MessageHandler<PaymentFailedMessage> {
        override val messageType = PaymentFailedMessage::class
        override val pool = "imports"
        override val retryPolicy: RetryPolicy = NoRetryPolicy
        override fun handle(message: PaymentFailedMessage) {
            threadOfImport += Thread.currentThread().name
        }
    }

    @Test
    fun `a busy pool does not block messages of another type`() {
        val dispatcher = MessageDispatcher(
            listOf(slowPayments, imports),
            mapOf("payments" to paymentsPool, "imports" to importsPool),
            FakeIntegrationLogDao(),
            object : DeadLetterPort {
                override fun send(message: InboundMessage, error: Throwable) = Unit
            },
        )

        val blocked = dispatcher.dispatch(PaymentResultMessage(PaymentResultDto(1, PaymentOutcome.PAID, "p")))
        val other = dispatcher.dispatch(PaymentFailedMessage(2, "x"))

        assertThat(other.get(2, TimeUnit.SECONDS)).isEqualTo(DispatchOutcome.HANDLED)
        assertThat(blocked).isNotDone()
        assertThat(threadOfImport).hasSize(1)
        release.countDown()
        assertThat(blocked.get(2, TimeUnit.SECONDS)).isEqualTo(DispatchOutcome.HANDLED)
    }
}
