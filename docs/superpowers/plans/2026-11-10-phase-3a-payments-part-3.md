# Phase 3a — Payment Integration Implementation Plan (Part 3: Tasks 7–9)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

Goal, architecture and Global Constraints: see Part 1 (`2026-11-10-phase-3a-payments-part-1.md`). They apply here unchanged.

---

### Task 7: Payment mock — a separate app over HTTPS that answers on Artemis

**Files:**
- Modify: `pom.xml` (add `<module>payment-mock</module>`)
- Create: `payment-mock/pom.xml`
- Create: `payment-mock/src/main/kotlin/com/pdl/ticketdrop/paymentmock/PaymentMockApplication.kt`
- Create: `payment-mock/src/main/kotlin/com/pdl/ticketdrop/paymentmock/MockProperties.kt`
- Create: `payment-mock/src/main/kotlin/com/pdl/ticketdrop/paymentmock/DelayedRunner.kt`
- Create: `payment-mock/src/main/kotlin/com/pdl/ticketdrop/paymentmock/PaymentResultPublisher.kt`
- Create: `payment-mock/src/main/kotlin/com/pdl/ticketdrop/paymentmock/PaymentController.kt`
- Create: `payment-mock/src/main/resources/application.yml`
- Test: `payment-mock/src/test/kotlin/com/pdl/ticketdrop/paymentmock/PaymentResultPublisherTest.kt`
- Test: `payment-mock/src/test/kotlin/com/pdl/ticketdrop/paymentmock/PaymentControllerTest.kt`

**Interfaces:**
- Produces: runnable `payment-mock/target/payment-mock-1.0-SNAPSHOT.jar`; `POST https://localhost:9443/payments {orderId, amount, currency, customerRef}` → `202 {paymentRef}`; 1–3 s later publishes `{"orderId", "outcome", "paymentRef"}` (same shape as `PaymentResultDto`) to Artemis queue `payments.results`. Customers listed in `payment-mock.decline-customers` (default `customer2`) are declined.

- [ ] **Step 1: Module**

Add `<module>payment-mock</module>` to the root `pom.xml` modules.

`payment-mock/pom.xml`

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

    <artifactId>payment-mock</artifactId>

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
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
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.jetbrains.kotlin</groupId>
                <artifactId>kotlin-maven-plugin</artifactId>
            </plugin>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <executions>
                    <execution>
                        <goals><goal>repackage</goal></goals>
                    </execution>
                </executions>
            </plugin>
        </plugins>
    </build>
</project>
```

- [ ] **Step 2: Write the failing tests**

`payment-mock/src/test/kotlin/com/pdl/ticketdrop/paymentmock/PaymentResultPublisherTest.kt`

```kotlin
package com.pdl.ticketdrop.paymentmock

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test
import org.springframework.jms.core.JmsTemplate
import java.math.BigDecimal
import java.time.Duration

class PaymentResultPublisherTest {

    private val jms = mockk<JmsTemplate>(relaxed = true)
    private val delays = mutableListOf<Duration>()
    private val runNow = DelayedRunner { delay, task -> delays += delay; task() }
    private val properties = MockProperties(minDelay = Duration.ofSeconds(1), maxDelay = Duration.ofSeconds(3))
    private val publisher = PaymentResultPublisher(jms, jacksonObjectMapper(), properties, runNow)

    @Test
    fun `publishes PAID for a normal customer after a delay in range`() {
        publisher.schedule(PaymentRequest(7, BigDecimal("300.00"), "JOD", "customer1"), "pay-1")

        verify { jms.convertAndSend("payments.results", """{"orderId":7,"outcome":"PAID","paymentRef":"pay-1"}""") }
        assert(delays.single() in Duration.ofSeconds(1)..Duration.ofSeconds(3))
    }

