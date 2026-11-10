# Phase 3a — Payment Integration Implementation Plan (Part 2: Tasks 4–6)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

Goal, architecture and Global Constraints: see Part 1 (`2026-11-10-phase-3a-payments-part-1.md`). They apply here unchanged.

---

### Task 4: Integration parent, common module and dispatcher

**Files:**
- Modify: `pom.xml` (Camel BOMs, `integration` module, dependencyManagement entries)
- Create: `integration/pom.xml`
- Create: `integration/integration-common/pom.xml`
- Create: `integration/integration-common/src/main/kotlin/com/pdl/ticketdrop/integration/common/message/InboundMessage.kt`
- Create: `integration/integration-common/src/main/kotlin/com/pdl/ticketdrop/integration/common/message/PaymentResultMessage.kt`
- Create: `integration/integration-common/src/main/kotlin/com/pdl/ticketdrop/integration/common/message/PaymentFailedMessage.kt`
- Create: `integration/integration-common/src/main/kotlin/com/pdl/ticketdrop/integration/common/deadletter/DeadLetterPort.kt`
- Create: `integration/integration-common/src/main/kotlin/com/pdl/ticketdrop/integration/common/deadletter/CamelDeadLetterPublisher.kt`
- Create: `integration/integration-common/src/main/kotlin/com/pdl/ticketdrop/integration/common/camel/TransportRetryProperties.kt`
- Create: `integration/integration-common/src/main/kotlin/com/pdl/ticketdrop/integration/common/camel/IntegrationCommonConfig.kt`
- Create: `integration/integration-common/src/main/kotlin/com/pdl/ticketdrop/integration/common/camel/TransportRouteBuilder.kt`
- Test: `integration/integration-common/src/test/kotlin/com/pdl/ticketdrop/integration/common/camel/TransportRouteBuilderTest.kt`
- Test: `integration/integration-common/src/test/kotlin/com/pdl/ticketdrop/integration/common/deadletter/CamelDeadLetterPublisherTest.kt`
- Create: `integration/integration-dispatcher/pom.xml`
- Create: `integration/integration-dispatcher/src/main/kotlin/com/pdl/ticketdrop/integration/dispatcher/retry/RetryPolicy.kt`
- Create: `integration/integration-dispatcher/src/main/kotlin/com/pdl/ticketdrop/integration/dispatcher/retry/NoRetryPolicy.kt`
- Create: `integration/integration-dispatcher/src/main/kotlin/com/pdl/ticketdrop/integration/dispatcher/retry/ExponentialBackoffRetryPolicy.kt`
- Create: `integration/integration-dispatcher/src/main/kotlin/com/pdl/ticketdrop/integration/dispatcher/retry/TransientErrors.kt`
- Create: `integration/integration-dispatcher/src/main/kotlin/com/pdl/ticketdrop/integration/dispatcher/retry/Sleeper.kt`
- Create: `integration/integration-dispatcher/src/main/kotlin/com/pdl/ticketdrop/integration/dispatcher/handler/MessageHandler.kt`
- Create: `integration/integration-dispatcher/src/main/kotlin/com/pdl/ticketdrop/integration/dispatcher/DispatchOutcome.kt`
- Create: `integration/integration-dispatcher/src/main/kotlin/com/pdl/ticketdrop/integration/dispatcher/UnroutableMessageException.kt`
- Create: `integration/integration-dispatcher/src/main/kotlin/com/pdl/ticketdrop/integration/dispatcher/MessageDispatcher.kt`
- Create: `integration/integration-dispatcher/src/main/kotlin/com/pdl/ticketdrop/integration/dispatcher/config/DispatcherPools.kt`
- Create: `integration/integration-dispatcher/src/main/kotlin/com/pdl/ticketdrop/integration/dispatcher/config/DispatcherConfig.kt`
- Test: `integration/integration-dispatcher/src/test/kotlin/com/pdl/ticketdrop/integration/dispatcher/MessageDispatcherTest.kt`
- Test: `integration/integration-dispatcher/src/test/kotlin/com/pdl/ticketdrop/integration/dispatcher/PoolIsolationTest.kt`
- Test: `integration/integration-dispatcher/src/test/kotlin/com/pdl/ticketdrop/integration/dispatcher/retry/ExponentialBackoffRetryPolicyTest.kt`

**Interfaces:**
- Consumes: `IntegrationLogDao`, `IntegrationLogDto`, `IntegrationStatus`, `PaymentResultDto`, `TicketDropException`, `FakeIntegrationLogDao` (Part 1).
- Produces:
  - `sealed interface InboundMessage { val channel: String; val payloadRef: String }`; `PaymentResultMessage(result: PaymentResultDto)` (channel `jms:payments.results`); `PaymentFailedMessage(orderId: Long, reason: String)` (channel `http:payment-provider`). Phase 3b adds more subtypes here.
  - `DeadLetterPort.send(message: InboundMessage, error: Throwable)`; bean `CamelDeadLetterPublisher` (default endpoint `jms:queue:dlq`, property `ticketdrop.integration.dlq-uri`).
  - `TransportRetryProperties` (`ticketdrop.integration.retry.*`: `maximum-redeliveries` 3, `redelivery-delay` 1s, `backoff-multiplier` 2.0, `maximum-redelivery-delay` 10s).
  - `abstract class TransportRouteBuilder(retry)` with `abstract fun onTransportFailure(definition: OnExceptionDefinition)`, `abstract fun configureRoutes()`, and `companion fun attempts(exchange: Exchange): Int`.
  - `RetryPolicy { maxAttempts; isRetryable(error); delayBeforeAttempt(attempt) }`, `NoRetryPolicy`, `ExponentialBackoffRetryPolicy(maxAttempts, initialDelay, multiplier, retryOn)`, `TransientErrors.isTransient(error)`, `RetryPolicies.transientDataErrors(maxAttempts = 3, initialDelay = 200ms)`.
  - `MessageHandler<T : InboundMessage> { messageType: KClass<T>; pool: String; retryPolicy: RetryPolicy; handle(message: T) }`.
  - `MessageDispatcher.dispatch(message: InboundMessage): CompletableFuture<DispatchOutcome>`; `DispatchOutcome { HANDLED, DEAD_LETTERED }`.
  - `DispatcherPools.PAYMENTS = "payments"`, `DispatcherPools.IMPORTS = "imports"`; beans `paymentsPool`, `importsPool` (`ThreadPoolTaskExecutor`), `messageDispatcher`.

- [ ] **Step 1: Build wiring**

Root `pom.xml`:
- `<modules>`: add `<module>integration</module>` after `<module>app</module>`.
- `<properties>`: add `<camel.version>4.18.4</camel.version>`.
- `<dependencyManagement><dependencies>`: right after the `spring-boot-dependencies` import add

