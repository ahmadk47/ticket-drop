# Phase 3a — Payment Integration Implementation Plan (Part 1: Tasks 1–3)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A customer pays a reserved order; the request is queued on SEDA and sent to a payment mock over HTTPS (truststore JKS) with transport retries; the mock answers on Artemis; a multithreaded dispatcher processes the answer with a business retry policy; on PAID seats become SOLD, e-tickets are generated in parallel and written to files, and a seat event goes out on an Artemis topic. Anything that fails for good lands in the DLQ and `integration_log`.

**Architecture:** Core gets three ports (`PaymentPort`, `SeatEventPort`, `TicketExportPort`) and three use cases (`PayOrder`, `ConfirmPurchase`, `FailPurchase`). A new `integration/` parent holds `integration-common` (message types, DLQ, Template Method route base with transport retry), `integration-dispatcher` (handler registry, per-type thread pools, retry policies) and three handlers (`payment`, `messaging`, `file`) that implement the ports with Camel. `payment-mock` is a separate small Spring Boot app. Use cases never import Camel.

**Tech Stack:** Apache Camel 4.18.4 (`camel-seda`, `camel-jms`, `camel-http`, `camel-file`, `camel-direct`), Spring Boot Artemis (`spring-boot-starter-artemis`), ActiveMQ Artemis 2.31 (docker) / embedded Artemis (tests), `camel-test-junit5`, Awaitility, plus the Phase 1–2 stack.

Spec: `docs/superpowers/specs/2026-10-03-ticket-drop-design.md` §7. Part 2 (Tasks 4–6): `2026-11-10-phase-3a-payments-part-2.md`. Part 3 (Tasks 7–9): `2026-11-10-phase-3a-payments-part-3.md`. Phase 3b (timer, SFTP, promo CSV, admin endpoints) gets its own plan afterwards.

## Global Constraints

- Package / groupId `com.pdl.ticketdrop`; integration modules use groupId `com.pdl.ticketdrop.integration` and packages `com.pdl.ticketdrop.integration.<module>`.
- `core` and `usecase` stay free of Spring and Camel. Integration modules depend on `core` and implement its ports (Adapter).
- Queues: `seda:payments` (`concurrentConsumers` 10, size 1000); `jms:queue:payments.results`; `jms:topic:seat.events`; `jms:queue:dlq`. The JMS component talks to Artemis through Spring Boot's Artemis connection factory.
- Transport retry: 3 redeliveries, 1 s initial delay, ×2 backoff, max 10 s; then the order is failed through the dispatcher.
- Dispatcher pools: `payments` 8 threads / queue 500, `imports` 2 threads / queue 1000, both `CallerRunsPolicy`. Business retry for payment handlers: 3 attempts, 200 ms ×2, only on `TransientDataAccessException`; never on `TicketDropException`.
- Status changes are conditional (`... WHERE status = :from`) so duplicate or late messages are ignored, not applied twice.
- Commit after every task, update `docs/PROJECT_OVERVIEW.md` in the same commit, Conventional Commit prefixes, no `Co-Authored-By`, **never push without the user's go-ahead**, pause after each task. Build through the reactor. No company names.

## File Structure (whole phase)

```
app/core/.../enums/{PaymentOutcome,SeatEventType,IntegrationStatus}.kt            NEW
app/core/.../dto/payment/{PaymentRequestDto,PaymentResultDto}.kt                  NEW
app/core/.../dto/ticket/ETicketDto.kt, dto/seat/SeatEventDto.kt, dto/integration/IntegrationLogDto.kt  NEW
app/core/.../port/{PaymentPort,SeatEventPort,TicketExportPort}.kt                 NEW
app/core/.../dao/IntegrationLogDao.kt; OrderDao, EventSeatDao                      NEW / MODIFY
app/core/.../exception/InvalidOrderStateException.kt                              NEW
app/core/.../usecase/payment/{PayOrder,ConfirmPurchase,FailPurchase}UseCase.kt (+ request/, response/)  NEW
app/core/.../service/{PaymentService,PurchaseService}.kt                          NEW
app/app-test/.../fakedao/integration/FakeIntegrationLogDao.kt; fakeport/payment/*  NEW; order + seat fakes MODIFY
entities/.../TD_IntegrationLog.kt; liquibase 005-integration-log-attempts.sql   NEW
app/dao/.../hibernate/integration/*, repository changes                            NEW / MODIFY
app/usecase/.../usecase/payment/*Impl.kt, ticket/TicketCodeGenerator.kt            NEW
app/service/.../service/{PaymentServiceImpl,PurchaseServiceImpl}.kt                NEW
integration/                                                                       NEW parent       [Part 2]
payment-mock/                                                                      NEW app          [Part 3]
app/controller order payment endpoint; app/launcher wiring + e2e tests             MODIFY           [Part 3]
```

`...` = `src/main/kotlin/com/pdl/ticketdrop`.

---

### Task 1: Core payment contracts and fakes