    @Test
    fun `declines configured customers`() {
        publisher.schedule(PaymentRequest(8, BigDecimal("50.00"), "JOD", "customer2"), "pay-2")

        verify { jms.convertAndSend("payments.results", """{"orderId":8,"outcome":"FAILED","paymentRef":"pay-2"}""") }
    }
}
```

`payment-mock/src/test/kotlin/com/pdl/ticketdrop/paymentmock/PaymentControllerTest.kt`

```kotlin
package com.pdl.ticketdrop.paymentmock

import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import java.math.BigDecimal

class PaymentControllerTest {

    private val publisher = mockk<PaymentResultPublisher>(relaxed = true)
    private val mockMvc = MockMvcBuilders.standaloneSetup(PaymentController(publisher)).build()

    @Test
    fun `accepts the payment and schedules the result`() {
        mockMvc.post("/payments") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"orderId":7,"amount":300.00,"currency":"JOD","customerRef":"customer1"}"""
        }.andExpect {
            status { isAccepted() }
            jsonPath("\$.paymentRef") { exists() }
        }

        verify { publisher.schedule(PaymentRequest(7, BigDecimal("300.00"), "JOD", "customer1"), any()) }
    }
}
```

Run: `mvn -q -pl payment-mock test`
Expected: compilation FAIL, `Unresolved reference 'PaymentResultPublisher'`.

- [ ] **Step 3: Mock code**

`payment-mock/src/main/kotlin/com/pdl/ticketdrop/paymentmock/PaymentMockApplication.kt`

```kotlin
package com.pdl.ticketdrop.paymentmock

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.runApplication

@SpringBootApplication
@EnableConfigurationProperties(MockProperties::class)
class PaymentMockApplication

fun main(args: Array<String>) {
    runApplication<PaymentMockApplication>(*args)
}
```

`payment-mock/src/main/kotlin/com/pdl/ticketdrop/paymentmock/MockProperties.kt`

```kotlin
package com.pdl.ticketdrop.paymentmock

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

@ConfigurationProperties("payment-mock")
data class MockProperties(
    val minDelay: Duration = Duration.ofSeconds(1),
    val maxDelay: Duration = Duration.ofSeconds(3),
    val declineCustomers: List<String> = listOf("customer2"),
    val resultsQueue: String = "payments.results",
)
```

`payment-mock/src/main/kotlin/com/pdl/ticketdrop/paymentmock/DelayedRunner.kt`

```kotlin
package com.pdl.ticketdrop.paymentmock

import org.springframework.stereotype.Component
import java.time.Duration
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

fun interface DelayedRunner {
    fun runAfter(delay: Duration, task: () -> Unit)
}

@Component
class ScheduledDelayedRunner : DelayedRunner {
    private val scheduler = Executors.newScheduledThreadPool(2)

    override fun runAfter(delay: Duration, task: () -> Unit) {
        scheduler.schedule(task, delay.toMillis(), TimeUnit.MILLISECONDS)
    }
}
```

`payment-mock/src/main/kotlin/com/pdl/ticketdrop/paymentmock/PaymentResultPublisher.kt`

```kotlin
package com.pdl.ticketdrop.paymentmock

import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.jms.core.JmsTemplate
import org.springframework.stereotype.Component
import java.math.BigDecimal
import java.time.Duration
import kotlin.random.Random

data class PaymentRequest(val orderId: Long, val amount: BigDecimal, val currency: String, val customerRef: String)

@Component
class PaymentResultPublisher(
    private val jmsTemplate: JmsTemplate,
    private val objectMapper: ObjectMapper,
    private val properties: MockProperties,
    private val delayedRunner: DelayedRunner,
) {

    fun schedule(request: PaymentRequest, paymentRef: String) {
        val outcome = if (request.customerRef in properties.declineCustomers) "FAILED" else "PAID"
        val body = objectMapper.writeValueAsString(
            linkedMapOf("orderId" to request.orderId, "outcome" to outcome, "paymentRef" to paymentRef),
        )
        delayedRunner.runAfter(randomDelay()) { jmsTemplate.convertAndSend(properties.resultsQueue, body) }
    }

    private fun randomDelay(): Duration =
        Duration.ofMillis(Random.nextLong(properties.minDelay.toMillis(), properties.maxDelay.toMillis() + 1))
}
```

`payment-mock/src/main/kotlin/com/pdl/ticketdrop/paymentmock/PaymentController.kt`

```kotlin
package com.pdl.ticketdrop.paymentmock

import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
class PaymentController(private val publisher: PaymentResultPublisher) {

    @PostMapping("/payments")
    @ResponseStatus(HttpStatus.ACCEPTED)
    fun pay(@RequestBody request: PaymentRequest): Map<String, String> {
        val paymentRef = "pay-" + UUID.randomUUID().toString().take(8)
        publisher.schedule(request, paymentRef)
        return mapOf("paymentRef" to paymentRef)
    }
}
```

`payment-mock/src/main/resources/application.yml`

```yaml
server:
  port: ${PAYMENT_MOCK_PORT:9443}
  ssl:
    enabled: true
    key-store: ${PAYMENT_MOCK_KEYSTORE_PATH}
    key-store-type: JKS
    key-store-password: ${PAYMENT_MOCK_KEYSTORE_PASSWORD}
    key-alias: payment-mock
    key-password: ${PAYMENT_MOCK_KEY_PASSWORD}

spring:
  application:
    name: payment-mock
  artemis:
    mode: native
    broker-url: ${ARTEMIS_URL:tcp://localhost:61616}
    user: ${ARTEMIS_USER:artemis}
    password: ${ARTEMIS_PASSWORD:artemis}
```

- [ ] **Step 4: Run the tests**

Run: `mvn -q -pl payment-mock test`
Expected: BUILD SUCCESS; payment-mock `Tests run: 3`.

- [ ] **Step 5: Commit locally**

```bash
git add pom.xml payment-mock
git commit -m "feat(payment-mock): add https payment provider mock publishing results to artemis"
```

Pause for review.

---

### Task 8: Wire payments into the backend — endpoint, services, Artemis, end-to-end tests

**Files:**
- Create: `app/service/src/main/kotlin/com/pdl/ticketdrop/service/PaymentServiceImpl.kt`
- Create: `app/service/src/main/kotlin/com/pdl/ticketdrop/service/PurchaseServiceImpl.kt`
- Create: `app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/order/response/PaymentAcceptedResponse.kt`
- Create: `app/controller/src/main/kotlin/com/pdl/ticketdrop/formatter/order/PaymentAcceptedResponseFormatter.kt`
- Modify: `app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/order/OrderController.kt`
- Modify: `app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/exception/GlobalExceptionHandler.kt`
- Modify: `app/controller/src/test/kotlin/com/pdl/ticketdrop/controller/order/OrderControllerTest.kt`
- Modify: `app/launcher/pom.xml`, `TicketDropApplication.kt`, `UseCaseConfig.kt`, `src/main/resources/application.yml`
- Modify: `docker-compose.yml` (Artemis)
- Modify: `app/launcher/src/test/kotlin/com/pdl/ticketdrop/launcher/LauncherIntegrationTest.kt`
- Test: `app/launcher/src/test/kotlin/com/pdl/ticketdrop/launcher/PaymentFlowTest.kt`

**Interfaces:**
- Consumes: everything from Tasks 1–6.
- Produces: `POST /orders/{orderId}/payment` (CUSTOMER, own order) → `202 {orderId, status}` | `404` | `409`; beans `PayOrderUseCase`, `ConfirmPurchaseUseCase` (tickets on `importsPool`), `FailPurchaseUseCase`, `PaymentService`, `PurchaseService`.

- [ ] **Step 1: Services**

`app/service/src/main/kotlin/com/pdl/ticketdrop/service/PaymentServiceImpl.kt`

```kotlin
package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.usecase.payment.PayOrderUseCase
import com.pdl.ticketdrop.usecase.payment.request.PayOrderUseCaseReq
import com.pdl.ticketdrop.usecase.payment.response.PayOrderUseCaseRes
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class PaymentServiceImpl(private val payOrderUseCase: PayOrderUseCase) : PaymentService {

    @Transactional(readOnly = true)
    override fun pay(orderId: Long, requesterRef: String): PayOrderUseCaseRes =
        payOrderUseCase.execute(PayOrderUseCaseReq(orderId, requesterRef))
}
```

`app/service/src/main/kotlin/com/pdl/ticketdrop/service/PurchaseServiceImpl.kt`

```kotlin
package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.usecase.payment.ConfirmPurchaseUseCase
import com.pdl.ticketdrop.usecase.payment.FailPurchaseUseCase
import com.pdl.ticketdrop.usecase.payment.request.ConfirmPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.request.FailPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.response.ConfirmPurchaseUseCaseRes
import com.pdl.ticketdrop.usecase.payment.response.FailPurchaseUseCaseRes
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class PurchaseServiceImpl(
    private val confirmPurchaseUseCase: ConfirmPurchaseUseCase,
    private val failPurchaseUseCase: FailPurchaseUseCase,
) : PurchaseService {

    @Transactional
    override fun confirm(request: ConfirmPurchaseUseCaseReq): ConfirmPurchaseUseCaseRes = confirmPurchaseUseCase.execute(request)

    @Transactional
    override fun fail(request: FailPurchaseUseCaseReq): FailPurchaseUseCaseRes = failPurchaseUseCase.execute(request)
}
```

- [ ] **Step 2: Write the failing controller test**

In `OrderControllerTest`:
- add imports `com.pdl.ticketdrop.enums.OrderStatus` (already there), `com.pdl.ticketdrop.exception.InvalidOrderStateException`, `com.pdl.ticketdrop.formatter.order.PaymentAcceptedResponseFormatter`, `com.pdl.ticketdrop.service.PaymentService`, `com.pdl.ticketdrop.usecase.payment.response.PayOrderUseCaseRes`, `org.springframework.test.web.servlet.post`;
- add `private val paymentService = mockk<PaymentService>()` and build the controller as
  `OrderController(orderService, paymentService, OrderResponseFormatter(), PaymentAcceptedResponseFormatter())`;
- add the tests:

```kotlin
    @Test
    fun `accepts a payment with 202`() {
        every { paymentService.pay(42, "alice") } returns PayOrderUseCaseRes(42, OrderStatus.PENDING_PAYMENT)

        mockMvc.post("/orders/42/payment") { principal = alice }.andExpect {
            status { isAccepted() }
            jsonPath("\$.orderId") { value(42) }
            jsonPath("\$.status") { value("PENDING_PAYMENT") }
        }
    }

    @Test
    fun `paying a settled order is 409`() {
        every { paymentService.pay(42, "alice") } throws InvalidOrderStateException(42, OrderStatus.PAID)

        mockMvc.post("/orders/42/payment") { principal = alice }.andExpect {
            status { isConflict() }
            jsonPath("\$.detail") { value("Order 42 is PAID") }
        }
    }
```

Run: `mvn -q -pl app/controller -am test`
Expected: compilation FAIL, `Unresolved reference 'PaymentAcceptedResponseFormatter'`.

- [ ] **Step 3: Controller code**

`app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/order/response/PaymentAcceptedResponse.kt`

```kotlin
package com.pdl.ticketdrop.controller.order.response

data class PaymentAcceptedResponse(val orderId: Long, val status: String)
```

`app/controller/src/main/kotlin/com/pdl/ticketdrop/formatter/order/PaymentAcceptedResponseFormatter.kt`

```kotlin
package com.pdl.ticketdrop.formatter.order

import com.pdl.ticketdrop.controller.order.response.PaymentAcceptedResponse
import com.pdl.ticketdrop.usecase.payment.response.PayOrderUseCaseRes
import org.springframework.stereotype.Component

@Component
class PaymentAcceptedResponseFormatter {
    fun format(res: PayOrderUseCaseRes) = PaymentAcceptedResponse(res.orderId, res.status.name)
}
```

`app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/order/OrderController.kt` (full file)

```kotlin
package com.pdl.ticketdrop.controller.order

import com.pdl.ticketdrop.controller.order.response.OrderResponse
import com.pdl.ticketdrop.controller.order.response.PaymentAcceptedResponse
import com.pdl.ticketdrop.formatter.order.OrderResponseFormatter
import com.pdl.ticketdrop.formatter.order.PaymentAcceptedResponseFormatter
import com.pdl.ticketdrop.service.OrderService
import com.pdl.ticketdrop.service.PaymentService
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.security.Principal

@RestController
@RequestMapping("/orders")
class OrderController(
    private val orderService: OrderService,
    private val paymentService: PaymentService,
    private val orderResponseFormatter: OrderResponseFormatter,
    private val paymentAcceptedResponseFormatter: PaymentAcceptedResponseFormatter,
) {

    @GetMapping("/{orderId}")
    fun getOrder(@PathVariable orderId: Long, principal: Principal): OrderResponse =
        orderResponseFormatter.format(orderService.getOrder(orderId, principal.name))

    /** Asynchronous: the outcome shows up later on GET /orders/{orderId}. */
    @PostMapping("/{orderId}/payment")
    @ResponseStatus(HttpStatus.ACCEPTED)
    fun payOrder(@PathVariable orderId: Long, principal: Principal): PaymentAcceptedResponse =
        paymentAcceptedResponseFormatter.format(paymentService.pay(orderId, principal.name))
}
```

`GlobalExceptionHandler` — add the import `com.pdl.ticketdrop.exception.InvalidOrderStateException` and:

```kotlin
    @ExceptionHandler(InvalidOrderStateException::class)
    fun handleInvalidOrderState(e: InvalidOrderStateException) = problem(HttpStatus.CONFLICT, e)
```

Run: `mvn -q -pl app/controller -am test`
Expected: BUILD SUCCESS; controller `Tests run: 12`.

- [ ] **Step 4: Launcher wiring**

`app/launcher/pom.xml` — add dependencies:

```xml
        <dependency>
            <groupId>com.pdl.ticketdrop.integration</groupId>
            <artifactId>payment-integration-handler</artifactId>
        </dependency>
        <dependency>
            <groupId>com.pdl.ticketdrop.integration</groupId>
            <artifactId>messaging-integration-handler</artifactId>
        </dependency>
        <dependency>
            <groupId>com.pdl.ticketdrop.integration</groupId>
            <artifactId>file-integration-handler</artifactId>
        </dependency>

        <dependency>
            <groupId>org.apache.activemq</groupId>
            <artifactId>artemis-jakarta-server</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.awaitility</groupId>
            <artifactId>awaitility</artifactId>
            <scope>test</scope>
        </dependency>
```

`TicketDropApplication` — add `"com.pdl.ticketdrop.integration",` to `scanBasePackages`.

`UseCaseConfig` — add imports for `EventSeatDao` (present), `com.pdl.ticketdrop.port.PaymentPort`, `com.pdl.ticketdrop.port.SeatEventPort`, `com.pdl.ticketdrop.port.TicketExportPort`, `com.pdl.ticketdrop.usecase.payment.*` interfaces and impls, `com.pdl.ticketdrop.integration.dispatcher.config.DispatcherPools`, `org.springframework.beans.factory.annotation.Qualifier`, `java.util.concurrent.Executor`, and:

```kotlin
    @Bean
    fun payOrderUseCase(orderDao: OrderDao, paymentPort: PaymentPort): PayOrderUseCase =
        PayOrderUseCaseImpl(orderDao, paymentPort)

    @Bean
    fun confirmPurchaseUseCase(
        orderDao: OrderDao,
        eventSeatDao: EventSeatDao,
        seatEventPort: SeatEventPort,
        ticketExportPort: TicketExportPort,
        @Qualifier(DispatcherPools.IMPORTS_BEAN) ticketExecutor: Executor,
        clock: Clock,
    ): ConfirmPurchaseUseCase =
        ConfirmPurchaseUseCaseImpl(orderDao, eventSeatDao, seatEventPort, ticketExportPort, ticketExecutor, clock)

    @Bean
    fun failPurchaseUseCase(orderDao: OrderDao, eventSeatDao: EventSeatDao, seatEventPort: SeatEventPort, clock: Clock): FailPurchaseUseCase =
        FailPurchaseUseCaseImpl(orderDao, eventSeatDao, seatEventPort, clock)
```

The confirm use case runs on a `payments` pool thread and fans ticket generation out to the `imports` pool, so a ticket task can never wait on its own pool.

`app/launcher/src/main/resources/application.yml` — add under `spring:`

```yaml
  artemis:
    mode: native
    broker-url: ${ARTEMIS_URL:tcp://localhost:61616}
    user: ${ARTEMIS_USER:artemis}
    password: ${ARTEMIS_PASSWORD:artemis}
```

and under `ticketdrop:`

```yaml
  payment:
    provider-url: ${PAYMENT_PROVIDER_URL:https://localhost:9443/payments}
    truststore-path: ${TRUSTSTORE_PATH:}
    truststore-password: ${TRUSTSTORE_PASSWORD:}
  tickets:
    outbound-dir: ${TICKETS_OUTBOUND_DIR:data/tickets/outbound}
  integration:
    retry:
      maximum-redeliveries: 3
      redelivery-delay: 1s
      backoff-multiplier: 2.0
      maximum-redelivery-delay: 10s
```

`docker-compose.yml` — add the service:

```yaml
  artemis:
    image: apache/activemq-artemis:2.31.2
    container_name: ticketdrop-artemis
    environment:
      ARTEMIS_USER: artemis
      ARTEMIS_PASSWORD: artemis
    ports:
      - "61616:61616"
      - "8161:8161"
```

- [ ] **Step 5: Launcher tests — embedded Artemis, fast retries, temp ticket folder**

In `LauncherIntegrationTest` add to the `properties` array:

```kotlin
        "spring.artemis.mode=embedded",
        "ticketdrop.payment.provider-url=http://localhost:1/payments",
        "ticketdrop.integration.retry.redelivery-delay=10ms",
        "ticketdrop.integration.retry.maximum-redelivery-delay=50ms",
```

and to `jwtKeystore(...)` (rename it `testProperties`):

```kotlin
            registry.add("ticketdrop.tickets.outbound-dir") { TICKETS_DIR.toString() }
```

with, in the companion object, `val TICKETS_DIR: java.nio.file.Path = Files.createTempDirectory("tickets")`.

`app/launcher/src/test/kotlin/com/pdl/ticketdrop/launcher/PaymentFlowTest.kt`

```kotlin
package com.pdl.ticketdrop.launcher

import org.assertj.core.api.Assertions.assertThat
import org.awaitility.Awaitility.await
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jms.core.JmsTemplate
import java.nio.file.Files
import java.time.Duration

class PaymentFlowTest(
    @Autowired private val jms: JmsTemplate,
    @Autowired private val jdbc: JdbcTemplate,
) : LauncherIntegrationTest() {

    private fun reserve(token: String, vararg seatIds: Long): Long {
        val res = rest.exchange(
            "/events/1/reservations", HttpMethod.POST, withToken(token, mapOf("seatIds" to seatIds.toList())), Map::class.java,
        )
        return (res.body!!["orderId"] as Number).toLong()
    }

    private fun orderStatus(token: String, orderId: Long) =
        rest.exchange("/orders/$orderId", HttpMethod.GET, withToken(token), Map::class.java).body!!["status"]

    private fun seatStatus(id: Long) = jdbc.queryForObject("select status from TD_EVENT_SEAT where id = ?", String::class.java, id)

    @Test
    fun `an unreachable provider fails the order after transport retries and frees the seat`() {
        val token = login("customer1", CUSTOMER_PASSWORD)
        val orderId = reserve(token, 70)

        val pay = rest.exchange("/orders/$orderId/payment", HttpMethod.POST, withToken(token), Map::class.java)
        assertThat(pay.statusCode).isEqualTo(HttpStatus.ACCEPTED)

        await().atMost(Duration.ofSeconds(10)).untilAsserted {
            assertThat(orderStatus(token, orderId)).isEqualTo("FAILED")
            assertThat(seatStatus(70)).isEqualTo("FREE")
        }
        val attempts = jdbc.queryForObject(
            "select attempts from TD_INTEGRATION_LOG where channel = 'http:payment-provider' and direction = 'OUT' and payload_ref = ?",
            Int::class.java, "order:$orderId",
        )
        assertThat(attempts).isEqualTo(4)
    }

    @Test
    fun `a PAID result on the queue sells the seats and writes the e-tickets`() {
        val token = login("customer1", CUSTOMER_PASSWORD)
        val orderId = reserve(token, 71, 72)

        jms.convertAndSend("payments.results", """{"orderId":$orderId,"outcome":"PAID","paymentRef":"pay-it-1"}""")

        await().atMost(Duration.ofSeconds(10)).untilAsserted {
            assertThat(orderStatus(token, orderId)).isEqualTo("PAID")
            assertThat(seatStatus(71)).isEqualTo("SOLD")
            assertThat(seatStatus(72)).isEqualTo("SOLD")
            val eventDir = TICKETS_DIR.resolve("1")
            assertThat(Files.list(eventDir).filter { it.fileName.toString().startsWith("$orderId-") }.count()).isEqualTo(2)
        }

        val again = rest.exchange("/orders/$orderId/payment", HttpMethod.POST, withToken(token), Map::class.java)
        assertThat(again.statusCode).isEqualTo(HttpStatus.CONFLICT)
    }

    @Test
    fun `a duplicate result is ignored`() {
        val token = login("customer2", CUSTOMER_PASSWORD)
        val orderId = reserve(token, 73)
        val result = """{"orderId":$orderId,"outcome":"FAILED","paymentRef":"pay-it-2"}"""

        jms.convertAndSend("payments.results", result)
        jms.convertAndSend("payments.results", result)

        await().atMost(Duration.ofSeconds(10)).untilAsserted {
            assertThat(orderStatus(token, orderId)).isEqualTo("FAILED")
            val handled = jdbc.queryForObject(
                "select count(*) from TD_INTEGRATION_LOG where channel = 'jms:payments.results' and payload_ref = ? and status = 'SUCCESS'",
                Int::class.java, "order:$orderId",
            )
            assertThat(handled).isEqualTo(2)
        }
        assertThat(seatStatus(73)).isEqualTo("FREE")
    }
}
```

Run: `mvn -q -pl app/launcher -am test`
Expected: BUILD SUCCESS; launcher `Tests run: 13` (5 reservation + 5 security + 3 payment).

- [ ] **Step 6: Full build, overview, commit**

Run: `mvn -q clean verify` → BUILD SUCCESS.

In `docs/PROJECT_OVERVIEW.md` Phase 3 tick: "Payment: `POST /orders/{id}/payment` …", "Parallel e-ticket generation and file export"; update the test count; bump "Last updated".

```bash
git add app docker-compose.yml docs/PROJECT_OVERVIEW.md
git commit -m "feat(payment): wire payment endpoint, purchase services and artemis into the backend"
```

Pause for review.

---

### Task 9: Local run with Artemis and the HTTPS payment mock, docs

**Files:**
- Modify: `README.md`, `docs/PROJECT_OVERVIEW.md`
- Modify: `docs/superpowers/specs/2026-10-03-ticket-drop-design.md` (§7.1: `activemq:` → `jms:` endpoints on Artemis)

- [ ] **Step 1: Run everything**

```bash
mvn -q clean install -DskipTests
source config/keystores/keystores.env
docker compose up -d postgres artemis
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/ticketdrop \
SPRING_DATASOURCE_USERNAME=ticketdrop SPRING_DATASOURCE_PASSWORD=ticketdrop \
SPRING_LIQUIBASE_CONTEXTS=dev \
java -jar liquibase/target/liquibase-1.0-SNAPSHOT-exec.jar
java -jar payment-mock/target/payment-mock-1.0-SNAPSHOT.jar &
java -jar app/launcher/target/launcher-1.0-SNAPSHOT.jar &
until curl -sf localhost:8090/events > /dev/null && curl -skf -o /dev/null -X POST https://localhost:9443/payments \
  -H 'Content-Type: application/json' -d '{"orderId":0,"amount":0,"currency":"JOD","customerRef":"probe"}'; do sleep 1; done

login() { curl -s -X POST localhost:8090/auth/login -H 'Content-Type: application/json' \
  -d "{\"username\":\"$1\",\"password\":\"customer-pass\"}" | python3 -c 'import sys,json; print(json.load(sys.stdin)["accessToken"])'; }
reserve() { curl -s -X POST localhost:8090/events/1/reservations -H "Authorization: Bearer $1" \
  -H 'Content-Type: application/json' -d "{\"seatIds\":[$2]}" | python3 -c 'import sys,json; print(json.load(sys.stdin)["orderId"])'; }

T1=$(login customer1); O1=$(reserve $T1 140)
curl -s -X POST localhost:8090/orders/$O1/payment -H "Authorization: Bearer $T1"; sleep 5
curl -s localhost:8090/orders/$O1 -H "Authorization: Bearer $T1"; ls data/tickets/outbound/1 | grep "^$O1-"

T2=$(login customer2); O2=$(reserve $T2 141)
curl -s -X POST localhost:8090/orders/$O2/payment -H "Authorization: Bearer $T2"; sleep 5
curl -s localhost:8090/orders/$O2 -H "Authorization: Bearer $T2"

kill %1; sleep 2   # stop the payment mock
O3=$(reserve $T1 142)
curl -s -X POST localhost:8090/orders/$O3/payment -H "Authorization: Bearer $T1"; sleep 20
curl -s localhost:8090/orders/$O3 -H "Authorization: Bearer $T1"
docker exec ticketdrop-postgres psql -U ticketdrop -d ticketdrop -tAc \
  "select channel, status, attempts from TD_INTEGRATION_LOG where payload_ref = 'order:$O3' order by id"
kill %2
```

Expected: order `O1` → `PAID` with one ticket file; `O2` (customer2) → `FAILED` (declined); with the mock stopped, `O3` → `FAILED` and the log shows `http:payment-provider | FAILED | 4` followed by `http:payment-provider | SUCCESS | 1` from the dispatcher's `PaymentFailedMessage` handling (channel of that message). The probe payment for order 0 produces a harmless `Order 0 not found` dead letter.

- [ ] **Step 2: Docs**

- `README.md` "Run locally": add `artemis` to `docker compose up -d`, add `java -jar payment-mock/target/payment-mock-1.0-SNAPSHOT.jar` before the backend, and a "Pay" example: `curl -s -X POST localhost:8090/orders/1/payment -H "Authorization: Bearer $TOKEN"`, noting `customer2` is always declined by the mock.
- Spec §7.1: replace `activemq:queue:` / `activemq:topic:` with `jms:queue:` / `jms:topic:` and note "JMS component over Spring Boot's Artemis connection factory".
- `docs/PROJECT_OVERVIEW.md`: tick "Artemis + SFTP + payment mock in docker-compose …" only for Artemis + payment mock (reword to "Artemis + payment mock (HTTPS, own JKS)"; move SFTP to Phase 3b), mark Phase 3a done, "Next up" = "Write the Phase 3b plan (timer, SFTP, promo CSV, admin endpoints)", bump "Last updated".

- [ ] **Step 3: Commit locally**

```bash
git add README.md docs
git commit -m "docs: document payment flow with artemis and the https payment mock"
```

Do not push. Pause for review.