```xml
            <dependency>
                <groupId>org.apache.camel</groupId>
                <artifactId>camel-bom</artifactId>
                <version>${camel.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
            <dependency>
                <groupId>org.apache.camel.springboot</groupId>
                <artifactId>camel-spring-boot-bom</artifactId>
                <version>${camel.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
```

  and after the `security` entry add one entry per integration module (all `<version>${revision}</version>`, groupId `com.pdl.ticketdrop.integration`): `integration-common`, `integration-dispatcher`, `payment-integration-handler`, `messaging-integration-handler`, `file-integration-handler`.

`integration/pom.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.pdl.ticketdrop</groupId>
        <artifactId>ticket-drop</artifactId>
        <version>${revision}</version>
    </parent>

    <groupId>com.pdl.ticketdrop.integration</groupId>
    <artifactId>integration</artifactId>
    <packaging>pom</packaging>

    <modules>
        <module>integration-common</module>
        <module>integration-dispatcher</module>
    </modules>
</project>
```

(Tasks 5–6 add the three handler modules to this list.)

`integration/integration-common/pom.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.pdl.ticketdrop.integration</groupId>
        <artifactId>integration</artifactId>
        <version>${revision}</version>
    </parent>

    <artifactId>integration-common</artifactId>

    <dependencies>
        <dependency>
            <groupId>com.pdl.ticketdrop.app</groupId>
            <artifactId>core</artifactId>
        </dependency>
        <dependency>
            <groupId>org.apache.camel.springboot</groupId>
            <artifactId>camel-spring-boot-starter</artifactId>
        </dependency>
        <dependency>
            <groupId>org.apache.camel.springboot</groupId>
            <artifactId>camel-direct-starter</artifactId>
        </dependency>
        <dependency>
            <groupId>org.apache.camel.springboot</groupId>
            <artifactId>camel-jms-starter</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-artemis</artifactId>
        </dependency>
        <dependency>
            <groupId>com.fasterxml.jackson.module</groupId>
            <artifactId>jackson-module-kotlin</artifactId>
        </dependency>

        <dependency>
            <groupId>org.apache.camel</groupId>
            <artifactId>camel-test-junit5</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.jetbrains.kotlin</groupId>
                <artifactId>kotlin-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

`integration/integration-dispatcher/pom.xml` — same parent/build as above, `<artifactId>integration-dispatcher</artifactId>`, dependencies:

```xml
    <dependencies>
        <dependency>
            <groupId>com.pdl.ticketdrop.integration</groupId>
            <artifactId>integration-common</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework</groupId>
            <artifactId>spring-context</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework</groupId>
            <artifactId>spring-tx</artifactId>
        </dependency>

        <dependency>
            <groupId>com.pdl.ticketdrop.app</groupId>
            <artifactId>app-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
```

- [ ] **Step 2: Messages, DLQ port, retry properties**

`integration/integration-common/src/main/kotlin/com/pdl/ticketdrop/integration/common/message/InboundMessage.kt`

```kotlin
package com.pdl.ticketdrop.integration.common.message

/** Everything that enters the system from outside and is handed to the dispatcher. */
sealed interface InboundMessage {
    /** Where it came from, e.g. "jms:payments.results"; written to TD_INTEGRATION_LOG.channel. */
    val channel: String

    /** Short business reference, e.g. "order:42"; written to TD_INTEGRATION_LOG.payload_ref. */
    val payloadRef: String
}
```

`integration/integration-common/src/main/kotlin/com/pdl/ticketdrop/integration/common/message/PaymentResultMessage.kt`

```kotlin
package com.pdl.ticketdrop.integration.common.message

import com.pdl.ticketdrop.dto.payment.PaymentResultDto

data class PaymentResultMessage(val result: PaymentResultDto) : InboundMessage {
    override val channel get() = "jms:payments.results"
    override val payloadRef get() = "order:${result.orderId}"
}
```

`integration/integration-common/src/main/kotlin/com/pdl/ticketdrop/integration/common/message/PaymentFailedMessage.kt`

```kotlin
package com.pdl.ticketdrop.integration.common.message

/** The payment provider could not be reached even after transport retries. */
data class PaymentFailedMessage(val orderId: Long, val reason: String) : InboundMessage {
    override val channel get() = "http:payment-provider"
    override val payloadRef get() = "order:$orderId"
}
```

`integration/integration-common/src/main/kotlin/com/pdl/ticketdrop/integration/common/deadletter/DeadLetterPort.kt`

```kotlin
package com.pdl.ticketdrop.integration.common.deadletter

import com.pdl.ticketdrop.integration.common.message.InboundMessage

interface DeadLetterPort {
    fun send(message: InboundMessage, error: Throwable)
}
```

`integration/integration-common/src/main/kotlin/com/pdl/ticketdrop/integration/common/deadletter/CamelDeadLetterPublisher.kt`

```kotlin
package com.pdl.ticketdrop.integration.common.deadletter

import com.fasterxml.jackson.databind.ObjectMapper
import com.pdl.ticketdrop.integration.common.message.InboundMessage
import org.apache.camel.ProducerTemplate
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component

@Component
class CamelDeadLetterPublisher(
    private val producerTemplate: ProducerTemplate,
    private val objectMapper: ObjectMapper,
    @Value("\${ticketdrop.integration.dlq-uri:jms:queue:dlq}") private val endpointUri: String,
) : DeadLetterPort {

    override fun send(message: InboundMessage, error: Throwable) {
        val record = mapOf(
            "messageType" to message::class.simpleName,
            "channel" to message.channel,
            "payloadRef" to message.payloadRef,
            "error" to (error.message ?: error::class.simpleName),
            "message" to message,
        )
        producerTemplate.sendBody(endpointUri, objectMapper.writeValueAsString(record))
    }
}
```

`integration/integration-common/src/main/kotlin/com/pdl/ticketdrop/integration/common/camel/TransportRetryProperties.kt`

```kotlin
package com.pdl.ticketdrop.integration.common.camel

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

@ConfigurationProperties("ticketdrop.integration.retry")
data class TransportRetryProperties(
    val maximumRedeliveries: Int = 3,
    val redeliveryDelay: Duration = Duration.ofSeconds(1),
    val backoffMultiplier: Double = 2.0,
    val maximumRedeliveryDelay: Duration = Duration.ofSeconds(10),
)
```

`integration/integration-common/src/main/kotlin/com/pdl/ticketdrop/integration/common/camel/IntegrationCommonConfig.kt`

```kotlin
package com.pdl.ticketdrop.integration.common.camel

import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Configuration

@Configuration
@EnableConfigurationProperties(TransportRetryProperties::class)
class IntegrationCommonConfig
```

- [ ] **Step 3: Write the failing transport-retry and DLQ tests**

`integration/integration-common/src/test/kotlin/com/pdl/ticketdrop/integration/common/camel/TransportRouteBuilderTest.kt`

```kotlin
package com.pdl.ticketdrop.integration.common.camel

import org.apache.camel.impl.DefaultCamelContext
import org.apache.camel.model.OnExceptionDefinition
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.io.IOException
import java.time.Duration
import java.util.concurrent.atomic.AtomicInteger

class TransportRouteBuilderTest {