**Files:**
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/enums/PaymentOutcome.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/enums/SeatEventType.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/enums/IntegrationStatus.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/dto/payment/PaymentRequestDto.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/dto/payment/PaymentResultDto.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/dto/ticket/ETicketDto.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/dto/seat/SeatEventDto.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/dto/integration/IntegrationLogDto.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/port/PaymentPort.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/port/SeatEventPort.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/port/TicketExportPort.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/dao/IntegrationLogDao.kt`
- Modify: `app/core/src/main/kotlin/com/pdl/ticketdrop/dao/OrderDao.kt`
- Modify: `app/core/src/main/kotlin/com/pdl/ticketdrop/dao/EventSeatDao.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/exception/InvalidOrderStateException.kt`
- Modify: `app/app-test/src/main/kotlin/com/pdl/ticketdrop/fakedao/order/FakeOrderDao.kt`
- Modify: `app/app-test/src/main/kotlin/com/pdl/ticketdrop/fakedao/seat/FakeEventSeatDao.kt`
- Create: `app/app-test/src/main/kotlin/com/pdl/ticketdrop/fakedao/integration/FakeIntegrationLogDao.kt`
- Create: `app/app-test/src/main/kotlin/com/pdl/ticketdrop/fakeport/payment/FakePaymentPort.kt`
- Create: `app/app-test/src/main/kotlin/com/pdl/ticketdrop/fakeport/payment/FakeSeatEventPort.kt`
- Create: `app/app-test/src/main/kotlin/com/pdl/ticketdrop/fakeport/payment/FakeTicketExportPort.kt`
- Test: `app/app-test/src/test/kotlin/com/pdl/ticketdrop/fakedao/seat/FakeEventSeatDaoTest.kt` (add test)
- Test: `app/app-test/src/test/kotlin/com/pdl/ticketdrop/fakedao/order/FakeOrderDaoTest.kt` (new)

**Interfaces:**
- Produces:
  - `enum class PaymentOutcome { PAID, FAILED }`, `enum class SeatEventType { HELD, RELEASED, SOLD }`, `enum class IntegrationStatus { SUCCESS, FAILED, DEAD_LETTERED }`
  - `PaymentRequestDto(orderId: Long, amount: BigDecimal, currency: String, customerRef: String)`; `PaymentResultDto(orderId: Long, outcome: PaymentOutcome, paymentRef: String?)`
  - `ETicketDto(code, orderId, eventId, eventSeatId, section, rowLabel, seatNumber, customerRef)`; `SeatEventDto(eventId, eventSeatIds: List<Long>, type: SeatEventType, occurredAt: Instant)`
  - `IntegrationLogDto(channel: String, direction: String, payloadRef: String?, status: IntegrationStatus, error: String?, attempts: Int)`
  - Ports: `PaymentPort.requestPayment(PaymentRequestDto)`, `SeatEventPort.publish(SeatEventDto)`, `TicketExportPort.export(List<ETicketDto>)`
  - `IntegrationLogDao.record(IntegrationLogDto)`
  - `OrderDao.updateStatus(orderId: Long, from: OrderStatus, to: OrderStatus, paymentRef: String?, at: Instant): Boolean` (true only if the order was in `from`)
  - `EventSeatDao.markSoldForOrder(orderId: Long): Int`, `EventSeatDao.releaseForOrder(orderId: Long): Int` (HELD seats of that order only)
  - `InvalidOrderStateException(orderId: Long, status: OrderStatus)` — message `Order <id> is <status>`
  - Fakes: `FakeIntegrationLogDao` (`entries`), `FakePaymentPort` (`requests`), `FakeSeatEventPort` (`events`), `FakeTicketExportPort` (`exported`)

- [ ] **Step 1: Enums, DTOs, ports, DAO, exception**

`app/core/src/main/kotlin/com/pdl/ticketdrop/enums/PaymentOutcome.kt`

```kotlin
package com.pdl.ticketdrop.enums

enum class PaymentOutcome { PAID, FAILED }
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/enums/SeatEventType.kt`

```kotlin
package com.pdl.ticketdrop.enums

enum class SeatEventType { HELD, RELEASED, SOLD }
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/enums/IntegrationStatus.kt`

```kotlin
package com.pdl.ticketdrop.enums

enum class IntegrationStatus { SUCCESS, FAILED, DEAD_LETTERED }
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/dto/payment/PaymentRequestDto.kt`

```kotlin
package com.pdl.ticketdrop.dto.payment

import java.math.BigDecimal

data class PaymentRequestDto(
    val orderId: Long,
    val amount: BigDecimal,
    val currency: String,
    val customerRef: String,
)
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/dto/payment/PaymentResultDto.kt`

```kotlin
package com.pdl.ticketdrop.dto.payment

import com.pdl.ticketdrop.enums.PaymentOutcome

data class PaymentResultDto(
    val orderId: Long,
    val outcome: PaymentOutcome,
    val paymentRef: String?,
)
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/dto/ticket/ETicketDto.kt`

```kotlin
package com.pdl.ticketdrop.dto.ticket

data class ETicketDto(
    val code: String,
    val orderId: Long,
    val eventId: Long,
    val eventSeatId: Long,
    val section: String,
    val rowLabel: String,
    val seatNumber: Int,
    val customerRef: String,
)
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/dto/seat/SeatEventDto.kt`

```kotlin
package com.pdl.ticketdrop.dto.seat

import com.pdl.ticketdrop.enums.SeatEventType
import java.time.Instant

data class SeatEventDto(
    val eventId: Long,
    val eventSeatIds: List<Long>,
    val type: SeatEventType,
    val occurredAt: Instant,
)
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/dto/integration/IntegrationLogDto.kt`

```kotlin
package com.pdl.ticketdrop.dto.integration

import com.pdl.ticketdrop.enums.IntegrationStatus

data class IntegrationLogDto(
    val channel: String,
    val direction: String,
    val payloadRef: String?,
    val status: IntegrationStatus,
    val error: String?,
    val attempts: Int,
)
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/port/PaymentPort.kt`

```kotlin
package com.pdl.ticketdrop.port

import com.pdl.ticketdrop.dto.payment.PaymentRequestDto

interface PaymentPort {
    /** Hands the request to the payment provider asynchronously; the outcome arrives later as a message. */
    fun requestPayment(request: PaymentRequestDto)
}
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/port/SeatEventPort.kt`

```kotlin
package com.pdl.ticketdrop.port

import com.pdl.ticketdrop.dto.seat.SeatEventDto

interface SeatEventPort {
    fun publish(event: SeatEventDto)
}
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/port/TicketExportPort.kt`

```kotlin
package com.pdl.ticketdrop.port

import com.pdl.ticketdrop.dto.ticket.ETicketDto

interface TicketExportPort {
    fun export(tickets: List<ETicketDto>)
}
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/dao/IntegrationLogDao.kt`

```kotlin
package com.pdl.ticketdrop.dao

import com.pdl.ticketdrop.dto.integration.IntegrationLogDto

interface IntegrationLogDao {
    fun record(entry: IntegrationLogDto)
}
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/dao/OrderDao.kt` (full file)

```kotlin
package com.pdl.ticketdrop.dao

import com.pdl.ticketdrop.dto.order.NewOrderDto
import com.pdl.ticketdrop.dto.order.OrderDto
import com.pdl.ticketdrop.enums.OrderStatus
import java.time.Instant

interface OrderDao {
    fun create(order: NewOrderDto, createdAt: Instant): Long
    fun findById(id: Long): OrderDto?

    /** Moves the order from `from` to `to`. Returns false (and changes nothing) if it is not in `from`. */
    fun updateStatus(orderId: Long, from: OrderStatus, to: OrderStatus, paymentRef: String?, at: Instant): Boolean
}
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/dao/EventSeatDao.kt` (full file)

```kotlin
package com.pdl.ticketdrop.dao

import com.pdl.ticketdrop.dto.seat.EventSeatDto
import com.pdl.ticketdrop.dto.seat.SeatHoldDto

interface EventSeatDao {
    fun findByEvent(eventId: Long): List<EventSeatDto>
    fun findByIds(eventId: Long, ids: Collection<Long>): List<EventSeatDto>

    /** Atomically moves a FREE seat to HELD. Returns false when the seat is not FREE. */
    fun tryHold(eventId: Long, eventSeatId: Long, hold: SeatHoldDto): Boolean

    /** HELD seats of the order become SOLD. Returns the number of seats changed. */
    fun markSoldForOrder(orderId: Long): Int