    private val retry = TransportRetryProperties(
        maximumRedeliveries = 3,
        redeliveryDelay = Duration.ofMillis(1),
        maximumRedeliveryDelay = Duration.ofMillis(5),
    )

    private class FlakyRoute(retry: TransportRetryProperties, private val failuresBeforeSuccess: Int) : TransportRouteBuilder(retry) {
        val calls = AtomicInteger()
        var failedAfterAttempts: Int? = null
        var succeededAfterAttempts: Int? = null

        override fun onTransportFailure(definition: OnExceptionDefinition) {
            definition.handled(true).process { failedAfterAttempts = exhaustedAttempts }
        }

        override fun configureRoutes() {
            from("direct:flaky")
                .process { if (calls.incrementAndGet() <= failuresBeforeSuccess) throw IOException("down") }
                .process { succeededAfterAttempts = attempts(it) }
        }
    }

    private fun run(route: FlakyRoute) {
        DefaultCamelContext().use { context ->
            context.addRoutes(route)
            context.start()
            context.createProducerTemplate().sendBody("direct:flaky", "x")
        }
    }

    @Test
    fun `retries the failing step with redeliveries, then hands over to the failure handler`() {
        val route = FlakyRoute(retry, failuresBeforeSuccess = 99)
        run(route)

        assertThat(route.calls.get()).isEqualTo(4)
        assertThat(route.failedAfterAttempts).isEqualTo(4)
        assertThat(route.succeededAfterAttempts).isNull()
    }

    @Test
    fun `succeeds after transient failures and counts the attempts`() {
        val route = FlakyRoute(retry, failuresBeforeSuccess = 2)
        run(route)

        assertThat(route.calls.get()).isEqualTo(3)
        assertThat(route.succeededAfterAttempts).isEqualTo(3)
        assertThat(route.failedAfterAttempts).isNull()
    }
}
```

`integration/integration-common/src/test/kotlin/com/pdl/ticketdrop/integration/common/deadletter/CamelDeadLetterPublisherTest.kt`

```kotlin
package com.pdl.ticketdrop.integration.common.deadletter

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.pdl.ticketdrop.integration.common.message.PaymentFailedMessage
import org.apache.camel.component.mock.MockEndpoint
import org.apache.camel.impl.DefaultCamelContext
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class CamelDeadLetterPublisherTest {

    @Test
    fun `publishes the message and the error as json`() {
        DefaultCamelContext().use { context ->
            context.start()
            val publisher = CamelDeadLetterPublisher(context.createProducerTemplate(), jacksonObjectMapper(), "mock:dlq")

            publisher.send(PaymentFailedMessage(7, "provider down"), IllegalStateException("gave up"))

            val dlq = context.getEndpoint("mock:dlq", MockEndpoint::class.java)
            val body = dlq.receivedExchanges.single().message.getBody(String::class.java)
            assertThat(body).contains("\"messageType\":\"PaymentFailedMessage\"", "\"payloadRef\":\"order:7\"", "\"error\":\"gave up\"")
        }
    }
}
```

Run: `mvn -q -pl integration/integration-common -am test`
Expected: compilation FAIL, `Unresolved reference 'TransportRouteBuilder'`.

- [ ] **Step 4: Template Method route base**

`integration/integration-common/src/main/kotlin/com/pdl/ticketdrop/integration/common/camel/TransportRouteBuilder.kt`

```kotlin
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
        /** Total attempts so far: the first try plus Camel's redeliveries. */
        fun attempts(exchange: Exchange): Int =
            1 + (exchange.message.getHeader(Exchange.REDELIVERY_COUNTER, Int::class.javaObjectType) ?: 0)
    }
}
```

Run: `mvn -q -pl integration/integration-common -am test`
Expected: BUILD SUCCESS; integration-common `Tests run: 3`.

- [ ] **Step 5: Write the failing dispatcher tests**

`integration/integration-dispatcher/src/test/kotlin/com/pdl/ticketdrop/integration/dispatcher/MessageDispatcherTest.kt`

```kotlin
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
```

`integration/integration-dispatcher/src/test/kotlin/com/pdl/ticketdrop/integration/dispatcher/PoolIsolationTest.kt`

```kotlin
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
```

`integration/integration-dispatcher/src/test/kotlin/com/pdl/ticketdrop/integration/dispatcher/retry/ExponentialBackoffRetryPolicyTest.kt`

```kotlin
package com.pdl.ticketdrop.integration.dispatcher.retry

import com.pdl.ticketdrop.exception.ValidationException
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.dao.CannotAcquireLockException
import java.time.Duration

class ExponentialBackoffRetryPolicyTest {

    private val policy = RetryPolicies.transientDataErrors()

    @Test
    fun `doubles the delay before each further attempt`() {
        assertThat(policy.maxAttempts).isEqualTo(3)
        assertThat(policy.delayBeforeAttempt(2)).isEqualTo(Duration.ofMillis(200))
        assertThat(policy.delayBeforeAttempt(3)).isEqualTo(Duration.ofMillis(400))
    }

    @Test
    fun `retries lock problems, also when wrapped, but not business errors`() {
        assertThat(policy.isRetryable(CannotAcquireLockException("lock timeout"))).isTrue()
        assertThat(policy.isRetryable(RuntimeException("wrapped", CannotAcquireLockException("lock")))).isTrue()
        assertThat(policy.isRetryable(ValidationException("bad"))).isFalse()
        assertThat(policy.isRetryable(IllegalStateException("bug"))).isFalse()
    }
}
```

Run: `mvn -q -pl integration/integration-dispatcher -am test`
Expected: compilation FAIL, `Unresolved reference 'MessageDispatcher'`.

- [ ] **Step 6: Retry policies**

`integration/integration-dispatcher/src/main/kotlin/com/pdl/ticketdrop/integration/dispatcher/retry/RetryPolicy.kt`

```kotlin
package com.pdl.ticketdrop.integration.dispatcher.retry

import java.time.Duration

/** Strategy deciding whether and when a failed handler call is tried again. */
interface RetryPolicy {
    /** Total attempts including the first one. */
    val maxAttempts: Int

    fun isRetryable(error: Throwable): Boolean

    /** Wait before attempt number `attempt` (2 = first retry). */
    fun delayBeforeAttempt(attempt: Int): Duration
}
```

`integration/integration-dispatcher/src/main/kotlin/com/pdl/ticketdrop/integration/dispatcher/retry/NoRetryPolicy.kt`

```kotlin
package com.pdl.ticketdrop.integration.dispatcher.retry

import java.time.Duration

object NoRetryPolicy : RetryPolicy {
    override val maxAttempts = 1
    override fun isRetryable(error: Throwable) = false
    override fun delayBeforeAttempt(attempt: Int): Duration = Duration.ZERO
}
```

`integration/integration-dispatcher/src/main/kotlin/com/pdl/ticketdrop/integration/dispatcher/retry/ExponentialBackoffRetryPolicy.kt`

```kotlin
package com.pdl.ticketdrop.integration.dispatcher.retry

import java.time.Duration
import kotlin.math.pow

class ExponentialBackoffRetryPolicy(
    override val maxAttempts: Int,
    private val initialDelay: Duration,
    private val multiplier: Double,
    private val retryOn: (Throwable) -> Boolean,
) : RetryPolicy {

    init {
        require(maxAttempts >= 1) { "maxAttempts must be at least 1" }
    }

    override fun isRetryable(error: Throwable) = retryOn(error)

    override fun delayBeforeAttempt(attempt: Int): Duration =
        Duration.ofMillis((initialDelay.toMillis() * multiplier.pow(attempt - 2)).toLong())
}

object RetryPolicies {
    /** Payment and import handlers: retry only deadlocks / lock timeouts and other transient DB errors. */
    fun transientDataErrors(maxAttempts: Int = 3, initialDelay: Duration = Duration.ofMillis(200)): RetryPolicy =
        ExponentialBackoffRetryPolicy(maxAttempts, initialDelay, 2.0, TransientErrors::isTransient)
}
```

`integration/integration-dispatcher/src/main/kotlin/com/pdl/ticketdrop/integration/dispatcher/retry/TransientErrors.kt`

```kotlin
package com.pdl.ticketdrop.integration.dispatcher.retry

import com.pdl.ticketdrop.exception.TicketDropException
import org.springframework.dao.TransientDataAccessException

object TransientErrors {
    /** True when the error or any of its causes is a transient data access problem (deadlock, lock timeout, ...). */
    fun isTransient(error: Throwable): Boolean {
        if (error is TicketDropException) return false
        return generateSequence(error) { it.cause }.any { it is TransientDataAccessException }
    }
}
```

`integration/integration-dispatcher/src/main/kotlin/com/pdl/ticketdrop/integration/dispatcher/retry/Sleeper.kt`

```kotlin
package com.pdl.ticketdrop.integration.dispatcher.retry

import java.time.Duration

fun interface Sleeper {
    fun sleep(duration: Duration)
}

object ThreadSleeper : Sleeper {
    override fun sleep(duration: Duration) = Thread.sleep(duration.toMillis())
}
```

- [ ] **Step 7: Handler contract and dispatcher**

`integration/integration-dispatcher/src/main/kotlin/com/pdl/ticketdrop/integration/dispatcher/handler/MessageHandler.kt`

```kotlin
package com.pdl.ticketdrop.integration.dispatcher.handler

import com.pdl.ticketdrop.integration.common.message.InboundMessage
import com.pdl.ticketdrop.integration.dispatcher.retry.RetryPolicy
import kotlin.reflect.KClass

/** Command handler for one inbound message type; runs on the named dispatcher pool. */
interface MessageHandler<T : InboundMessage> {
    val messageType: KClass<T>
    val pool: String
    val retryPolicy: RetryPolicy
    fun handle(message: T)
}
```

`integration/integration-dispatcher/src/main/kotlin/com/pdl/ticketdrop/integration/dispatcher/DispatchOutcome.kt`

```kotlin
package com.pdl.ticketdrop.integration.dispatcher

enum class DispatchOutcome { HANDLED, DEAD_LETTERED }
```

`integration/integration-dispatcher/src/main/kotlin/com/pdl/ticketdrop/integration/dispatcher/UnroutableMessageException.kt`

```kotlin
package com.pdl.ticketdrop.integration.dispatcher

import com.pdl.ticketdrop.integration.common.message.InboundMessage

class UnroutableMessageException(message: InboundMessage) :
    RuntimeException("No handler for ${message::class.simpleName}")
```

`integration/integration-dispatcher/src/main/kotlin/com/pdl/ticketdrop/integration/dispatcher/MessageDispatcher.kt`

```kotlin
package com.pdl.ticketdrop.integration.dispatcher

import com.pdl.ticketdrop.dao.IntegrationLogDao
import com.pdl.ticketdrop.dto.integration.IntegrationLogDto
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
        integrationLogDao.record(IntegrationLogDto(message.channel, "IN", message.payloadRef, status, error, attempts))
}
```

- [ ] **Step 8: Pools and Spring wiring**

`integration/integration-dispatcher/src/main/kotlin/com/pdl/ticketdrop/integration/dispatcher/config/DispatcherPools.kt`

```kotlin
package com.pdl.ticketdrop.integration.dispatcher.config

object DispatcherPools {
    const val PAYMENTS = "payments"
    const val IMPORTS = "imports"
    const val PAYMENTS_BEAN = "paymentsPool"
    const val IMPORTS_BEAN = "importsPool"
}
```

`integration/integration-dispatcher/src/main/kotlin/com/pdl/ticketdrop/integration/dispatcher/config/DispatcherConfig.kt`

```kotlin
package com.pdl.ticketdrop.integration.dispatcher.config

import com.pdl.ticketdrop.dao.IntegrationLogDao
import com.pdl.ticketdrop.integration.common.deadletter.DeadLetterPort
import com.pdl.ticketdrop.integration.dispatcher.MessageDispatcher
import com.pdl.ticketdrop.integration.dispatcher.handler.MessageHandler
import org.springframework.beans.factory.ObjectProvider
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor
import java.util.concurrent.ThreadPoolExecutor

@Configuration
class DispatcherConfig {

    @Bean(DispatcherPools.PAYMENTS_BEAN)
    fun paymentsPool() = pool("payments-", threads = 8, queue = 500)

    @Bean(DispatcherPools.IMPORTS_BEAN)
    fun importsPool() = pool("imports-", threads = 2, queue = 1000)

    @Bean
    fun messageDispatcher(
        handlers: ObjectProvider<MessageHandler<*>>,
        @Qualifier(DispatcherPools.PAYMENTS_BEAN) paymentsPool: ThreadPoolTaskExecutor,
        @Qualifier(DispatcherPools.IMPORTS_BEAN) importsPool: ThreadPoolTaskExecutor,
        integrationLogDao: IntegrationLogDao,
        deadLetterPort: DeadLetterPort,
    ) = MessageDispatcher(
        handlers.orderedStream().toList(),
        mapOf(DispatcherPools.PAYMENTS to paymentsPool, DispatcherPools.IMPORTS to importsPool),
        integrationLogDao,
        deadLetterPort,
    )