    /** HELD seats of the order become FREE and lose their hold. Returns the number of seats changed. */
    fun releaseForOrder(orderId: Long): Int
}
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/exception/InvalidOrderStateException.kt`

```kotlin
package com.pdl.ticketdrop.exception

import com.pdl.ticketdrop.enums.OrderStatus

class InvalidOrderStateException(val orderId: Long, val status: OrderStatus) :
    TicketDropException("Order $orderId is $status")
```

- [ ] **Step 2: Write the failing fake tests**

Append to `app/app-test/src/test/kotlin/com/pdl/ticketdrop/fakedao/seat/FakeEventSeatDaoTest.kt` (inside the class):

```kotlin
    @Test
    fun `marks sold and releases only the seats held by the order`() {
        dao.tryHold(10, 1, hold)

        assertThat(dao.markSoldForOrder(99)).isEqualTo(1)
        assertThat(dao.statusOf(1)).isEqualTo(SeatStatus.SOLD)
        assertThat(dao.releaseForOrder(99)).isEqualTo(0)
        assertThat(dao.markSoldForOrder(12345)).isEqualTo(0)
    }
```

`app/app-test/src/test/kotlin/com/pdl/ticketdrop/fakedao/order/FakeOrderDaoTest.kt`

```kotlin
package com.pdl.ticketdrop.fakedao.order

import com.pdl.ticketdrop.dto.common.PriceDto
import com.pdl.ticketdrop.dto.order.NewOrderDto
import com.pdl.ticketdrop.enums.OrderStatus
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant

class FakeOrderDaoTest {

    @Test
    fun `updates status only from the expected state`() {
        val dao = FakeOrderDao()
        val id = dao.create(NewOrderDto(1, "alice", PriceDto(BigDecimal.ONE, "JOD"), emptyList()), Instant.EPOCH)

        assertThat(dao.updateStatus(id, OrderStatus.PENDING_PAYMENT, OrderStatus.PAID, "pay-1", Instant.EPOCH)).isTrue()
        assertThat(dao.updateStatus(id, OrderStatus.PENDING_PAYMENT, OrderStatus.FAILED, null, Instant.EPOCH)).isFalse()
        assertThat(dao.findById(id)!!.status).isEqualTo(OrderStatus.PAID)
    }
}
```

Run: `mvn -q -pl app/app-test -am test`
Expected: compilation FAIL — `FakeOrderDao` / `FakeEventSeatDao` do not implement the new members.

- [ ] **Step 3: Update and add fakes**

`app/app-test/src/main/kotlin/com/pdl/ticketdrop/fakedao/order/FakeOrderDao.kt` (full file)

```kotlin
package com.pdl.ticketdrop.fakedao.order

import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.dto.order.NewOrderDto
import com.pdl.ticketdrop.dto.order.OrderDto
import com.pdl.ticketdrop.enums.OrderStatus
import java.time.Instant

class FakeOrderDao : OrderDao {
    private val orders = linkedMapOf<Long, OrderDto>()
    private var nextId = 1L

    val created: List<OrderDto> get() = orders.values.toList()

    override fun create(order: NewOrderDto, createdAt: Instant): Long {
        val id = nextId++
        orders[id] = OrderDto(
            id = id,
            eventId = order.eventId,
            customerRef = order.customerRef,
            status = OrderStatus.PENDING_PAYMENT,
            total = order.total,
            items = order.items,
            createdAt = createdAt,
        )
        return id
    }

    override fun findById(id: Long): OrderDto? = orders[id]

    override fun updateStatus(orderId: Long, from: OrderStatus, to: OrderStatus, paymentRef: String?, at: Instant): Boolean {
        val order = orders[orderId] ?: return false
        if (order.status != from) return false
        orders[orderId] = order.copy(status = to)
        return true
    }
}
```

`app/app-test/src/main/kotlin/com/pdl/ticketdrop/fakedao/seat/FakeEventSeatDao.kt` (full file)

```kotlin
package com.pdl.ticketdrop.fakedao.seat

import com.pdl.ticketdrop.dao.EventSeatDao
import com.pdl.ticketdrop.dto.seat.EventSeatDto
import com.pdl.ticketdrop.dto.seat.SeatHoldDto
import com.pdl.ticketdrop.enums.SeatStatus

class FakeEventSeatDao(vararg seats: EventSeatDto) : EventSeatDao {
    private val seats = seats.associateBy { it.id }.toMutableMap()
    private val holds = mutableMapOf<Long, SeatHoldDto>()

    override fun findByEvent(eventId: Long): List<EventSeatDto> =
        seats.values.filter { it.eventId == eventId }.sortedBy { it.id }

    override fun findByIds(eventId: Long, ids: Collection<Long>): List<EventSeatDto> =
        findByEvent(eventId).filter { it.id in ids }

    override fun tryHold(eventId: Long, eventSeatId: Long, hold: SeatHoldDto): Boolean {
        val seat = seats[eventSeatId] ?: return false
        if (seat.eventId != eventId || seat.status != SeatStatus.FREE) return false
        seats[eventSeatId] = seat.copy(status = SeatStatus.HELD)
        holds[eventSeatId] = hold
        return true
    }

    override fun markSoldForOrder(orderId: Long): Int = heldBy(orderId).onEach { id ->
        seats[id] = seats.getValue(id).copy(status = SeatStatus.SOLD)
    }.size

    override fun releaseForOrder(orderId: Long): Int = heldBy(orderId).onEach { id ->
        seats[id] = seats.getValue(id).copy(status = SeatStatus.FREE)
        holds.remove(id)
    }.size

    private fun heldBy(orderId: Long): List<Long> =
        holds.filter { (id, hold) -> hold.orderId == orderId && seats.getValue(id).status == SeatStatus.HELD }.keys.toList()

    fun statusOf(id: Long): SeatStatus = seats.getValue(id).status
    fun holdOf(id: Long): SeatHoldDto? = holds[id]
}
```

`app/app-test/src/main/kotlin/com/pdl/ticketdrop/fakedao/integration/FakeIntegrationLogDao.kt`

```kotlin
package com.pdl.ticketdrop.fakedao.integration

import com.pdl.ticketdrop.dao.IntegrationLogDao
import com.pdl.ticketdrop.dto.integration.IntegrationLogDto
import java.util.concurrent.CopyOnWriteArrayList

class FakeIntegrationLogDao : IntegrationLogDao {
    val entries = CopyOnWriteArrayList<IntegrationLogDto>()

    override fun record(entry: IntegrationLogDto) {
        entries += entry
    }
}
```

`app/app-test/src/main/kotlin/com/pdl/ticketdrop/fakeport/payment/FakePaymentPort.kt`

```kotlin
package com.pdl.ticketdrop.fakeport.payment

import com.pdl.ticketdrop.dto.payment.PaymentRequestDto
import com.pdl.ticketdrop.port.PaymentPort

class FakePaymentPort : PaymentPort {
    val requests = mutableListOf<PaymentRequestDto>()

    override fun requestPayment(request: PaymentRequestDto) {
        requests += request
    }
}
```

`app/app-test/src/main/kotlin/com/pdl/ticketdrop/fakeport/payment/FakeSeatEventPort.kt`

```kotlin
package com.pdl.ticketdrop.fakeport.payment

import com.pdl.ticketdrop.dto.seat.SeatEventDto
import com.pdl.ticketdrop.port.SeatEventPort

class FakeSeatEventPort : SeatEventPort {
    val events = mutableListOf<SeatEventDto>()

    override fun publish(event: SeatEventDto) {
        events += event
    }
}
```

`app/app-test/src/main/kotlin/com/pdl/ticketdrop/fakeport/payment/FakeTicketExportPort.kt`

```kotlin
package com.pdl.ticketdrop.fakeport.payment

import com.pdl.ticketdrop.dto.ticket.ETicketDto
import com.pdl.ticketdrop.port.TicketExportPort

class FakeTicketExportPort : TicketExportPort {
    val exported = mutableListOf<ETicketDto>()

    override fun export(tickets: List<ETicketDto>) {
        exported += tickets
    }
}
```

- [ ] **Step 4: Run tests**

Run: `mvn -q -pl app/app-test -am test`
Expected: BUILD SUCCESS; app-test `Tests run: 5`.

The `dao` module will not compile until Task 2 implements the new DAO members, so do not run the full build yet.

- [ ] **Step 5: Commit locally (no overview change yet — nothing user-visible)**

```bash
git add app/core app/app-test
git commit -m "feat(payment): add payment ports, seat and order status contracts and fakes"
```

Pause for review.

---

### Task 2: DAO — conditional status updates, seat sale/release, integration log

**Files:**
- Create: `liquibase/src/main/resources/db/changelog/005-integration-log-attempts.sql`
- Modify: `liquibase/src/main/resources/db/changelog/db.changelog-master.yaml`
- Create: `entities/src/main/kotlin/com/pdl/ticketdrop/entities/TD_IntegrationLog.kt`
- Modify: `app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/hibernate/repository/CustomerOrderRepository.kt`
- Modify: `app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/hibernate/repository/EventSeatRepository.kt`
- Create: `app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/hibernate/repository/IntegrationLogRepository.kt`
- Modify: `app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/hibernate/order/OrderHibernateDao.kt`
- Modify: `app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/hibernate/seat/EventSeatHibernateDao.kt`
- Create: `app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/hibernate/integration/IntegrationLogEntityMapper.kt`
- Create: `app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/hibernate/integration/IntegrationLogHibernateDao.kt`
- Modify: `app/dao/src/test/kotlin/com/pdl/ticketdrop/dao/hibernate/HibernateDaoTest.kt` (import the two new classes)
- Test: `app/dao/src/test/kotlin/com/pdl/ticketdrop/dao/hibernate/order/OrderHibernateDaoTest.kt` (add test)
- Test: `app/dao/src/test/kotlin/com/pdl/ticketdrop/dao/hibernate/seat/EventSeatHibernateDaoTest.kt` (add test)
- Test: `app/dao/src/test/kotlin/com/pdl/ticketdrop/dao/hibernate/integration/IntegrationLogHibernateDaoTest.kt` (new)

**Interfaces:**
- Consumes: Task 1 contracts.
- Produces: `IntegrationLogHibernateDao : IntegrationLogDao`; `OrderHibernateDao.updateStatus`, `EventSeatHibernateDao.markSoldForOrder` / `releaseForOrder` backed by single conditional `UPDATE` statements.

- [ ] **Step 1: Schema change and entity**

`liquibase/src/main/resources/db/changelog/005-integration-log-attempts.sql`

```sql
--liquibase formatted sql

--changeset ahmadk47:006-integration-log-attempts
ALTER TABLE TD_INTEGRATION_LOG ADD COLUMN attempts INT NOT NULL DEFAULT 1;
ALTER TABLE TD_INTEGRATION_LOG ALTER COLUMN channel TYPE VARCHAR(100);
```

In `db.changelog-master.yaml` add at the end (after `004-td-table-prefix.sql`, so the table already has its `TD_` name):

```yaml
  - include:
      file: db/changelog/005-integration-log-attempts.sql
```

`entities/src/main/kotlin/com/pdl/ticketdrop/entities/TD_IntegrationLog.kt`

```kotlin
package com.pdl.ticketdrop.entities

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "TD_INTEGRATION_LOG")
class TD_IntegrationLog(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(nullable = false)
    var channel: String = "",

    @Column(nullable = false)
    var direction: String = "",

    @Column(name = "payload_ref")
    var payloadRef: String? = null,

    @Column(nullable = false)
    var status: String = "",

    @Column
    var error: String? = null,

    @Column(nullable = false)
    var attempts: Int = 1,

    /** Filled by the database default. */
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    var createdAt: Instant? = null,
)
```

- [ ] **Step 2: Write the failing DAO tests**

In `HibernateDaoTest.kt` add the imports `com.pdl.ticketdrop.dao.hibernate.integration.IntegrationLogEntityMapper`, `com.pdl.ticketdrop.dao.hibernate.integration.IntegrationLogHibernateDao` and append `IntegrationLogHibernateDao::class, IntegrationLogEntityMapper::class,` to `@Import`.

Add to `OrderHibernateDaoTest` (class body; extra import `com.pdl.ticketdrop.enums.OrderStatus` is already there):

```kotlin
    @Test
    fun `updates status only from the expected state`() {
        val now = Instant.parse("2026-11-01T10:00:00Z")
        val id = orderDao.create(NewOrderDto(1, "alice", PriceDto(BigDecimal.TEN, "JOD"), emptyList()), now)

        assertThat(orderDao.updateStatus(id, OrderStatus.PENDING_PAYMENT, OrderStatus.PAID, "pay-1", now)).isTrue()
        assertThat(orderDao.updateStatus(id, OrderStatus.PENDING_PAYMENT, OrderStatus.FAILED, null, now)).isFalse()
        assertThat(orderDao.findById(id)!!.status).isEqualTo(OrderStatus.PAID)
    }
```

Add to `EventSeatHibernateDaoTest` (class body):

```kotlin
    @Test
    fun `sells and releases only the seats held by an order`() {
        val now = Instant.parse("2026-11-01T10:00:00Z")
        fun order() = orderDao.create(NewOrderDto(1, "alice", PriceDto(BigDecimal.TEN, "JOD"), emptyList()), now)
        val paid = order()
        val failed = order()
        seatDao.tryHold(1, 60, SeatHoldDto(paid, "alice", now.plusSeconds(300)))
        seatDao.tryHold(1, 61, SeatHoldDto(failed, "alice", now.plusSeconds(300)))

        assertThat(seatDao.markSoldForOrder(paid)).isEqualTo(1)
        assertThat(seatDao.releaseForOrder(failed)).isEqualTo(1)
        assertThat(seatDao.releaseForOrder(paid)).isEqualTo(0)

        val seats = seatDao.findByIds(1, listOf(60, 61)).associateBy { it.id }
        assertThat(seats.getValue(60).status).isEqualTo(SeatStatus.SOLD)
        assertThat(seats.getValue(61).status).isEqualTo(SeatStatus.FREE)
    }