    /** Fixed size; when the queue is full the submitting thread runs the task itself (backpressure). */
    private fun pool(prefix: String, threads: Int, queue: Int) = ThreadPoolTaskExecutor().apply {
        corePoolSize = threads
        maxPoolSize = threads
        queueCapacity = queue
        setThreadNamePrefix(prefix)
        setRejectedExecutionHandler(ThreadPoolExecutor.CallerRunsPolicy())
        setWaitForTasksToCompleteOnShutdown(true)
    }
}
```

- [ ] **Step 9: Run the dispatcher tests**

Run: `mvn -q -pl integration/integration-dispatcher -am test`
Expected: BUILD SUCCESS; integration-dispatcher `Tests run: 9` (6 + 1 + 2).

- [ ] **Step 10: Overview and commit locally**

In `docs/PROJECT_OVERVIEW.md` Phase 3: tick "`integration/` parent, `integration-common` …" and "`integration-dispatcher` …"; set Phase 3 state "2 of 9 tasks done" (Tasks 1–4 of the plan; the overview items are coarser); bump "Last updated".

```bash
git add pom.xml integration docs/PROJECT_OVERVIEW.md
git commit -m "feat(integration): add message dispatcher with per-type pools, retry policies, dlq and transport retry base"
```

Pause for review.

---

### Task 5: Payment integration handler — SEDA → HTTPS, results from Artemis, handlers

**Files:**
- Modify: `integration/pom.xml` (add `<module>payment-integration-handler</module>`)
- Create: `integration/payment-integration-handler/pom.xml`
- Create: `integration/payment-integration-handler/src/main/kotlin/com/pdl/ticketdrop/integration/payment/config/PaymentProperties.kt`
- Create: `integration/payment-integration-handler/src/main/kotlin/com/pdl/ticketdrop/integration/payment/config/PaymentIntegrationConfig.kt`
- Create: `integration/payment-integration-handler/src/main/kotlin/com/pdl/ticketdrop/integration/payment/CamelPaymentPort.kt`
- Create: `integration/payment-integration-handler/src/main/kotlin/com/pdl/ticketdrop/integration/payment/route/PaymentRequestRoute.kt`
- Create: `integration/payment-integration-handler/src/main/kotlin/com/pdl/ticketdrop/integration/payment/route/PaymentResultRoute.kt`
- Create: `integration/payment-integration-handler/src/main/kotlin/com/pdl/ticketdrop/integration/payment/handler/PaymentResultHandler.kt`
- Create: `integration/payment-integration-handler/src/main/kotlin/com/pdl/ticketdrop/integration/payment/handler/PaymentFailedHandler.kt`
- Test: `integration/payment-integration-handler/src/test/kotlin/com/pdl/ticketdrop/integration/payment/route/PaymentRequestRouteTest.kt`
- Test: `integration/payment-integration-handler/src/test/kotlin/com/pdl/ticketdrop/integration/payment/route/PaymentResultRouteTest.kt`
- Test: `integration/payment-integration-handler/src/test/kotlin/com/pdl/ticketdrop/integration/payment/handler/PaymentHandlersTest.kt`

**Interfaces:**
- Consumes: `PaymentPort`, `PaymentRequestDto`, `PaymentResultDto`, `PurchaseService`, `ConfirmPurchaseUseCaseReq`, `FailPurchaseUseCaseReq`, `IntegrationLogDao` (Part 1); everything from Task 4.
- Produces:
  - `PaymentProperties` (`ticketdrop.payment.*`): `provider-url` (required), `results-endpoint` (default `jms:queue:payments.results`), `consumers` (10), `truststore-path` (default empty = plain HTTP), `truststore-password`.
  - Bean `paymentSslContext` (`SSLContextParameters`, truststore JKS) only when `truststore-path` is set.
  - `CamelPaymentPort : PaymentPort` sending to `CamelPaymentPort.ENDPOINT = "seda:payments?size=1000"`.
  - Routes `payment-request` (SEDA → provider, logs `http:payment-provider` OUT with attempts; on exhaustion dispatches `PaymentFailedMessage`) and `payment-result` (results endpoint → `PaymentResultMessage` → dispatcher).
  - Handlers `PaymentResultHandler` (PAID → `confirm`, FAILED → `fail` with reason `payment declined`) and `PaymentFailedHandler` (→ `fail`), both on pool `payments` with `RetryPolicies.transientDataErrors()`.

- [ ] **Step 1: Module**

Add `<module>payment-integration-handler</module>` to `integration/pom.xml`.

`integration/payment-integration-handler/pom.xml` — parent `com.pdl.ticketdrop.integration:integration`, `<artifactId>payment-integration-handler</artifactId>`, kotlin plugin as in Task 4, dependencies:

```xml
    <dependencies>
        <dependency>
            <groupId>com.pdl.ticketdrop.integration</groupId>
            <artifactId>integration-dispatcher</artifactId>
        </dependency>
        <dependency>
            <groupId>org.apache.camel.springboot</groupId>
            <artifactId>camel-seda-starter</artifactId>
        </dependency>
        <dependency>
            <groupId>org.apache.camel.springboot</groupId>
            <artifactId>camel-http-starter</artifactId>
        </dependency>

        <dependency>
            <groupId>org.apache.camel</groupId>
            <artifactId>camel-test-junit5</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>com.pdl.ticketdrop.app</groupId>
            <artifactId>app-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.awaitility</groupId>
            <artifactId>awaitility</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
```

- [ ] **Step 2: Properties, SSL context, port**

`integration/payment-integration-handler/src/main/kotlin/com/pdl/ticketdrop/integration/payment/config/PaymentProperties.kt`

```kotlin
package com.pdl.ticketdrop.integration.payment.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("ticketdrop.payment")
data class PaymentProperties(
    val providerUrl: String,
    val resultsEndpoint: String = "jms:queue:payments.results",
    val consumers: Int = 10,
    /** Empty = no TLS trust configuration (plain HTTP, used in tests). */
    val truststorePath: String = "",
    val truststorePassword: String = "",
) {
    val tlsEnabled get() = truststorePath.isNotBlank()
}
```

`integration/payment-integration-handler/src/main/kotlin/com/pdl/ticketdrop/integration/payment/config/PaymentIntegrationConfig.kt`

```kotlin
package com.pdl.ticketdrop.integration.payment.config

import org.apache.camel.support.jsse.KeyStoreParameters
import org.apache.camel.support.jsse.SSLContextParameters
import org.apache.camel.support.jsse.TrustManagersParameters
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
@EnableConfigurationProperties(PaymentProperties::class)
class PaymentIntegrationConfig {

    /** Trusts the payment provider's certificate from the truststore JKS; an untrusted cert fails the TLS handshake. */
    @Bean(PAYMENT_SSL_CONTEXT)
    @ConditionalOnExpression("!'\${ticketdrop.payment.truststore-path:}'.isEmpty()")
    fun paymentSslContext(properties: PaymentProperties) = SSLContextParameters().apply {
        trustManagers = TrustManagersParameters().apply {
            keyStore = KeyStoreParameters().apply {
                resource = "file:${properties.truststorePath}"
                password = properties.truststorePassword
                type = "JKS"
            }
        }
    }

    companion object {
        const val PAYMENT_SSL_CONTEXT = "paymentSslContext"
    }
}
```

`integration/payment-integration-handler/src/main/kotlin/com/pdl/ticketdrop/integration/payment/CamelPaymentPort.kt`

```kotlin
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
```

- [ ] **Step 3: Write the failing route and handler tests**

`integration/payment-integration-handler/src/test/kotlin/com/pdl/ticketdrop/integration/payment/route/PaymentRequestRouteTest.kt`

```kotlin
package com.pdl.ticketdrop.integration.payment.route

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.pdl.ticketdrop.dto.payment.PaymentRequestDto
import com.pdl.ticketdrop.enums.IntegrationStatus
import com.pdl.ticketdrop.fakedao.integration.FakeIntegrationLogDao
import com.pdl.ticketdrop.integration.common.camel.TransportRetryProperties
import com.pdl.ticketdrop.integration.common.message.PaymentFailedMessage
import com.pdl.ticketdrop.integration.dispatcher.DispatchOutcome
import com.pdl.ticketdrop.integration.dispatcher.MessageDispatcher
import com.pdl.ticketdrop.integration.payment.CamelPaymentPort
import com.pdl.ticketdrop.integration.payment.config.PaymentProperties
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.apache.camel.component.mock.MockEndpoint
import org.apache.camel.impl.DefaultCamelContext
import org.assertj.core.api.Assertions.assertThat
import org.awaitility.Awaitility.await
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import java.io.IOException
import java.math.BigDecimal
import java.time.Duration
import java.util.concurrent.CompletableFuture

class PaymentRequestRouteTest {

    private val log = FakeIntegrationLogDao()
    private val dispatcher = mockk<MessageDispatcher> {
        every { dispatch(any()) } returns CompletableFuture.completedFuture(DispatchOutcome.HANDLED)
    }
    private val retry = TransportRetryProperties(3, Duration.ofMillis(1), 2.0, Duration.ofMillis(5))
    private val context = DefaultCamelContext().apply {
        addRoutes(PaymentRequestRoute(retry, PaymentProperties(providerUrl = "mock:provider"), jacksonObjectMapper(), log, dispatcher))
        start()
    }
    private val provider = context.getEndpoint("mock:provider", MockEndpoint::class.java)
    private val request = PaymentRequestDto(7, BigDecimal("300.00"), "JOD", "alice")

    @AfterEach
    fun stop() = context.stop()

    private fun send() = context.createProducerTemplate().sendBody(CamelPaymentPort.ENDPOINT, request)

    @Test
    fun `sends the request as json and logs one attempt`() {
        provider.expectedMessageCount(1)

        send()

        provider.assertIsSatisfied(2000)
        assertThat(provider.receivedExchanges.single().message.getBody(String::class.java)).contains("\"orderId\":7", "\"amount\":300.00")
        await().untilAsserted {
            assertThat(log.entries.single().status).isEqualTo(IntegrationStatus.SUCCESS)
            assertThat(log.entries.single().attempts).isEqualTo(1)
        }
    }

    @Test
    fun `retries a flaky provider and succeeds`() {
        provider.expectedMessageCount(3)
        provider.whenExchangeReceived(1) { throw IOException("connection reset") }
        provider.whenExchangeReceived(2) { throw IOException("connection reset") }

        send()

        provider.assertIsSatisfied(2000)
        await().untilAsserted { assertThat(log.entries.single().attempts).isEqualTo(3) }
        verify(exactly = 0) { dispatcher.dispatch(any()) }
    }

    @Test
    fun `fails the order through the dispatcher when the provider stays down`() {
        provider.whenAnyExchangeReceived { throw IOException("connection refused") }

        send()

        await().untilAsserted {
            verify { dispatcher.dispatch(match { it is PaymentFailedMessage && it.orderId == 7L }) }
            assertThat(log.entries.single().status).isEqualTo(IntegrationStatus.FAILED)
            assertThat(log.entries.single().attempts).isEqualTo(4)
        }
    }
}
```

`integration/payment-integration-handler/src/test/kotlin/com/pdl/ticketdrop/integration/payment/route/PaymentResultRouteTest.kt`

```kotlin
package com.pdl.ticketdrop.integration.payment.route

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.pdl.ticketdrop.dto.payment.PaymentResultDto
import com.pdl.ticketdrop.enums.PaymentOutcome
import com.pdl.ticketdrop.integration.common.message.PaymentResultMessage
import com.pdl.ticketdrop.integration.dispatcher.DispatchOutcome
import com.pdl.ticketdrop.integration.dispatcher.MessageDispatcher
import com.pdl.ticketdrop.integration.payment.config.PaymentProperties
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.apache.camel.impl.DefaultCamelContext
import org.junit.jupiter.api.Test
import java.util.concurrent.CompletableFuture

class PaymentResultRouteTest {

    @Test
    fun `turns a provider result into a dispatched message`() {
        val dispatcher = mockk<MessageDispatcher> {
            every { dispatch(any()) } returns CompletableFuture.completedFuture(DispatchOutcome.HANDLED)
        }
        val properties = PaymentProperties(providerUrl = "mock:unused", resultsEndpoint = "direct:results")

        DefaultCamelContext().use { context ->
            context.addRoutes(PaymentResultRoute(properties, jacksonObjectMapper(), dispatcher))
            context.start()
            context.createProducerTemplate().sendBody("direct:results", """{"orderId":5,"outcome":"PAID","paymentRef":"pay-9"}""")
        }

        verify { dispatcher.dispatch(PaymentResultMessage(PaymentResultDto(5, PaymentOutcome.PAID, "pay-9"))) }
    }
}
```

`integration/payment-integration-handler/src/test/kotlin/com/pdl/ticketdrop/integration/payment/handler/PaymentHandlersTest.kt`

```kotlin
package com.pdl.ticketdrop.integration.payment.handler

import com.pdl.ticketdrop.dto.payment.PaymentResultDto
import com.pdl.ticketdrop.enums.PaymentOutcome
import com.pdl.ticketdrop.integration.common.message.PaymentFailedMessage
import com.pdl.ticketdrop.integration.common.message.PaymentResultMessage
import com.pdl.ticketdrop.integration.dispatcher.config.DispatcherPools
import com.pdl.ticketdrop.service.PurchaseService
import com.pdl.ticketdrop.usecase.payment.request.ConfirmPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.request.FailPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.response.ConfirmPurchaseUseCaseRes
import com.pdl.ticketdrop.usecase.payment.response.FailPurchaseUseCaseRes
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class PaymentHandlersTest {

    private val purchaseService = mockk<PurchaseService> {
        every { confirm(any()) } returns ConfirmPurchaseUseCaseRes(true, 2)
        every { fail(any()) } returns FailPurchaseUseCaseRes(true)
    }

    @Test
    fun `paid result confirms the purchase`() {
        PaymentResultHandler(purchaseService).handle(PaymentResultMessage(PaymentResultDto(5, PaymentOutcome.PAID, "pay-9")))

        verify { purchaseService.confirm(ConfirmPurchaseUseCaseReq(5, "pay-9")) }
    }

    @Test
    fun `declined result fails the purchase`() {
        PaymentResultHandler(purchaseService).handle(PaymentResultMessage(PaymentResultDto(5, PaymentOutcome.FAILED, null)))

        verify { purchaseService.fail(FailPurchaseUseCaseReq(5, "payment declined")) }
    }

    @Test
    fun `unreachable provider fails the purchase and both handlers use the payments pool`() {
        val handler = PaymentFailedHandler(purchaseService)
        handler.handle(PaymentFailedMessage(6, "provider down"))

        verify { purchaseService.fail(FailPurchaseUseCaseReq(6, "provider down")) }
        assertThat(handler.pool).isEqualTo(DispatcherPools.PAYMENTS)
        assertThat(PaymentResultHandler(purchaseService).pool).isEqualTo(DispatcherPools.PAYMENTS)
    }
}
```

Run: `mvn -q -pl integration/payment-integration-handler -am test`
Expected: compilation FAIL, `Unresolved reference 'PaymentRequestRoute'`.

- [ ] **Step 4: Routes**

`integration/payment-integration-handler/src/main/kotlin/com/pdl/ticketdrop/integration/payment/route/PaymentRequestRoute.kt`

```kotlin
package com.pdl.ticketdrop.integration.payment.route