```

`app/dao/src/test/kotlin/com/pdl/ticketdrop/dao/hibernate/integration/IntegrationLogHibernateDaoTest.kt`

```kotlin
package com.pdl.ticketdrop.dao.hibernate.integration

import com.pdl.ticketdrop.dao.hibernate.HibernateDaoTest
import com.pdl.ticketdrop.dto.integration.IntegrationLogDto
import com.pdl.ticketdrop.enums.IntegrationStatus
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

class IntegrationLogHibernateDaoTest(
    @Autowired private val integrationLogDao: IntegrationLogHibernateDao,
    @Autowired private val jdbc: JdbcTemplate,
) : HibernateDaoTest() {

    @Test
    fun `records an entry with its attempts`() {
        integrationLogDao.record(
            IntegrationLogDto("http:payment-provider", "OUT", "order:7", IntegrationStatus.FAILED, "connection refused", 4),
        )

        val row = jdbc.queryForMap("select channel, status, attempts, created_at from TD_INTEGRATION_LOG where payload_ref = 'order:7'")
        assertThat(row["channel"]).isEqualTo("http:payment-provider")
        assertThat(row["status"]).isEqualTo("FAILED")
        assertThat(row["attempts"]).isEqualTo(4)
        assertThat(row["created_at"]).isNotNull()
    }
}
```

Run: `mvn -q -pl app/dao -am test`
Expected: compilation FAIL — `OrderHibernateDao` / `EventSeatHibernateDao` miss the new members, `IntegrationLogHibernateDao` unresolved.

- [ ] **Step 3: Repositories**

Add to `CustomerOrderRepository` (imports `org.springframework.data.jpa.repository.Modifying`, `org.springframework.data.jpa.repository.Query`, `java.time.Instant`):

```kotlin
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(
        "update TD_CustomerOrder o set o.status = :to, o.paymentRef = :paymentRef, o.updatedAt = :at " +
            "where o.id = :id and o.status = :from",
    )
    fun updateStatusIf(id: Long, from: String, to: String, paymentRef: String?, at: Instant): Int
```

Add to `EventSeatRepository`:

```kotlin
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update TD_EventSeat es set es.status = 'SOLD' where es.orderId = :orderId and es.status = 'HELD'")
    fun markSoldForOrder(orderId: Long): Int

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(
        "update TD_EventSeat es set es.status = 'FREE', es.heldBy = null, es.holdExpiresAt = null, es.orderId = null " +
            "where es.orderId = :orderId and es.status = 'HELD'",
    )
    fun releaseForOrder(orderId: Long): Int
```

`app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/hibernate/repository/IntegrationLogRepository.kt`

```kotlin
package com.pdl.ticketdrop.dao.hibernate.repository

import com.pdl.ticketdrop.entities.TD_IntegrationLog
import org.springframework.data.jpa.repository.JpaRepository

interface IntegrationLogRepository : JpaRepository<TD_IntegrationLog, Long>
```

- [ ] **Step 4: DAO implementations**

Add to `OrderHibernateDao` (imports `com.pdl.ticketdrop.enums.OrderStatus` already present):

```kotlin
    override fun updateStatus(orderId: Long, from: OrderStatus, to: OrderStatus, paymentRef: String?, at: Instant): Boolean =
        customerOrderRepository.updateStatusIf(orderId, from.name, to.name, paymentRef, at) == 1
```

Add to `EventSeatHibernateDao`:

```kotlin
    override fun markSoldForOrder(orderId: Long): Int = eventSeatRepository.markSoldForOrder(orderId)

    override fun releaseForOrder(orderId: Long): Int = eventSeatRepository.releaseForOrder(orderId)
```

`app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/hibernate/integration/IntegrationLogEntityMapper.kt`

```kotlin
package com.pdl.ticketdrop.dao.hibernate.integration

import com.pdl.ticketdrop.dto.integration.IntegrationLogDto
import com.pdl.ticketdrop.entities.TD_IntegrationLog
import org.springframework.stereotype.Component

@Component
class IntegrationLogEntityMapper {

    fun toEntity(entry: IntegrationLogDto) = TD_IntegrationLog(
        channel = entry.channel,
        direction = entry.direction,
        payloadRef = entry.payloadRef,
        status = entry.status.name,
        error = entry.error?.take(2000),
        attempts = entry.attempts,
    )
}
```

`app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/hibernate/integration/IntegrationLogHibernateDao.kt`

```kotlin
package com.pdl.ticketdrop.dao.hibernate.integration

import com.pdl.ticketdrop.dao.IntegrationLogDao
import com.pdl.ticketdrop.dao.hibernate.repository.IntegrationLogRepository
import com.pdl.ticketdrop.dto.integration.IntegrationLogDto
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional

@Component
class IntegrationLogHibernateDao(
    private val integrationLogRepository: IntegrationLogRepository,
    private val integrationLogEntityMapper: IntegrationLogEntityMapper,
) : IntegrationLogDao {

    /** Own transaction: a log entry must survive even when the caller's work rolls back. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    override fun record(entry: IntegrationLogDto) {
        integrationLogRepository.save(integrationLogEntityMapper.toEntity(entry))
    }
}
```

The DAO test class is `@DataJpaTest` (transactional); `REQUIRES_NEW` commits the row in its own transaction, so `IntegrationLogHibernateDaoTest` reads it back with `JdbcTemplate` on the same connection pool. The row is not rolled back — `payload_ref = 'order:7'` is unique to this test.

- [ ] **Step 5: Run the DAO tests**

Run: `mvn -q -pl app/dao -am test`
Expected: BUILD SUCCESS; dao `Tests run: 9`.

- [ ] **Step 6: Commit locally**

```bash
git add liquibase entities app/dao
git commit -m "feat(payment): add conditional order status update, seat sale and release, integration log dao"
```

Pause for review.

---

### Task 3: Payment use cases and services

**Files:**
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/usecase/payment/PayOrderUseCase.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/usecase/payment/request/PayOrderUseCaseReq.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/usecase/payment/response/PayOrderUseCaseRes.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/usecase/payment/ConfirmPurchaseUseCase.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/usecase/payment/request/ConfirmPurchaseUseCaseReq.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/usecase/payment/response/ConfirmPurchaseUseCaseRes.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/usecase/payment/FailPurchaseUseCase.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/usecase/payment/request/FailPurchaseUseCaseReq.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/usecase/payment/response/FailPurchaseUseCaseRes.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/service/PaymentService.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/service/PurchaseService.kt`
- Create: `app/usecase/src/main/kotlin/com/pdl/ticketdrop/usecase/ticket/TicketCodeGenerator.kt`
- Create: `app/usecase/src/main/kotlin/com/pdl/ticketdrop/usecase/payment/PayOrderUseCaseImpl.kt`
- Create: `app/usecase/src/main/kotlin/com/pdl/ticketdrop/usecase/payment/ConfirmPurchaseUseCaseImpl.kt`
- Create: `app/usecase/src/main/kotlin/com/pdl/ticketdrop/usecase/payment/FailPurchaseUseCaseImpl.kt`
- Create: `app/service/src/main/kotlin/com/pdl/ticketdrop/service/PaymentServiceImpl.kt`
- Create: `app/service/src/main/kotlin/com/pdl/ticketdrop/service/PurchaseServiceImpl.kt`
- Test: `app/usecase/src/test/kotlin/com/pdl/ticketdrop/usecase/payment/PaymentUseCasesTest.kt`

**Interfaces:**
- Consumes: Task 1 contracts and fakes.
- Produces:
  - `PayOrderUseCase.execute(PayOrderUseCaseReq(orderId, requesterRef)): PayOrderUseCaseRes(orderId, status)` — `NotFoundException` if missing or not owned, `InvalidOrderStateException` if not `PENDING_PAYMENT`; calls `PaymentPort.requestPayment`.
  - `ConfirmPurchaseUseCase.execute(ConfirmPurchaseUseCaseReq(orderId, paymentRef)): ConfirmPurchaseUseCaseRes(applied: Boolean, ticketCount: Int)` — idempotent; generates one ticket per seat in parallel on the given `Executor`.
  - `FailPurchaseUseCase.execute(FailPurchaseUseCaseReq(orderId, reason)): FailPurchaseUseCaseRes(applied: Boolean)` — idempotent; releases HELD seats.
  - `PaymentService.pay(orderId: Long, requesterRef: String): PayOrderUseCaseRes`; `PurchaseService.confirm(ConfirmPurchaseUseCaseReq)`, `PurchaseService.fail(FailPurchaseUseCaseReq)`.
  - `TicketCodeGenerator.codeFor(orderId: Long, eventSeatId: Long, paymentRef: String): String` — 12 upper-case hex chars of SHA-256.

- [ ] **Step 1: Core contracts**

`app/core/src/main/kotlin/com/pdl/ticketdrop/usecase/payment/request/PayOrderUseCaseReq.kt`

```kotlin
package com.pdl.ticketdrop.usecase.payment.request

data class PayOrderUseCaseReq(val orderId: Long, val requesterRef: String)
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/usecase/payment/response/PayOrderUseCaseRes.kt`

```kotlin
package com.pdl.ticketdrop.usecase.payment.response

import com.pdl.ticketdrop.enums.OrderStatus

data class PayOrderUseCaseRes(val orderId: Long, val status: OrderStatus)
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/usecase/payment/PayOrderUseCase.kt`

```kotlin
package com.pdl.ticketdrop.usecase.payment

import com.pdl.ticketdrop.usecase.payment.request.PayOrderUseCaseReq
import com.pdl.ticketdrop.usecase.payment.response.PayOrderUseCaseRes

interface PayOrderUseCase {
    fun execute(request: PayOrderUseCaseReq): PayOrderUseCaseRes
}
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/usecase/payment/request/ConfirmPurchaseUseCaseReq.kt`

```kotlin
package com.pdl.ticketdrop.usecase.payment.request

data class ConfirmPurchaseUseCaseReq(val orderId: Long, val paymentRef: String)
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/usecase/payment/response/ConfirmPurchaseUseCaseRes.kt`

```kotlin
package com.pdl.ticketdrop.usecase.payment.response

/** applied = false when the order was no longer waiting for payment (duplicate or late message). */
data class ConfirmPurchaseUseCaseRes(val applied: Boolean, val ticketCount: Int)
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/usecase/payment/ConfirmPurchaseUseCase.kt`

```kotlin
package com.pdl.ticketdrop.usecase.payment

import com.pdl.ticketdrop.usecase.payment.request.ConfirmPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.response.ConfirmPurchaseUseCaseRes

interface ConfirmPurchaseUseCase {
    fun execute(request: ConfirmPurchaseUseCaseReq): ConfirmPurchaseUseCaseRes
}
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/usecase/payment/request/FailPurchaseUseCaseReq.kt`

```kotlin
package com.pdl.ticketdrop.usecase.payment.request

data class FailPurchaseUseCaseReq(val orderId: Long, val reason: String)
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/usecase/payment/response/FailPurchaseUseCaseRes.kt`

```kotlin
package com.pdl.ticketdrop.usecase.payment.response

data class FailPurchaseUseCaseRes(val applied: Boolean)
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/usecase/payment/FailPurchaseUseCase.kt`

```kotlin
package com.pdl.ticketdrop.usecase.payment

import com.pdl.ticketdrop.usecase.payment.request.FailPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.response.FailPurchaseUseCaseRes

interface FailPurchaseUseCase {
    fun execute(request: FailPurchaseUseCaseReq): FailPurchaseUseCaseRes
}
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/service/PaymentService.kt`

```kotlin
package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.usecase.payment.response.PayOrderUseCaseRes

interface PaymentService {
    fun pay(orderId: Long, requesterRef: String): PayOrderUseCaseRes
}
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/service/PurchaseService.kt`

```kotlin
package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.usecase.payment.request.ConfirmPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.request.FailPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.response.ConfirmPurchaseUseCaseRes
import com.pdl.ticketdrop.usecase.payment.response.FailPurchaseUseCaseRes

interface PurchaseService {
    fun confirm(request: ConfirmPurchaseUseCaseReq): ConfirmPurchaseUseCaseRes
    fun fail(request: FailPurchaseUseCaseReq): FailPurchaseUseCaseRes
}
```

- [ ] **Step 2: Write the failing use case tests**

`app/usecase/src/test/kotlin/com/pdl/ticketdrop/usecase/payment/PaymentUseCasesTest.kt`

```kotlin
package com.pdl.ticketdrop.usecase.payment

import com.pdl.ticketdrop.dto.common.PriceDto
import com.pdl.ticketdrop.dto.order.NewOrderDto
import com.pdl.ticketdrop.dto.order.OrderItemDto
import com.pdl.ticketdrop.dto.seat.EventSeatDto
import com.pdl.ticketdrop.dto.seat.SeatHoldDto
import com.pdl.ticketdrop.enums.OrderStatus
import com.pdl.ticketdrop.enums.SeatEventType
import com.pdl.ticketdrop.enums.SeatStatus
import com.pdl.ticketdrop.exception.InvalidOrderStateException
import com.pdl.ticketdrop.exception.NotFoundException
import com.pdl.ticketdrop.fakedao.order.FakeOrderDao
import com.pdl.ticketdrop.fakedao.seat.FakeEventSeatDao
import com.pdl.ticketdrop.fakeport.payment.FakePaymentPort
import com.pdl.ticketdrop.fakeport.payment.FakeSeatEventPort
import com.pdl.ticketdrop.fakeport.payment.FakeTicketExportPort
import com.pdl.ticketdrop.usecase.payment.request.ConfirmPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.request.FailPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.request.PayOrderUseCaseReq
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.concurrent.Executors

class PaymentUseCasesTest {

    private val now = Instant.parse("2026-11-10T10:00:00Z")
    private val clock = Clock.fixed(now, ZoneOffset.UTC)
    private val seatDao = FakeEventSeatDao(
        EventSeatDto(10, 1, "VIP", "A", 1, "VIP", SeatStatus.FREE),
        EventSeatDto(11, 1, "VIP", "A", 2, "VIP", SeatStatus.FREE),
    )
    private val orderDao = FakeOrderDao()
    private val paymentPort = FakePaymentPort()
    private val seatEvents = FakeSeatEventPort()
    private val tickets = FakeTicketExportPort()
    private val ticketPool = Executors.newFixedThreadPool(2)

    private val orderId = orderDao.create(
        NewOrderDto(
            1, "alice", PriceDto(BigDecimal("300.00"), "JOD"),
            listOf(OrderItemDto(10, BigDecimal("150.00")), OrderItemDto(11, BigDecimal("150.00"))),
        ),
        now,
    ).also { id ->
        listOf(10L, 11L).forEach { seatDao.tryHold(1, it, SeatHoldDto(id, "alice", now.plusSeconds(300))) }
    }

    private val pay = PayOrderUseCaseImpl(orderDao, paymentPort)
    private val confirm = ConfirmPurchaseUseCaseImpl(orderDao, seatDao, seatEvents, tickets, ticketPool, clock)
    private val fail = FailPurchaseUseCaseImpl(orderDao, seatDao, seatEvents, clock)

    @AfterEach
    fun stopPool() = ticketPool.shutdown()

    @Test
    fun `pay sends the order total to the payment provider`() {
        val res = pay.execute(PayOrderUseCaseReq(orderId, "alice"))

        assertThat(res.status).isEqualTo(OrderStatus.PENDING_PAYMENT)
        assertThat(paymentPort.requests.single().amount).isEqualByComparingTo("300.00")
        assertThat(paymentPort.requests.single().customerRef).isEqualTo("alice")
    }

    @Test
    fun `pay rejects another customer and a settled order`() {
        assertThatThrownBy { pay.execute(PayOrderUseCaseReq(orderId, "bob")) }.isInstanceOf(NotFoundException::class.java)

        confirm.execute(ConfirmPurchaseUseCaseReq(orderId, "pay-1"))
        assertThatThrownBy { pay.execute(PayOrderUseCaseReq(orderId, "alice")) }
            .isInstanceOf(InvalidOrderStateException::class.java)
            .hasMessage("Order $orderId is PAID")
        assertThat(paymentPort.requests).isEmpty()
    }

    @Test
    fun `confirm sells the seats, exports one ticket per seat and publishes a sold event`() {
        val res = confirm.execute(ConfirmPurchaseUseCaseReq(orderId, "pay-1"))

        assertThat(res.applied).isTrue()
        assertThat(res.ticketCount).isEqualTo(2)
        assertThat(orderDao.findById(orderId)!!.status).isEqualTo(OrderStatus.PAID)
        assertThat(seatDao.statusOf(10)).isEqualTo(SeatStatus.SOLD)
        assertThat(tickets.exported.map { it.eventSeatId }).containsExactlyInAnyOrder(10L, 11L)
        assertThat(tickets.exported.map { it.code }).allMatch { it.matches(Regex("[0-9A-F]{12}")) }.doesNotHaveDuplicates()
        assertThat(seatEvents.events.single().type).isEqualTo(SeatEventType.SOLD)
    }

    @Test
    fun `confirm is idempotent`() {
        confirm.execute(ConfirmPurchaseUseCaseReq(orderId, "pay-1"))

        val second = confirm.execute(ConfirmPurchaseUseCaseReq(orderId, "pay-1"))

        assertThat(second.applied).isFalse()
        assertThat(tickets.exported).hasSize(2)
        assertThat(seatEvents.events).hasSize(1)
    }

    @Test
    fun `fail releases the seats and publishes a released event, once`() {
        val res = fail.execute(FailPurchaseUseCaseReq(orderId, "declined"))

        assertThat(res.applied).isTrue()
        assertThat(orderDao.findById(orderId)!!.status).isEqualTo(OrderStatus.FAILED)
        assertThat(seatDao.statusOf(10)).isEqualTo(SeatStatus.FREE)
        assertThat(seatEvents.events.single().type).isEqualTo(SeatEventType.RELEASED)
        assertThat(fail.execute(FailPurchaseUseCaseReq(orderId, "declined")).applied).isFalse()
        assertThat(confirm.execute(ConfirmPurchaseUseCaseReq(orderId, "late")).applied).isFalse()
    }

    @Test
    fun `confirm for an unknown order fails with not found`() {
        assertThatThrownBy { confirm.execute(ConfirmPurchaseUseCaseReq(999, "x")) }.isInstanceOf(NotFoundException::class.java)
    }
}
```

Run: `mvn -q -pl app/usecase -am test -Dtest=PaymentUseCasesTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: compilation FAIL, `Unresolved reference 'PayOrderUseCaseImpl'`.

- [ ] **Step 3: Use case implementations**

`app/usecase/src/main/kotlin/com/pdl/ticketdrop/usecase/ticket/TicketCodeGenerator.kt`

```kotlin
package com.pdl.ticketdrop.usecase.ticket

import java.security.MessageDigest

object TicketCodeGenerator {

    /** Deterministic, hard-to-guess ticket code: first 12 hex chars of SHA-256(order:seat:paymentRef). */
    fun codeFor(orderId: Long, eventSeatId: Long, paymentRef: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest("$orderId:$eventSeatId:$paymentRef".toByteArray())
        return digest.joinToString("") { "%02X".format(it) }.take(12)
    }
}
```

`app/usecase/src/main/kotlin/com/pdl/ticketdrop/usecase/payment/PayOrderUseCaseImpl.kt`

```kotlin
package com.pdl.ticketdrop.usecase.payment

import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.dto.payment.PaymentRequestDto
import com.pdl.ticketdrop.enums.OrderStatus
import com.pdl.ticketdrop.exception.InvalidOrderStateException
import com.pdl.ticketdrop.exception.NotFoundException
import com.pdl.ticketdrop.port.PaymentPort
import com.pdl.ticketdrop.usecase.payment.request.PayOrderUseCaseReq
import com.pdl.ticketdrop.usecase.payment.response.PayOrderUseCaseRes

class PayOrderUseCaseImpl(
    private val orderDao: OrderDao,
    private val paymentPort: PaymentPort,
) : PayOrderUseCase {

    override fun execute(request: PayOrderUseCaseReq): PayOrderUseCaseRes {
        val order = orderDao.findById(request.orderId)
            ?.takeIf { it.customerRef == request.requesterRef }
            ?: throw NotFoundException("Order ${request.orderId} not found")
        if (order.status != OrderStatus.PENDING_PAYMENT) throw InvalidOrderStateException(order.id, order.status)

        paymentPort.requestPayment(PaymentRequestDto(order.id, order.total.amount, order.total.currency, order.customerRef))
        return PayOrderUseCaseRes(order.id, order.status)
    }
}
```

`app/usecase/src/main/kotlin/com/pdl/ticketdrop/usecase/payment/ConfirmPurchaseUseCaseImpl.kt`

```kotlin
package com.pdl.ticketdrop.usecase.payment

import com.pdl.ticketdrop.dao.EventSeatDao
import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.dto.order.OrderDto
import com.pdl.ticketdrop.dto.seat.EventSeatDto
import com.pdl.ticketdrop.dto.seat.SeatEventDto
import com.pdl.ticketdrop.dto.ticket.ETicketDto
import com.pdl.ticketdrop.enums.OrderStatus
import com.pdl.ticketdrop.enums.SeatEventType
import com.pdl.ticketdrop.exception.NotFoundException
import com.pdl.ticketdrop.port.SeatEventPort
import com.pdl.ticketdrop.port.TicketExportPort
import com.pdl.ticketdrop.usecase.payment.request.ConfirmPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.response.ConfirmPurchaseUseCaseRes
import com.pdl.ticketdrop.usecase.ticket.TicketCodeGenerator
import java.time.Clock
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor

class ConfirmPurchaseUseCaseImpl(
    private val orderDao: OrderDao,
    private val eventSeatDao: EventSeatDao,
    private val seatEventPort: SeatEventPort,
    private val ticketExportPort: TicketExportPort,
    private val ticketExecutor: Executor,
    private val clock: Clock,
) : ConfirmPurchaseUseCase {

    override fun execute(request: ConfirmPurchaseUseCaseReq): ConfirmPurchaseUseCaseRes {
        val now = clock.instant()
        val order = orderDao.findById(request.orderId) ?: throw NotFoundException("Order ${request.orderId} not found")
        if (!orderDao.updateStatus(order.id, OrderStatus.PENDING_PAYMENT, OrderStatus.PAID, request.paymentRef, now)) {
            return ConfirmPurchaseUseCaseRes(applied = false, ticketCount = 0)
        }

        eventSeatDao.markSoldForOrder(order.id)
        val seats = eventSeatDao.findByIds(order.eventId, order.items.map { it.eventSeatId })
        val tickets = generateInParallel(order, seats, request.paymentRef)
        ticketExportPort.export(tickets)
        seatEventPort.publish(SeatEventDto(order.eventId, seats.map { it.id }, SeatEventType.SOLD, now))
        return ConfirmPurchaseUseCaseRes(applied = true, ticketCount = tickets.size)
    }

    /** One task per seat on the ticket pool; join keeps the order of the seats. */
    private fun generateInParallel(order: OrderDto, seats: List<EventSeatDto>, paymentRef: String): List<ETicketDto> =
        seats.map { seat -> CompletableFuture.supplyAsync({ ticketFor(order, seat, paymentRef) }, ticketExecutor) }
            .map { it.join() }

    private fun ticketFor(order: OrderDto, seat: EventSeatDto, paymentRef: String) = ETicketDto(
        code = TicketCodeGenerator.codeFor(order.id, seat.id, paymentRef),
        orderId = order.id,
        eventId = order.eventId,
        eventSeatId = seat.id,
        section = seat.section,
        rowLabel = seat.rowLabel,
        seatNumber = seat.seatNumber,
        customerRef = order.customerRef,
    )
}
```

`app/usecase/src/main/kotlin/com/pdl/ticketdrop/usecase/payment/FailPurchaseUseCaseImpl.kt`

```kotlin
package com.pdl.ticketdrop.usecase.payment

import com.pdl.ticketdrop.dao.EventSeatDao
import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.dto.seat.SeatEventDto
import com.pdl.ticketdrop.enums.OrderStatus
import com.pdl.ticketdrop.enums.SeatEventType
import com.pdl.ticketdrop.exception.NotFoundException
import com.pdl.ticketdrop.port.SeatEventPort
import com.pdl.ticketdrop.usecase.payment.request.FailPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.response.FailPurchaseUseCaseRes
import java.time.Clock

class FailPurchaseUseCaseImpl(
    private val orderDao: OrderDao,
    private val eventSeatDao: EventSeatDao,
    private val seatEventPort: SeatEventPort,
    private val clock: Clock,
) : FailPurchaseUseCase {

    override fun execute(request: FailPurchaseUseCaseReq): FailPurchaseUseCaseRes {
        val now = clock.instant()
        val order = orderDao.findById(request.orderId) ?: throw NotFoundException("Order ${request.orderId} not found")
        if (!orderDao.updateStatus(order.id, OrderStatus.PENDING_PAYMENT, OrderStatus.FAILED, null, now)) {
            return FailPurchaseUseCaseRes(applied = false)
        }

        eventSeatDao.releaseForOrder(order.id)
        seatEventPort.publish(SeatEventDto(order.eventId, order.items.map { it.eventSeatId }, SeatEventType.RELEASED, now))
        return FailPurchaseUseCaseRes(applied = true)
    }
}
```

Run: `mvn -q -pl app/usecase -am test -Dtest=PaymentUseCasesTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: `Tests run: 6, Failures: 0`.

- [ ] **Step 4: Services**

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

Like `AuthServiceImpl` in Phase 2, these two `@Service`s need use case beans that are only wired in Task 8 (launcher). Keep them out of the build until then: create the files in Task 8 Step 1, not now. In this task only the use cases and core contracts are committed.

- [ ] **Step 5: Run the use case module**

Run: `mvn -q -pl app/usecase -am test`
Expected: BUILD SUCCESS; usecase `Tests run: 31`.

- [ ] **Step 6: Commit locally**

```bash
git add app/core app/usecase
git commit -m "feat(payment): add pay, confirm and fail purchase use cases with parallel ticket generation"
```

Pause for review.