import com.fasterxml.jackson.databind.ObjectMapper
import com.pdl.ticketdrop.dao.IntegrationLogDao
import com.pdl.ticketdrop.dto.integration.IntegrationLogDto
import com.pdl.ticketdrop.dto.payment.PaymentRequestDto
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
        integrationLogDao.record(IntegrationLogDto(CHANNEL, "OUT", "order:$orderId", status, error, attempts))

    companion object {
        const val ROUTE_ID = "payment-request"
        const val CHANNEL = "http:payment-provider"
        const val ORDER_ID_HEADER = "TicketDropOrderId"
    }
}
```

`integration/payment-integration-handler/src/main/kotlin/com/pdl/ticketdrop/integration/payment/route/PaymentResultRoute.kt`

```kotlin
package com.pdl.ticketdrop.integration.payment.route

import com.fasterxml.jackson.databind.ObjectMapper
import com.pdl.ticketdrop.dto.payment.PaymentResultDto
import com.pdl.ticketdrop.integration.common.message.PaymentResultMessage
import com.pdl.ticketdrop.integration.dispatcher.MessageDispatcher
import com.pdl.ticketdrop.integration.payment.config.PaymentProperties
import org.apache.camel.builder.RouteBuilder
import org.springframework.stereotype.Component

/** Provider results from Artemis → dispatcher. Parsing failures are redelivered by the broker. */
@Component
class PaymentResultRoute(
    private val properties: PaymentProperties,
    private val objectMapper: ObjectMapper,
    private val dispatcher: MessageDispatcher,
) : RouteBuilder() {

    override fun configure() {
        from(properties.resultsEndpoint)
            .routeId(ROUTE_ID)
            .process { exchange ->
                val result = objectMapper.readValue(exchange.message.getBody(String::class.java), PaymentResultDto::class.java)
                dispatcher.dispatch(PaymentResultMessage(result))
            }
    }

    companion object {
        const val ROUTE_ID = "payment-result"
    }
}
```

- [ ] **Step 5: Handlers**

`integration/payment-integration-handler/src/main/kotlin/com/pdl/ticketdrop/integration/payment/handler/PaymentResultHandler.kt`

```kotlin
package com.pdl.ticketdrop.integration.payment.handler

import com.pdl.ticketdrop.enums.PaymentOutcome
import com.pdl.ticketdrop.integration.common.message.PaymentResultMessage
import com.pdl.ticketdrop.integration.dispatcher.config.DispatcherPools
import com.pdl.ticketdrop.integration.dispatcher.handler.MessageHandler
import com.pdl.ticketdrop.integration.dispatcher.retry.RetryPolicies
import com.pdl.ticketdrop.service.PurchaseService
import com.pdl.ticketdrop.usecase.payment.request.ConfirmPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.request.FailPurchaseUseCaseReq
import org.springframework.stereotype.Component

@Component
class PaymentResultHandler(private val purchaseService: PurchaseService) : MessageHandler<PaymentResultMessage> {
    override val messageType = PaymentResultMessage::class
    override val pool = DispatcherPools.PAYMENTS
    override val retryPolicy = RetryPolicies.transientDataErrors()

    override fun handle(message: PaymentResultMessage) {
        val result = message.result
        when (result.outcome) {
            PaymentOutcome.PAID -> purchaseService.confirm(ConfirmPurchaseUseCaseReq(result.orderId, result.paymentRef ?: "unknown"))
            PaymentOutcome.FAILED -> purchaseService.fail(FailPurchaseUseCaseReq(result.orderId, "payment declined"))
        }
    }
}
```

`integration/payment-integration-handler/src/main/kotlin/com/pdl/ticketdrop/integration/payment/handler/PaymentFailedHandler.kt`

```kotlin
package com.pdl.ticketdrop.integration.payment.handler

import com.pdl.ticketdrop.integration.common.message.PaymentFailedMessage
import com.pdl.ticketdrop.integration.dispatcher.config.DispatcherPools
import com.pdl.ticketdrop.integration.dispatcher.handler.MessageHandler
import com.pdl.ticketdrop.integration.dispatcher.retry.RetryPolicies
import com.pdl.ticketdrop.service.PurchaseService
import com.pdl.ticketdrop.usecase.payment.request.FailPurchaseUseCaseReq
import org.springframework.stereotype.Component

@Component
class PaymentFailedHandler(private val purchaseService: PurchaseService) : MessageHandler<PaymentFailedMessage> {
    override val messageType = PaymentFailedMessage::class
    override val pool = DispatcherPools.PAYMENTS
    override val retryPolicy = RetryPolicies.transientDataErrors()

    override fun handle(message: PaymentFailedMessage) {
        purchaseService.fail(FailPurchaseUseCaseReq(message.orderId, message.reason))
    }
}
```

- [ ] **Step 6: Run the module tests**

Run: `mvn -q -pl integration/payment-integration-handler -am test`
Expected: BUILD SUCCESS; payment-integration-handler `Tests run: 7` (3 + 1 + 3).

- [ ] **Step 7: Commit locally**

In `docs/PROJECT_OVERVIEW.md` Phase 3 bump "Last updated" (the payment item is ticked in Task 8 when it works end to end).

```bash
git add integration docs/PROJECT_OVERVIEW.md
git commit -m "feat(payment): add seda to https payment route with transport retry, artemis result route and handlers"
```

Pause for review.

---

### Task 6: Messaging and file handlers — seat events topic, e-ticket files

**Files:**
- Modify: `integration/pom.xml` (add `messaging-integration-handler`, `file-integration-handler`)
- Create: `integration/messaging-integration-handler/pom.xml`
- Create: `integration/messaging-integration-handler/src/main/kotlin/com/pdl/ticketdrop/integration/messaging/CamelSeatEventPort.kt`
- Test: `integration/messaging-integration-handler/src/test/kotlin/com/pdl/ticketdrop/integration/messaging/CamelSeatEventPortTest.kt`
- Create: `integration/file-integration-handler/pom.xml`
- Create: `integration/file-integration-handler/src/main/kotlin/com/pdl/ticketdrop/integration/file/CamelTicketExportPort.kt`
- Test: `integration/file-integration-handler/src/test/kotlin/com/pdl/ticketdrop/integration/file/CamelTicketExportPortTest.kt`

**Interfaces:**
- Consumes: `SeatEventPort`, `SeatEventDto`, `TicketExportPort`, `ETicketDto` (Part 1).
- Produces: `CamelSeatEventPort` (property `ticketdrop.messaging.seat-events-uri`, default `jms:topic:seat.events`); `CamelTicketExportPort` (property `ticketdrop.tickets.outbound-dir`, default `data/tickets/outbound`) writing `<dir>/<eventId>/<orderId>-<code>.json`.

- [ ] **Step 1: Modules**

Add both modules to `integration/pom.xml`. Both poms: parent `com.pdl.ticketdrop.integration:integration`, kotlin plugin, dependencies `com.pdl.ticketdrop.integration:integration-common` and test `org.apache.camel:camel-test-junit5`. The file module additionally depends on `org.apache.camel.springboot:camel-file-starter`.

- [ ] **Step 2: Write the failing tests**

`integration/messaging-integration-handler/src/test/kotlin/com/pdl/ticketdrop/integration/messaging/CamelSeatEventPortTest.kt`

```kotlin
package com.pdl.ticketdrop.integration.messaging

import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.pdl.ticketdrop.dto.seat.SeatEventDto
import com.pdl.ticketdrop.enums.SeatEventType
import org.apache.camel.component.mock.MockEndpoint
import org.apache.camel.impl.DefaultCamelContext
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.Instant

class CamelSeatEventPortTest {

    @Test
    fun `publishes the seat event as json`() {
        val mapper = jacksonObjectMapper().registerModule(JavaTimeModule()).disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
        DefaultCamelContext().use { context ->
            context.start()
            val port = CamelSeatEventPort(context.createProducerTemplate(), mapper, "mock:seat-events")

            port.publish(SeatEventDto(1, listOf(10, 11), SeatEventType.SOLD, Instant.parse("2026-11-10T10:00:00Z")))

            val body = context.getEndpoint("mock:seat-events", MockEndpoint::class.java)
                .receivedExchanges.single().message.getBody(String::class.java)
            assertThat(body).contains("\"type\":\"SOLD\"", "\"eventSeatIds\":[10,11]", "\"occurredAt\":\"2026-11-10T10:00:00Z\"")
        }
    }
}
```

`integration/file-integration-handler/src/test/kotlin/com/pdl/ticketdrop/integration/file/CamelTicketExportPortTest.kt`

```kotlin
package com.pdl.ticketdrop.integration.file

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.pdl.ticketdrop.dto.ticket.ETicketDto
import org.apache.camel.impl.DefaultCamelContext
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class CamelTicketExportPortTest {

    @TempDir
    lateinit var dir: Path

    @Test
    fun `writes one json file per ticket under the event folder`() {
        DefaultCamelContext().use { context ->
            context.start()
            val port = CamelTicketExportPort(context.createProducerTemplate(), jacksonObjectMapper(), dir.toString())

            port.export(
                listOf(
                    ETicketDto("AAAAAAAAAAAA", 5, 1, 10, "VIP", "A", 1, "alice"),
                    ETicketDto("BBBBBBBBBBBB", 5, 1, 11, "VIP", "A", 2, "alice"),
                ),
            )
        }

        val files = Files.list(dir.resolve("1")).map { it.fileName.toString() }.sorted().toList()
        assertThat(files).containsExactly("5-AAAAAAAAAAAA.json", "5-BBBBBBBBBBBB.json")
        assertThat(Files.readString(dir.resolve("1/5-AAAAAAAAAAAA.json"))).contains("\"seatNumber\":1", "\"customerRef\":\"alice\"")
    }
}
```

The messaging test needs `com.fasterxml.jackson.datatype:jackson-datatype-jsr310` on the test classpath; it comes with `spring-boot-starter-artemis` → `spring-boot-starter-json` through `integration-common`. If Maven reports it missing, add it as a test dependency (version managed by Spring Boot).

Run: `mvn -q -pl integration/messaging-integration-handler,integration/file-integration-handler -am test`
Expected: compilation FAIL, `Unresolved reference 'CamelSeatEventPort'` / `'CamelTicketExportPort'`.

- [ ] **Step 3: Ports**

`integration/messaging-integration-handler/src/main/kotlin/com/pdl/ticketdrop/integration/messaging/CamelSeatEventPort.kt`

```kotlin
package com.pdl.ticketdrop.integration.messaging

import com.fasterxml.jackson.databind.ObjectMapper
import com.pdl.ticketdrop.dto.seat.SeatEventDto
import com.pdl.ticketdrop.port.SeatEventPort
import org.apache.camel.ProducerTemplate
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component

/** Observer: every interested consumer subscribes to the seat events topic. */
@Component
class CamelSeatEventPort(
    private val producerTemplate: ProducerTemplate,
    private val objectMapper: ObjectMapper,
    @Value("\${ticketdrop.messaging.seat-events-uri:jms:topic:seat.events}") private val endpointUri: String,
) : SeatEventPort {

    override fun publish(event: SeatEventDto) {
        producerTemplate.sendBody(endpointUri, objectMapper.writeValueAsString(event))
    }
}
```

`integration/file-integration-handler/src/main/kotlin/com/pdl/ticketdrop/integration/file/CamelTicketExportPort.kt`

```kotlin
package com.pdl.ticketdrop.integration.file

import com.fasterxml.jackson.databind.ObjectMapper
import com.pdl.ticketdrop.dto.ticket.ETicketDto
import com.pdl.ticketdrop.port.TicketExportPort
import org.apache.camel.Exchange
import org.apache.camel.ProducerTemplate
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component

@Component
class CamelTicketExportPort(
    private val producerTemplate: ProducerTemplate,
    private val objectMapper: ObjectMapper,
    @Value("\${ticketdrop.tickets.outbound-dir:data/tickets/outbound}") private val outboundDir: String,
) : TicketExportPort {

    override fun export(tickets: List<ETicketDto>) {
        tickets.forEach { ticket ->
            producerTemplate.sendBodyAndHeader(
                "file:$outboundDir/${ticket.eventId}",
                objectMapper.writeValueAsString(ticket),
                Exchange.FILE_NAME,
                "${ticket.orderId}-${ticket.code}.json",
            )
        }
    }
}
```

- [ ] **Step 4: Run the tests**

Run: `mvn -q -pl integration/messaging-integration-handler,integration/file-integration-handler -am test`
Expected: BUILD SUCCESS; 1 test in each module.

- [ ] **Step 5: Overview and commit locally**

In `docs/PROJECT_OVERVIEW.md` Phase 3 tick "Seat events on an ActiveMQ topic" (rename the item to "Seat events on an Artemis topic"); bump "Last updated".

```bash
git add integration docs/PROJECT_OVERVIEW.md
git commit -m "feat(integration): publish seat events to artemis topic and export e-tickets as files"
```

Pause for review.

---

Next: Tasks 7–9 in `2026-11-10-phase-3a-payments-part-3.md`.
