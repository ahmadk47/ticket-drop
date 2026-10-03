# Phase 1 — Foundation and Reserve Flow Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A runnable Kotlin/Spring Boot backend with a Liquibase-managed PostgreSQL schema that lists events and seats, reserves seats without overselling, and returns order status over REST.

**Architecture:** Maven multi-module (root aggregator with `${revision}`), grouping parent `app/` (packaging pom). Strict flow `controller → service → usecase → core ports ← dao`. Use cases are plain Kotlin classes wired in `launcher`; services are Spring `@Service` beans owning the transaction boundary. Oversell guard is an atomic conditional `UPDATE ... WHERE status = 'FREE'`.

**Tech Stack:** Kotlin 2.2.21, Java 17, Spring Boot 3.5.16, Spring Data JPA / Hibernate 6, PostgreSQL 16, Liquibase (formatted SQL), JUnit 5, AssertJ, MockK 1.14.2, Testcontainers, Maven 3.8+.

Spec: `docs/superpowers/specs/2026-10-03-ticket-drop-design.md`

Later phases (separate plans): 2 integration (Camel), 3 Angular UI, 4 integration tests + K6 + pricing refactoring + artifacts/CI.

## Global Constraints

- Base package: `com.pdl.ticketdrop`; groupId `com.pdl.ticketdrop`; version `${revision}` = `1.0-SNAPSHOT`.
- All backend code is Kotlin; sources in `src/main/kotlin`, tests in `src/test/kotlin`.
- No model module. No auth.
- Dependency rule: `controller → service → usecase → core ← dao`. `usecase` and `core` have no Spring dependency.
- Hold TTL: 5 minutes (`ticketdrop.hold-ttl: PT5M`). Max 6 seats per order.
- Backend port `8090` (8080 is taken locally). Local Postgres on host port `5433`.
- Schema changes only through Liquibase changesets; Hibernate `ddl-auto: validate`.
- Files under 500 lines. Commit after every task. No `Co-Authored-By` trailer.
- Run all Maven commands from the repo root.

## File Structure

```
pom.xml                                            root aggregator, BOMs, plugin config
docker-compose.yml                                 local postgres
README.md                                          replace GitLab template
entities/pom.xml
entities/src/main/kotlin/.../entities/
    VenueSectionEntity.kt  SeatEntity.kt  EventEntity.kt  EventPriceEntity.kt
    EventSeatEntity.kt  CustomerOrderEntity.kt  OrderItemEntity.kt
liquibase/pom.xml
liquibase/src/main/kotlin/.../liquibase/LiquibaseMigratorApplication.kt
liquibase/src/main/resources/db/changelog/
    db.changelog-master.yaml  001-schema.sql  100-dev-seed.sql
app/pom.xml
app/core/      domain/ (Event.kt, EventSeat.kt, Order.kt, Price.kt)
               dao/ (EventDao.kt, EventSeatDao.kt, EventPriceDao.kt, OrderDao.kt)
               exception/TicketDropException.kt
               validation/Validator.kt
app/app-test/  FakeEventDao.kt FakeEventSeatDao.kt FakeEventPriceDao.kt FakeOrderDao.kt
app/usecase/   event/ (ListEventsUseCase.kt, GetEventUseCase.kt, GetEventSeatsUseCase.kt)
               reservation/ (ReserveSeatsCommand.kt, ReserveSeatsCommandValidator.kt, ReserveSeatsUseCase.kt)
               order/GetOrderUseCase.kt
app/service/   EventService.kt ReservationService.kt OrderService.kt
app/dao/       repository/ (EventJpaRepository.kt, EventSeatJpaRepository.kt,
                            EventPriceJpaRepository.kt, CustomerOrderJpaRepository.kt)
               Mappers.kt JpaEventDao.kt JpaEventSeatDao.kt JpaEventPriceDao.kt JpaOrderDao.kt
app/controller/ dto/ (EventDtos.kt, ReservationDtos.kt, OrderDtos.kt)
               EventController.kt OrderController.kt ApiExceptionHandler.kt
app/launcher/  TicketDropApplication.kt UseCaseConfig.kt resources/application.yml
```

(`...` = `com/pdl/ticketdrop`)

---

### Task 1: Build skeleton (root POM, `app` parent, `core` module compiles and tests run)

**Files:**
- Create: `pom.xml`
- Create: `app/pom.xml`
- Create: `app/core/pom.xml`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/core/domain/Price.kt`
- Test: `app/core/src/test/kotlin/com/pdl/ticketdrop/core/domain/PriceTest.kt`
- Modify: `.gitignore` (create)

**Interfaces:**
- Produces: `Price(amount: BigDecimal, currency: String)` with `operator fun plus(other: Price): Price` (throws `IllegalArgumentException` on currency mismatch).

- [ ] **Step 1: Create `.gitignore`**

```gitignore
target/
.idea/
*.iml
.flattened-pom.xml
node_modules/
dist/
.angular/
data/
```

- [ ] **Step 2: Create root `pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>com.pdl.ticketdrop</groupId>
    <artifactId>ticket-drop</artifactId>
    <version>${revision}</version>
    <packaging>pom</packaging>

    <modules>
        <module>app</module>
    </modules>

    <properties>
        <revision>1.0-SNAPSHOT</revision>
        <java.version>17</java.version>
        <maven.compiler.release>17</maven.compiler.release>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        <kotlin.version>2.2.21</kotlin.version>
        <spring.boot.version>3.5.16</spring.boot.version>
        <mockk.version>1.14.2</mockk.version>
    </properties>

    <dependencyManagement>
        <dependencies>
            <!-- must precede spring-boot-dependencies: Boot 3.5 pins Kotlin 1.9 -->
            <dependency>
                <groupId>org.jetbrains.kotlin</groupId>
                <artifactId>kotlin-bom</artifactId>
                <version>${kotlin.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
            <dependency>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-dependencies</artifactId>
                <version>${spring.boot.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
            <dependency>
                <groupId>io.mockk</groupId>
                <artifactId>mockk-jvm</artifactId>
                <version>${mockk.version}</version>
            </dependency>
            <dependency>
                <groupId>com.pdl.ticketdrop</groupId>
                <artifactId>entities</artifactId>
                <version>${revision}</version>
            </dependency>
            <dependency>
                <groupId>com.pdl.ticketdrop</groupId>
                <artifactId>liquibase</artifactId>
                <version>${revision}</version>
            </dependency>
            <dependency>
                <groupId>com.pdl.ticketdrop.app</groupId>
                <artifactId>core</artifactId>
                <version>${revision}</version>
            </dependency>
            <dependency>
                <groupId>com.pdl.ticketdrop.app</groupId>
                <artifactId>app-test</artifactId>
                <version>${revision}</version>
            </dependency>
            <dependency>
                <groupId>com.pdl.ticketdrop.app</groupId>
                <artifactId>usecase</artifactId>
                <version>${revision}</version>
            </dependency>
            <dependency>
                <groupId>com.pdl.ticketdrop.app</groupId>
                <artifactId>service</artifactId>
                <version>${revision}</version>
            </dependency>
            <dependency>
                <groupId>com.pdl.ticketdrop.app</groupId>
                <artifactId>dao</artifactId>
                <version>${revision}</version>
            </dependency>
            <dependency>
                <groupId>com.pdl.ticketdrop.app</groupId>
                <artifactId>controller</artifactId>
                <version>${revision}</version>
            </dependency>
        </dependencies>
    </dependencyManagement>

    <dependencies>
        <dependency>
            <groupId>org.jetbrains.kotlin</groupId>
            <artifactId>kotlin-stdlib</artifactId>
        </dependency>
        <dependency>
            <groupId>org.jetbrains.kotlin</groupId>
            <artifactId>kotlin-reflect</artifactId>
        </dependency>
        <dependency>
            <groupId>org.junit.jupiter</groupId>
            <artifactId>junit-jupiter</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.assertj</groupId>
            <artifactId>assertj-core</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>io.mockk</groupId>
            <artifactId>mockk-jvm</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <sourceDirectory>${project.basedir}/src/main/kotlin</sourceDirectory>
        <testSourceDirectory>${project.basedir}/src/test/kotlin</testSourceDirectory>
        <pluginManagement>
            <plugins>
                <plugin>
                    <groupId>org.jetbrains.kotlin</groupId>
                    <artifactId>kotlin-maven-plugin</artifactId>
                    <version>${kotlin.version}</version>
                    <executions>
                        <execution>
                            <id>compile</id>
                            <goals><goal>compile</goal></goals>
                        </execution>
                        <execution>
                            <id>test-compile</id>
                            <goals><goal>test-compile</goal></goals>
                        </execution>
                    </executions>
                    <configuration>
                        <jvmTarget>17</jvmTarget>
                        <javaParameters>true</javaParameters>
                        <args>
                            <arg>-Xjsr305=strict</arg>
                        </args>
                        <compilerPlugins>
                            <plugin>spring</plugin>
                            <plugin>jpa</plugin>
                            <plugin>all-open</plugin>
                        </compilerPlugins>
                        <pluginOptions>
                            <option>all-open:annotation=jakarta.persistence.Entity</option>
                            <option>all-open:annotation=jakarta.persistence.MappedSuperclass</option>
                            <option>all-open:annotation=jakarta.persistence.Embeddable</option>
                        </pluginOptions>
                    </configuration>
                    <dependencies>
                        <dependency>
                            <groupId>org.jetbrains.kotlin</groupId>
                            <artifactId>kotlin-maven-allopen</artifactId>
                            <version>${kotlin.version}</version>
                        </dependency>
                        <dependency>
                            <groupId>org.jetbrains.kotlin</groupId>
                            <artifactId>kotlin-maven-noarg</artifactId>
                            <version>${kotlin.version}</version>
                        </dependency>
                    </dependencies>
                </plugin>
                <plugin>
                    <groupId>org.springframework.boot</groupId>
                    <artifactId>spring-boot-maven-plugin</artifactId>
                    <version>${spring.boot.version}</version>
                </plugin>
            </plugins>
        </pluginManagement>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-surefire-plugin</artifactId>
                <version>3.5.4</version>
            </plugin>
            <plugin>
                <groupId>org.codehaus.mojo</groupId>
                <artifactId>flatten-maven-plugin</artifactId>
                <version>1.6.0</version>
                <configuration>
                    <updatePomFile>true</updatePomFile>
                    <flattenMode>resolveCiFriendliesOnly</flattenMode>
                </configuration>
                <executions>
                    <execution>
                        <id>flatten</id>
                        <phase>process-resources</phase>
                        <goals><goal>flatten</goal></goals>
                    </execution>
                    <execution>
                        <id>flatten-clean</id>
                        <phase>clean</phase>
                        <goals><goal>clean</goal></goals>
                    </execution>
                </executions>
            </plugin>
        </plugins>
    </build>
</project>
```

- [ ] **Step 3: Create `app/pom.xml`**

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

    <groupId>com.pdl.ticketdrop.app</groupId>
    <artifactId>app</artifactId>
    <packaging>pom</packaging>

    <modules>
        <module>core</module>
    </modules>
</project>
```

- [ ] **Step 4: Create `app/core/pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.pdl.ticketdrop.app</groupId>
        <artifactId>app</artifactId>
        <version>${revision}</version>
    </parent>

    <artifactId>core</artifactId>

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

- [ ] **Step 5: Write the failing test**

`app/core/src/test/kotlin/com/pdl/ticketdrop/core/domain/PriceTest.kt`

```kotlin
package com.pdl.ticketdrop.core.domain

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.math.BigDecimal

class PriceTest {

    @Test
    fun `adds prices with the same currency`() {
        val total = Price(BigDecimal("150.00"), "JOD") + Price(BigDecimal("50.00"), "JOD")

        assertThat(total.amount).isEqualByComparingTo("200.00")
        assertThat(total.currency).isEqualTo("JOD")
    }

    @Test
    fun `rejects adding different currencies`() {
        assertThatThrownBy { Price(BigDecimal.ONE, "JOD") + Price(BigDecimal.ONE, "USD") }
            .isInstanceOf(IllegalArgumentException::class.java)
    }
}
```

- [ ] **Step 6: Run test to verify it fails**

Run: `mvn -q -pl app/core -am test`
Expected: compilation FAIL, `Unresolved reference 'Price'`.

- [ ] **Step 7: Write minimal implementation**

`app/core/src/main/kotlin/com/pdl/ticketdrop/core/domain/Price.kt`

```kotlin
package com.pdl.ticketdrop.core.domain

import java.math.BigDecimal

data class Price(val amount: BigDecimal, val currency: String) {

    operator fun plus(other: Price): Price {
        require(currency == other.currency) { "Currency mismatch: $currency vs ${other.currency}" }
        return Price(amount + other.amount, currency)
    }
}
```

- [ ] **Step 8: Run test to verify it passes**

Run: `mvn -q -pl app/core -am test`
Expected: `Tests run: 2, Failures: 0, Errors: 0` and BUILD SUCCESS.

- [ ] **Step 9: Commit**

```bash
git add .gitignore pom.xml app/pom.xml app/core
git commit -m "build: add maven skeleton with kotlin core module"
```

---

### Task 2: Core domain, DAO SPI, exceptions, validator, fake DAOs

**Files:**
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/core/domain/Event.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/core/domain/EventSeat.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/core/domain/Order.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/core/dao/EventDao.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/core/dao/EventSeatDao.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/core/dao/EventPriceDao.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/core/dao/OrderDao.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/core/exception/TicketDropException.kt`
- Create: `app/core/src/main/kotlin/com/pdl/ticketdrop/core/validation/Validator.kt`
- Create: `app/app-test/pom.xml`
- Create: `app/app-test/src/main/kotlin/com/pdl/ticketdrop/apptest/FakeEventDao.kt`
- Create: `app/app-test/src/main/kotlin/com/pdl/ticketdrop/apptest/FakeEventSeatDao.kt`
- Create: `app/app-test/src/main/kotlin/com/pdl/ticketdrop/apptest/FakeEventPriceDao.kt`
- Create: `app/app-test/src/main/kotlin/com/pdl/ticketdrop/apptest/FakeOrderDao.kt`
- Modify: `app/pom.xml` (add `app-test` module)
- Test: `app/core/src/test/kotlin/com/pdl/ticketdrop/core/domain/EventTest.kt`
- Test: `app/app-test/src/test/kotlin/com/pdl/ticketdrop/apptest/FakeEventSeatDaoTest.kt`

**Interfaces:**
- Produces (package `core.domain`):
  - `enum class EventStatus { DRAFT, ON_SALE, SOLD_OUT, CLOSED }`
  - `data class Event(id: Long, venueId: Long, name: String, startsAt: Instant, saleOpensAt: Instant, status: EventStatus)` with `fun isOnSaleAt(now: Instant): Boolean`
  - `enum class SeatStatus { FREE, HELD, SOLD }`
  - `data class EventSeat(id: Long, eventId: Long, section: String, rowLabel: String, seatNumber: Int, priceTier: String, status: SeatStatus)`
  - `enum class OrderStatus { PENDING_PAYMENT, PAID, FAILED, EXPIRED }`
  - `data class OrderItem(eventSeatId: Long, price: BigDecimal)`
  - `data class NewOrder(eventId: Long, customerRef: String, total: Price, items: List<OrderItem>)`
  - `data class Order(id: Long, eventId: Long, customerRef: String, status: OrderStatus, total: Price, items: List<OrderItem>, createdAt: Instant)`
- Produces (package `core.dao`):
  - `EventDao { findAll(): List<Event>; findById(id: Long): Event? }`
  - `EventSeatDao { findByEvent(eventId: Long): List<EventSeat>; findByIds(eventId: Long, ids: Collection<Long>): List<EventSeat>; tryHold(eventId: Long, eventSeatId: Long, hold: SeatHold): Boolean }`
  - `data class SeatHold(orderId: Long, customerRef: String, expiresAt: Instant)`
  - `EventPriceDao { findByEvent(eventId: Long): Map<String, Price> }` (key = price tier)
  - `OrderDao { create(order: NewOrder, createdAt: Instant): Long; findById(id: Long): Order? }`
- Produces (package `core.exception`): sealed `TicketDropException`, `ValidationException(message)`, `NotFoundException(message)`, `SaleNotOpenException(eventId: Long)`, `SeatUnavailableException(eventSeatIds: List<Long>)`
- Produces (package `core.validation`): `fun interface Validator<T> { fun validate(target: T) }`
- Produces (package `apptest`): `FakeEventDao(vararg events: Event)`, `FakeEventSeatDao(vararg seats: EventSeat)` with `fun statusOf(id: Long): SeatStatus` and `fun holdOf(id: Long): SeatHold?`, `FakeEventPriceDao(prices: Map<Long, Map<String, Price>>)`, `FakeOrderDao()` with `val created: List<Order>`

- [ ] **Step 1: Write the failing test for `Event.isOnSaleAt`**

`app/core/src/test/kotlin/com/pdl/ticketdrop/core/domain/EventTest.kt`

```kotlin
package com.pdl.ticketdrop.core.domain

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.Instant

class EventTest {

    private val opensAt = Instant.parse("2026-11-01T10:00:00Z")
    private fun event(status: EventStatus) =
        Event(1, 1, "Launch Night", Instant.parse("2026-12-01T20:00:00Z"), opensAt, status)

    @Test
    fun `is on sale when status is ON_SALE and sale has opened`() {
        assertThat(event(EventStatus.ON_SALE).isOnSaleAt(opensAt)).isTrue()
    }

    @Test
    fun `is not on sale before sale opens`() {
        assertThat(event(EventStatus.ON_SALE).isOnSaleAt(opensAt.minusSeconds(1))).isFalse()
    }

    @Test
    fun `is not on sale when status is not ON_SALE`() {
        assertThat(event(EventStatus.DRAFT).isOnSaleAt(opensAt.plusSeconds(60))).isFalse()
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn -q -pl app/core -am test`
Expected: compilation FAIL, `Unresolved reference 'Event'`.

- [ ] **Step 3: Create domain types**

`app/core/src/main/kotlin/com/pdl/ticketdrop/core/domain/Event.kt`

```kotlin
package com.pdl.ticketdrop.core.domain

import java.time.Instant

enum class EventStatus { DRAFT, ON_SALE, SOLD_OUT, CLOSED }

data class Event(
    val id: Long,
    val venueId: Long,
    val name: String,
    val startsAt: Instant,
    val saleOpensAt: Instant,
    val status: EventStatus,
) {
    fun isOnSaleAt(now: Instant): Boolean =
        status == EventStatus.ON_SALE && !now.isBefore(saleOpensAt)
}
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/core/domain/EventSeat.kt`

```kotlin
package com.pdl.ticketdrop.core.domain

enum class SeatStatus { FREE, HELD, SOLD }

data class EventSeat(
    val id: Long,
    val eventId: Long,
    val section: String,
    val rowLabel: String,
    val seatNumber: Int,
    val priceTier: String,
    val status: SeatStatus,
)
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/core/domain/Order.kt`

```kotlin
package com.pdl.ticketdrop.core.domain

import java.math.BigDecimal
import java.time.Instant

enum class OrderStatus { PENDING_PAYMENT, PAID, FAILED, EXPIRED }

data class OrderItem(val eventSeatId: Long, val price: BigDecimal)

data class NewOrder(
    val eventId: Long,
    val customerRef: String,
    val total: Price,
    val items: List<OrderItem>,
)

data class Order(
    val id: Long,
    val eventId: Long,
    val customerRef: String,
    val status: OrderStatus,
    val total: Price,
    val items: List<OrderItem>,
    val createdAt: Instant,
)
```

- [ ] **Step 4: Create DAO SPI, exceptions, validator**

`app/core/src/main/kotlin/com/pdl/ticketdrop/core/dao/EventDao.kt`

```kotlin
package com.pdl.ticketdrop.core.dao

import com.pdl.ticketdrop.core.domain.Event

interface EventDao {
    fun findAll(): List<Event>
    fun findById(id: Long): Event?
}
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/core/dao/EventSeatDao.kt`

```kotlin
package com.pdl.ticketdrop.core.dao

import com.pdl.ticketdrop.core.domain.EventSeat
import java.time.Instant

data class SeatHold(val orderId: Long, val customerRef: String, val expiresAt: Instant)

interface EventSeatDao {
    fun findByEvent(eventId: Long): List<EventSeat>
    fun findByIds(eventId: Long, ids: Collection<Long>): List<EventSeat>

    /** Atomically moves a FREE seat to HELD. Returns false when the seat is not FREE. */
    fun tryHold(eventId: Long, eventSeatId: Long, hold: SeatHold): Boolean
}
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/core/dao/EventPriceDao.kt`

```kotlin
package com.pdl.ticketdrop.core.dao

import com.pdl.ticketdrop.core.domain.Price

interface EventPriceDao {
    /** Prices keyed by price tier. */
    fun findByEvent(eventId: Long): Map<String, Price>
}
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/core/dao/OrderDao.kt`

```kotlin
package com.pdl.ticketdrop.core.dao

import com.pdl.ticketdrop.core.domain.NewOrder
import com.pdl.ticketdrop.core.domain.Order
import java.time.Instant

interface OrderDao {
    fun create(order: NewOrder, createdAt: Instant): Long
    fun findById(id: Long): Order?
}
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/core/exception/TicketDropException.kt`

```kotlin
package com.pdl.ticketdrop.core.exception

sealed class TicketDropException(message: String) : RuntimeException(message)

class ValidationException(message: String) : TicketDropException(message)

class NotFoundException(message: String) : TicketDropException(message)

class SaleNotOpenException(val eventId: Long) : TicketDropException("Sale is not open for event $eventId")

class SeatUnavailableException(val eventSeatIds: List<Long>) :
    TicketDropException("Seats not available: $eventSeatIds")
```

`app/core/src/main/kotlin/com/pdl/ticketdrop/core/validation/Validator.kt`

```kotlin
package com.pdl.ticketdrop.core.validation

fun interface Validator<T> {
    /** Throws ValidationException when the target is invalid. */
    fun validate(target: T)
}
```

- [ ] **Step 5: Run core tests**

Run: `mvn -q -pl app/core -am test`
Expected: `Tests run: 5, Failures: 0` (PriceTest 2 + EventTest 3), BUILD SUCCESS.

- [ ] **Step 6: Create `app/app-test/pom.xml` and register module**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.pdl.ticketdrop.app</groupId>
        <artifactId>app</artifactId>
        <version>${revision}</version>
    </parent>

    <artifactId>app-test</artifactId>

    <dependencies>
        <dependency>
            <groupId>com.pdl.ticketdrop.app</groupId>
            <artifactId>core</artifactId>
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

In `app/pom.xml` replace the `<modules>` block with:

```xml
    <modules>
        <module>core</module>
        <module>app-test</module>
    </modules>
```

- [ ] **Step 7: Write the failing test for the seat fake**

`app/app-test/src/test/kotlin/com/pdl/ticketdrop/apptest/FakeEventSeatDaoTest.kt`

```kotlin
package com.pdl.ticketdrop.apptest

import com.pdl.ticketdrop.core.dao.SeatHold
import com.pdl.ticketdrop.core.domain.EventSeat
import com.pdl.ticketdrop.core.domain.SeatStatus
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.Instant

class FakeEventSeatDaoTest {

    private val dao = FakeEventSeatDao(
        EventSeat(1, 10, "VIP", "A", 1, "VIP", SeatStatus.FREE),
        EventSeat(2, 10, "VIP", "A", 2, "VIP", SeatStatus.SOLD),
    )
    private val hold = SeatHold(99, "alice", Instant.parse("2026-11-01T10:05:00Z"))

    @Test
    fun `holds a free seat once`() {
        assertThat(dao.tryHold(10, 1, hold)).isTrue()
        assertThat(dao.tryHold(10, 1, hold)).isFalse()
        assertThat(dao.statusOf(1)).isEqualTo(SeatStatus.HELD)
        assertThat(dao.holdOf(1)).isEqualTo(hold)
    }

    @Test
    fun `does not hold a sold seat or a seat of another event`() {
        assertThat(dao.tryHold(10, 2, hold)).isFalse()
        assertThat(dao.tryHold(11, 1, hold)).isFalse()
    }

    @Test
    fun `finds seats by ids within an event`() {
        assertThat(dao.findByIds(10, listOf(1, 2, 3)).map { it.id }).containsExactly(1L, 2L)
        assertThat(dao.findByIds(11, listOf(1))).isEmpty()
    }
}
```

- [ ] **Step 8: Run test to verify it fails**

Run: `mvn -q -pl app/app-test -am test`
Expected: compilation FAIL, `Unresolved reference 'FakeEventSeatDao'`.

- [ ] **Step 9: Create the fakes**

`app/app-test/src/main/kotlin/com/pdl/ticketdrop/apptest/FakeEventDao.kt`

```kotlin
package com.pdl.ticketdrop.apptest

import com.pdl.ticketdrop.core.dao.EventDao
import com.pdl.ticketdrop.core.domain.Event

class FakeEventDao(vararg events: Event) : EventDao {
    private val events = events.associateBy { it.id }

    override fun findAll(): List<Event> = events.values.sortedBy { it.startsAt }
    override fun findById(id: Long): Event? = events[id]
}
```

`app/app-test/src/main/kotlin/com/pdl/ticketdrop/apptest/FakeEventSeatDao.kt`

```kotlin
package com.pdl.ticketdrop.apptest

import com.pdl.ticketdrop.core.dao.EventSeatDao
import com.pdl.ticketdrop.core.dao.SeatHold
import com.pdl.ticketdrop.core.domain.EventSeat
import com.pdl.ticketdrop.core.domain.SeatStatus

class FakeEventSeatDao(vararg seats: EventSeat) : EventSeatDao {
    private val seats = seats.associateBy { it.id }.toMutableMap()
    private val holds = mutableMapOf<Long, SeatHold>()

    override fun findByEvent(eventId: Long): List<EventSeat> =
        seats.values.filter { it.eventId == eventId }.sortedBy { it.id }

    override fun findByIds(eventId: Long, ids: Collection<Long>): List<EventSeat> =
        findByEvent(eventId).filter { it.id in ids }

    override fun tryHold(eventId: Long, eventSeatId: Long, hold: SeatHold): Boolean {
        val seat = seats[eventSeatId] ?: return false
        if (seat.eventId != eventId || seat.status != SeatStatus.FREE) return false
        seats[eventSeatId] = seat.copy(status = SeatStatus.HELD)
        holds[eventSeatId] = hold
        return true
    }

    fun statusOf(id: Long): SeatStatus = seats.getValue(id).status
    fun holdOf(id: Long): SeatHold? = holds[id]
}
```

`app/app-test/src/main/kotlin/com/pdl/ticketdrop/apptest/FakeEventPriceDao.kt`

```kotlin
package com.pdl.ticketdrop.apptest

import com.pdl.ticketdrop.core.dao.EventPriceDao
import com.pdl.ticketdrop.core.domain.Price

class FakeEventPriceDao(private val prices: Map<Long, Map<String, Price>>) : EventPriceDao {
    override fun findByEvent(eventId: Long): Map<String, Price> = prices[eventId].orEmpty()
}
```

`app/app-test/src/main/kotlin/com/pdl/ticketdrop/apptest/FakeOrderDao.kt`

```kotlin
package com.pdl.ticketdrop.apptest

import com.pdl.ticketdrop.core.dao.OrderDao
import com.pdl.ticketdrop.core.domain.NewOrder
import com.pdl.ticketdrop.core.domain.Order
import com.pdl.ticketdrop.core.domain.OrderStatus
import java.time.Instant

class FakeOrderDao : OrderDao {
    private val orders = linkedMapOf<Long, Order>()
    private var nextId = 1L

    val created: List<Order> get() = orders.values.toList()

    override fun create(order: NewOrder, createdAt: Instant): Long {
        val id = nextId++
        orders[id] = Order(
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

    override fun findById(id: Long): Order? = orders[id]
}
```

- [ ] **Step 10: Run tests to verify they pass**

Run: `mvn -q -pl app/app-test -am test`
Expected: `Tests run: 3, Failures: 0` for `FakeEventSeatDaoTest`, BUILD SUCCESS.

- [ ] **Step 11: Commit**

```bash
git add app
git commit -m "feat(core): add domain, dao spi, exceptions and in-memory fakes"
```

---

### Task 3: Use cases (list/get events, seats, reserve, get order)

**Files:**
- Create: `app/usecase/pom.xml`
- Modify: `app/pom.xml` (add `usecase` module)
- Create: `app/usecase/src/main/kotlin/com/pdl/ticketdrop/usecase/event/ListEventsUseCase.kt`
- Create: `app/usecase/src/main/kotlin/com/pdl/ticketdrop/usecase/event/GetEventUseCase.kt`
- Create: `app/usecase/src/main/kotlin/com/pdl/ticketdrop/usecase/event/GetEventSeatsUseCase.kt`
- Create: `app/usecase/src/main/kotlin/com/pdl/ticketdrop/usecase/reservation/ReserveSeatsCommand.kt`
- Create: `app/usecase/src/main/kotlin/com/pdl/ticketdrop/usecase/reservation/ReserveSeatsCommandValidator.kt`
- Create: `app/usecase/src/main/kotlin/com/pdl/ticketdrop/usecase/reservation/ReserveSeatsUseCase.kt`
- Create: `app/usecase/src/main/kotlin/com/pdl/ticketdrop/usecase/order/GetOrderUseCase.kt`
- Test: `app/usecase/src/test/kotlin/com/pdl/ticketdrop/usecase/reservation/ReserveSeatsCommandValidatorTest.kt`
- Test: `app/usecase/src/test/kotlin/com/pdl/ticketdrop/usecase/reservation/ReserveSeatsUseCaseTest.kt`
- Test: `app/usecase/src/test/kotlin/com/pdl/ticketdrop/usecase/event/EventUseCasesTest.kt`

**Interfaces:**
- Consumes: everything produced by Task 2.
- Produces:
  - `ListEventsUseCase(eventDao: EventDao) { fun execute(): List<Event> }`
  - `GetEventUseCase(eventDao: EventDao) { fun execute(eventId: Long): Event }` — throws `NotFoundException`
  - `GetEventSeatsUseCase(getEvent: GetEventUseCase, eventSeatDao: EventSeatDao) { fun execute(eventId: Long): List<EventSeat> }`
  - `GetOrderUseCase(orderDao: OrderDao) { fun execute(orderId: Long): Order }` — throws `NotFoundException`
  - `data class ReserveSeatsCommand(eventId: Long, eventSeatIds: List<Long>, customerRef: String)`
  - `data class Reservation(orderId: Long, expiresAt: Instant, total: Price)`
  - `class ReserveSeatsCommandValidator : Validator<ReserveSeatsCommand>` with `companion object { const val MAX_SEATS_PER_ORDER = 6 }`
  - `ReserveSeatsUseCase(eventDao, eventSeatDao, eventPriceDao, orderDao, clock: Clock, holdTtl: Duration, validator: Validator<ReserveSeatsCommand> = ReserveSeatsCommandValidator()) { fun execute(command: ReserveSeatsCommand): Reservation }`
  - Behaviour: holds seats in ascending id order (avoids DB deadlocks); throws `SeatUnavailableException` listing every seat that could not be held. The caller's transaction must roll back on that exception.

- [ ] **Step 1: Create `app/usecase/pom.xml` and register module**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.pdl.ticketdrop.app</groupId>
        <artifactId>app</artifactId>
        <version>${revision}</version>
    </parent>

    <artifactId>usecase</artifactId>

    <dependencies>
        <dependency>
            <groupId>com.pdl.ticketdrop.app</groupId>
            <artifactId>core</artifactId>
        </dependency>
        <dependency>
            <groupId>com.pdl.ticketdrop.app</groupId>
            <artifactId>app-test</artifactId>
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

`app/pom.xml` modules:

```xml
    <modules>
        <module>core</module>
        <module>app-test</module>
        <module>usecase</module>
    </modules>
```

- [ ] **Step 2: Write the failing validator test**

`app/usecase/src/test/kotlin/com/pdl/ticketdrop/usecase/reservation/ReserveSeatsCommandValidatorTest.kt`

```kotlin
package com.pdl.ticketdrop.usecase.reservation

import com.pdl.ticketdrop.core.exception.ValidationException
import org.assertj.core.api.Assertions.assertThatCode
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class ReserveSeatsCommandValidatorTest {

    private val validator = ReserveSeatsCommandValidator()

    @Test
    fun `accepts a valid command`() {
        assertThatCode { validator.validate(ReserveSeatsCommand(1, listOf(1, 2), "alice")) }
            .doesNotThrowAnyException()
    }

    @Test
    fun `rejects blank customer ref`() {
        assertThatThrownBy { validator.validate(ReserveSeatsCommand(1, listOf(1), " ")) }
            .isInstanceOf(ValidationException::class.java)
            .hasMessage("customerRef is required")
    }

    @Test
    fun `rejects empty seat list`() {
        assertThatThrownBy { validator.validate(ReserveSeatsCommand(1, emptyList(), "alice")) }
            .isInstanceOf(ValidationException::class.java)
            .hasMessage("at least one seat is required")
    }

    @Test
    fun `rejects more than max seats`() {
        assertThatThrownBy { validator.validate(ReserveSeatsCommand(1, (1L..7L).toList(), "alice")) }
            .isInstanceOf(ValidationException::class.java)
            .hasMessage("at most 6 seats per order")
    }

    @Test
    fun `rejects duplicate seats`() {
        assertThatThrownBy { validator.validate(ReserveSeatsCommand(1, listOf(1, 1), "alice")) }
            .isInstanceOf(ValidationException::class.java)
            .hasMessage("duplicate seats in request")
    }
}
```

- [ ] **Step 3: Run test to verify it fails**

Run: `mvn -q -pl app/usecase -am test`
Expected: compilation FAIL, `Unresolved reference 'ReserveSeatsCommandValidator'`.

- [ ] **Step 4: Implement command and validator**

`app/usecase/src/main/kotlin/com/pdl/ticketdrop/usecase/reservation/ReserveSeatsCommand.kt`

```kotlin
package com.pdl.ticketdrop.usecase.reservation

import com.pdl.ticketdrop.core.domain.Price
import java.time.Instant

data class ReserveSeatsCommand(
    val eventId: Long,
    val eventSeatIds: List<Long>,
    val customerRef: String,
)

data class Reservation(
    val orderId: Long,
    val expiresAt: Instant,
    val total: Price,
)
```

`app/usecase/src/main/kotlin/com/pdl/ticketdrop/usecase/reservation/ReserveSeatsCommandValidator.kt`

```kotlin
package com.pdl.ticketdrop.usecase.reservation

import com.pdl.ticketdrop.core.exception.ValidationException
import com.pdl.ticketdrop.core.validation.Validator

class ReserveSeatsCommandValidator : Validator<ReserveSeatsCommand> {

    override fun validate(target: ReserveSeatsCommand) {
        if (target.customerRef.isBlank()) throw ValidationException("customerRef is required")
        if (target.eventSeatIds.isEmpty()) throw ValidationException("at least one seat is required")
        if (target.eventSeatIds.size > MAX_SEATS_PER_ORDER) {
            throw ValidationException("at most $MAX_SEATS_PER_ORDER seats per order")
        }
        if (target.eventSeatIds.toSet().size != target.eventSeatIds.size) {
            throw ValidationException("duplicate seats in request")
        }
    }

    companion object {
        const val MAX_SEATS_PER_ORDER = 6
    }
}
```

- [ ] **Step 5: Run validator test to verify it passes**

Run: `mvn -q -pl app/usecase -am test -Dtest=ReserveSeatsCommandValidatorTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: `Tests run: 5, Failures: 0`.

- [ ] **Step 6: Write the failing reserve use case test**

`app/usecase/src/test/kotlin/com/pdl/ticketdrop/usecase/reservation/ReserveSeatsUseCaseTest.kt`

```kotlin
package com.pdl.ticketdrop.usecase.reservation

import com.pdl.ticketdrop.apptest.FakeEventDao
import com.pdl.ticketdrop.apptest.FakeEventPriceDao
import com.pdl.ticketdrop.apptest.FakeEventSeatDao
import com.pdl.ticketdrop.apptest.FakeOrderDao
import com.pdl.ticketdrop.core.domain.Event
import com.pdl.ticketdrop.core.domain.EventSeat
import com.pdl.ticketdrop.core.domain.EventStatus
import com.pdl.ticketdrop.core.domain.OrderStatus
import com.pdl.ticketdrop.core.domain.Price
import com.pdl.ticketdrop.core.domain.SeatStatus
import com.pdl.ticketdrop.core.exception.NotFoundException
import com.pdl.ticketdrop.core.exception.SaleNotOpenException
import com.pdl.ticketdrop.core.exception.SeatUnavailableException
import com.pdl.ticketdrop.core.exception.ValidationException
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

class ReserveSeatsUseCaseTest {

    private val now = Instant.parse("2026-11-01T10:00:00Z")
    private val clock = Clock.fixed(now, ZoneOffset.UTC)
    private val onSale = Event(1, 1, "Launch Night", now.plusSeconds(86_400), now.minusSeconds(60), EventStatus.ON_SALE)
    private val draft = Event(2, 1, "Later", now.plusSeconds(86_400), now.minusSeconds(60), EventStatus.DRAFT)

    private val seatDao = FakeEventSeatDao(
        EventSeat(10, 1, "VIP", "A", 1, "VIP", SeatStatus.FREE),
        EventSeat(11, 1, "Floor", "B", 1, "STANDARD", SeatStatus.FREE),
        EventSeat(12, 1, "Floor", "B", 2, "STANDARD", SeatStatus.SOLD),
    )
    private val priceDao = FakeEventPriceDao(
        mapOf(1L to mapOf("VIP" to Price(BigDecimal("150.00"), "JOD"), "STANDARD" to Price(BigDecimal("50.00"), "JOD"))),
    )
    private val orderDao = FakeOrderDao()
    private val useCase = ReserveSeatsUseCase(
        FakeEventDao(onSale, draft), seatDao, priceDao, orderDao, clock, Duration.ofMinutes(5),
    )

    @Test
    fun `holds free seats and creates a pending order priced by tier`() {
        val reservation = useCase.execute(ReserveSeatsCommand(1, listOf(11, 10), "alice"))

        assertThat(reservation.expiresAt).isEqualTo(now.plus(Duration.ofMinutes(5)))
        assertThat(reservation.total.amount).isEqualByComparingTo("200.00")
        assertThat(reservation.total.currency).isEqualTo("JOD")

        val order = orderDao.findById(reservation.orderId)!!
        assertThat(order.status).isEqualTo(OrderStatus.PENDING_PAYMENT)
        assertThat(order.customerRef).isEqualTo("alice")
        assertThat(order.items.map { it.eventSeatId }).containsExactlyInAnyOrder(10L, 11L)

        assertThat(seatDao.statusOf(10)).isEqualTo(SeatStatus.HELD)
        assertThat(seatDao.statusOf(11)).isEqualTo(SeatStatus.HELD)
        assertThat(seatDao.holdOf(10)!!.orderId).isEqualTo(reservation.orderId)
    }

    @Test
    fun `fails with every unavailable seat`() {
        assertThatThrownBy { useCase.execute(ReserveSeatsCommand(1, listOf(10, 12), "alice")) }
            .isInstanceOfSatisfying(SeatUnavailableException::class.java) {
                assertThat(it.eventSeatIds).containsExactly(12L)
            }
    }

    @Test
    fun `second customer cannot hold an already held seat`() {
        useCase.execute(ReserveSeatsCommand(1, listOf(10), "alice"))

        assertThatThrownBy { useCase.execute(ReserveSeatsCommand(1, listOf(10), "bob")) }
            .isInstanceOf(SeatUnavailableException::class.java)
    }

    @Test
    fun `fails when event does not exist`() {
        assertThatThrownBy { useCase.execute(ReserveSeatsCommand(99, listOf(10), "alice")) }
            .isInstanceOf(NotFoundException::class.java)
    }

    @Test
    fun `fails when sale is not open`() {
        assertThatThrownBy { useCase.execute(ReserveSeatsCommand(2, listOf(10), "alice")) }
            .isInstanceOf(SaleNotOpenException::class.java)
    }

    @Test
    fun `fails when a seat does not belong to the event`() {
        assertThatThrownBy { useCase.execute(ReserveSeatsCommand(1, listOf(10, 999), "alice")) }
            .isInstanceOf(NotFoundException::class.java)
        assertThat(orderDao.created).isEmpty()
    }

    @Test
    fun `validates the command before touching storage`() {
        assertThatThrownBy { useCase.execute(ReserveSeatsCommand(1, emptyList(), "alice")) }
            .isInstanceOf(ValidationException::class.java)
        assertThat(orderDao.created).isEmpty()
    }
}
```

- [ ] **Step 7: Run test to verify it fails**

Run: `mvn -q -pl app/usecase -am test -Dtest=ReserveSeatsUseCaseTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: compilation FAIL, `Unresolved reference 'ReserveSeatsUseCase'`.

- [ ] **Step 8: Implement `ReserveSeatsUseCase`**

`app/usecase/src/main/kotlin/com/pdl/ticketdrop/usecase/reservation/ReserveSeatsUseCase.kt`

```kotlin
package com.pdl.ticketdrop.usecase.reservation

import com.pdl.ticketdrop.core.dao.EventDao
import com.pdl.ticketdrop.core.dao.EventPriceDao
import com.pdl.ticketdrop.core.dao.EventSeatDao
import com.pdl.ticketdrop.core.dao.OrderDao
import com.pdl.ticketdrop.core.dao.SeatHold
import com.pdl.ticketdrop.core.domain.EventSeat
import com.pdl.ticketdrop.core.domain.NewOrder
import com.pdl.ticketdrop.core.domain.OrderItem
import com.pdl.ticketdrop.core.domain.Price
import com.pdl.ticketdrop.core.exception.NotFoundException
import com.pdl.ticketdrop.core.exception.SaleNotOpenException
import com.pdl.ticketdrop.core.exception.SeatUnavailableException
import com.pdl.ticketdrop.core.exception.ValidationException
import com.pdl.ticketdrop.core.validation.Validator
import java.time.Clock
import java.time.Duration

/**
 * Holds the requested seats and creates a PENDING_PAYMENT order.
 * Must run inside a transaction: a SeatUnavailableException leaves the order and
 * any partial holds behind, so the caller's transaction has to roll back.
 */
class ReserveSeatsUseCase(
    private val eventDao: EventDao,
    private val eventSeatDao: EventSeatDao,
    private val eventPriceDao: EventPriceDao,
    private val orderDao: OrderDao,
    private val clock: Clock,
    private val holdTtl: Duration,
    private val validator: Validator<ReserveSeatsCommand> = ReserveSeatsCommandValidator(),
) {

    fun execute(command: ReserveSeatsCommand): Reservation {
        validator.validate(command)
        val now = clock.instant()

        val event = eventDao.findById(command.eventId)
            ?: throw NotFoundException("Event ${command.eventId} not found")
        if (!event.isOnSaleAt(now)) throw SaleNotOpenException(event.id)

        val seats = eventSeatDao.findByIds(event.id, command.eventSeatIds)
        if (seats.size != command.eventSeatIds.size) {
            throw NotFoundException("Some seats do not belong to event ${event.id}")
        }

        val items = priceItems(event.id, seats)
        val total = items.map { it.second }.reduce(Price::plus)
        val orderId = orderDao.create(
            NewOrder(event.id, command.customerRef, total, items.map { it.first }),
            now,
        )

        val hold = SeatHold(orderId, command.customerRef, now.plus(holdTtl))
        val unavailable = command.eventSeatIds.sorted().filterNot { eventSeatDao.tryHold(event.id, it, hold) }
        if (unavailable.isNotEmpty()) throw SeatUnavailableException(unavailable)

        return Reservation(orderId, hold.expiresAt, total)
    }

    private fun priceItems(eventId: Long, seats: List<EventSeat>): List<Pair<OrderItem, Price>> {
        val prices = eventPriceDao.findByEvent(eventId)
        return seats.map { seat ->
            val price = prices[seat.priceTier]
                ?: throw ValidationException("No price for tier ${seat.priceTier} on event $eventId")
            OrderItem(seat.id, price.amount) to price
        }
    }
}
```

- [ ] **Step 9: Run test to verify it passes**

Run: `mvn -q -pl app/usecase -am test -Dtest=ReserveSeatsUseCaseTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: `Tests run: 7, Failures: 0`.

- [ ] **Step 10: Write the failing test for the read use cases**

`app/usecase/src/test/kotlin/com/pdl/ticketdrop/usecase/event/EventUseCasesTest.kt`

```kotlin
package com.pdl.ticketdrop.usecase.event

import com.pdl.ticketdrop.apptest.FakeEventDao
import com.pdl.ticketdrop.apptest.FakeEventSeatDao
import com.pdl.ticketdrop.apptest.FakeOrderDao
import com.pdl.ticketdrop.core.domain.Event
import com.pdl.ticketdrop.core.domain.EventSeat
import com.pdl.ticketdrop.core.domain.EventStatus
import com.pdl.ticketdrop.core.domain.SeatStatus
import com.pdl.ticketdrop.core.exception.NotFoundException
import com.pdl.ticketdrop.usecase.order.GetOrderUseCase
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.time.Instant

class EventUseCasesTest {

    private val t = Instant.parse("2026-11-01T10:00:00Z")
    private val early = Event(1, 1, "Early", t, t, EventStatus.ON_SALE)
    private val late = Event(2, 1, "Late", t.plusSeconds(3600), t, EventStatus.DRAFT)
    private val eventDao = FakeEventDao(late, early)
    private val seatDao = FakeEventSeatDao(
        EventSeat(1, 1, "VIP", "A", 1, "VIP", SeatStatus.FREE),
        EventSeat(2, 2, "VIP", "A", 1, "VIP", SeatStatus.FREE),
    )
    private val getEvent = GetEventUseCase(eventDao)

    @Test
    fun `lists events ordered by start time`() {
        assertThat(ListEventsUseCase(eventDao).execute().map { it.name }).containsExactly("Early", "Late")
    }

    @Test
    fun `gets an event or fails with not found`() {
        assertThat(getEvent.execute(1)).isEqualTo(early)
        assertThatThrownBy { getEvent.execute(99) }.isInstanceOf(NotFoundException::class.java)
    }

    @Test
    fun `lists seats of an existing event only`() {
        val useCase = GetEventSeatsUseCase(getEvent, seatDao)

        assertThat(useCase.execute(1).map { it.id }).containsExactly(1L)
        assertThatThrownBy { useCase.execute(99) }.isInstanceOf(NotFoundException::class.java)
    }

    @Test
    fun `get order fails with not found for unknown id`() {
        assertThatThrownBy { GetOrderUseCase(FakeOrderDao()).execute(5) }
            .isInstanceOf(NotFoundException::class.java)
            .hasMessage("Order 5 not found")
    }
}
```

- [ ] **Step 11: Run test to verify it fails**

Run: `mvn -q -pl app/usecase -am test -Dtest=EventUseCasesTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: compilation FAIL, `Unresolved reference 'ListEventsUseCase'`.

- [ ] **Step 12: Implement read use cases**

`app/usecase/src/main/kotlin/com/pdl/ticketdrop/usecase/event/ListEventsUseCase.kt`

```kotlin
package com.pdl.ticketdrop.usecase.event

import com.pdl.ticketdrop.core.dao.EventDao
import com.pdl.ticketdrop.core.domain.Event

class ListEventsUseCase(private val eventDao: EventDao) {
    fun execute(): List<Event> = eventDao.findAll()
}
```

`app/usecase/src/main/kotlin/com/pdl/ticketdrop/usecase/event/GetEventUseCase.kt`

```kotlin
package com.pdl.ticketdrop.usecase.event

import com.pdl.ticketdrop.core.dao.EventDao
import com.pdl.ticketdrop.core.domain.Event
import com.pdl.ticketdrop.core.exception.NotFoundException

class GetEventUseCase(private val eventDao: EventDao) {
    fun execute(eventId: Long): Event =
        eventDao.findById(eventId) ?: throw NotFoundException("Event $eventId not found")
}
```

`app/usecase/src/main/kotlin/com/pdl/ticketdrop/usecase/event/GetEventSeatsUseCase.kt`

```kotlin
package com.pdl.ticketdrop.usecase.event

import com.pdl.ticketdrop.core.dao.EventSeatDao
import com.pdl.ticketdrop.core.domain.EventSeat

class GetEventSeatsUseCase(
    private val getEvent: GetEventUseCase,
    private val eventSeatDao: EventSeatDao,
) {
    fun execute(eventId: Long): List<EventSeat> {
        getEvent.execute(eventId)
        return eventSeatDao.findByEvent(eventId)
    }
}
```

`app/usecase/src/main/kotlin/com/pdl/ticketdrop/usecase/order/GetOrderUseCase.kt`

```kotlin
package com.pdl.ticketdrop.usecase.order

import com.pdl.ticketdrop.core.dao.OrderDao
import com.pdl.ticketdrop.core.domain.Order
import com.pdl.ticketdrop.core.exception.NotFoundException

class GetOrderUseCase(private val orderDao: OrderDao) {
    fun execute(orderId: Long): Order =
        orderDao.findById(orderId) ?: throw NotFoundException("Order $orderId not found")
}
```

- [ ] **Step 13: Run all use case tests**

Run: `mvn -q -pl app/usecase -am test`
Expected: usecase module `Tests run: 16, Failures: 0`, BUILD SUCCESS.

- [ ] **Step 14: Commit**

```bash
git add app
git commit -m "feat(usecase): add reserve seats and read use cases"
```

---

### Task 4: Schema — `entities` and `liquibase` modules

**Files:**
- Modify: `pom.xml` (add `entities`, `liquibase` modules before `app`)
- Create: `docker-compose.yml`
- Create: `liquibase/pom.xml`
- Create: `liquibase/src/main/kotlin/com/pdl/ticketdrop/liquibase/LiquibaseMigratorApplication.kt`
- Create: `liquibase/src/main/resources/db/changelog/db.changelog-master.yaml`
- Create: `liquibase/src/main/resources/db/changelog/001-schema.sql`
- Create: `liquibase/src/main/resources/db/changelog/100-dev-seed.sql`
- Create: `entities/pom.xml`
- Create: `entities/src/main/kotlin/com/pdl/ticketdrop/entities/VenueSectionEntity.kt`
- Create: `entities/src/main/kotlin/com/pdl/ticketdrop/entities/SeatEntity.kt`
- Create: `entities/src/main/kotlin/com/pdl/ticketdrop/entities/EventEntity.kt`
- Create: `entities/src/main/kotlin/com/pdl/ticketdrop/entities/EventPriceEntity.kt`
- Create: `entities/src/main/kotlin/com/pdl/ticketdrop/entities/EventSeatEntity.kt`
- Create: `entities/src/main/kotlin/com/pdl/ticketdrop/entities/CustomerOrderEntity.kt`
- Create: `entities/src/main/kotlin/com/pdl/ticketdrop/entities/OrderItemEntity.kt`

**Interfaces:**
- Produces: classpath changelog `db/changelog/db.changelog-master.yaml`; dev seed (context `dev`): venue 1, sections 1 (`VIP`/tier `VIP`) and 2 (`Floor`/tier `STANDARD`), 400 seats (10 rows `A`–`J` × 20 per section), event 1 `Launch Night` `ON_SALE`, prices VIP 150.00 JOD / STANDARD 50.00 JOD, `event_seat` ids 1..400 for event 1.
- Produces: entity classes in `com.pdl.ticketdrop.entities` with string `status` columns (entities do not depend on `core`).
- Produces: `liquibase` jar usable as a test dependency (plain jar) plus `liquibase-<version>-exec.jar` runnable migrator.

No unit test in this task: the schema is verified by the DAO tests in Task 5 (Hibernate `ddl-auto: validate` against the migrated schema). Step 9 smoke-runs the migrator.

- [ ] **Step 1: Register modules in root `pom.xml`**

```xml
    <modules>
        <module>entities</module>
        <module>liquibase</module>
        <module>app</module>
    </modules>
```

- [ ] **Step 2: Create `docker-compose.yml`**

```yaml
services:
  postgres:
    image: postgres:16-alpine
    container_name: ticketdrop-postgres
    environment:
      POSTGRES_DB: ticketdrop
      POSTGRES_USER: ticketdrop
      POSTGRES_PASSWORD: ticketdrop
    ports:
      - "5433:5432"
    volumes:
      - ticketdrop-pg:/var/lib/postgresql/data

volumes:
  ticketdrop-pg:
```

- [ ] **Step 3: Create `liquibase/pom.xml`**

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

    <artifactId>liquibase</artifactId>

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-jdbc</artifactId>
        </dependency>
        <dependency>
            <groupId>org.liquibase</groupId>
            <artifactId>liquibase-core</artifactId>
        </dependency>
        <dependency>
            <groupId>org.postgresql</groupId>
            <artifactId>postgresql</artifactId>
            <scope>runtime</scope>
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
                        <configuration>
                            <classifier>exec</classifier>
                        </configuration>
                    </execution>
                </executions>
            </plugin>
        </plugins>
    </build>
</project>
```

- [ ] **Step 4: Create the migrator application**

No `application.yml` in this module on purpose: it is on the test classpath of `dao` and `launcher`, and a second `application.yml` would shadow theirs. Defaults are set programmatically; the datasource comes from `SPRING_DATASOURCE_*` env vars.

`liquibase/src/main/kotlin/com/pdl/ticketdrop/liquibase/LiquibaseMigratorApplication.kt`

```kotlin
package com.pdl.ticketdrop.liquibase

import org.springframework.boot.WebApplicationType
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.builder.SpringApplicationBuilder

@SpringBootApplication
class LiquibaseMigratorApplication

fun main(args: Array<String>) {
    SpringApplicationBuilder(LiquibaseMigratorApplication::class.java)
        .web(WebApplicationType.NONE)
        .properties(
            "spring.liquibase.change-log=classpath:db/changelog/db.changelog-master.yaml",
        )
        .run(*args)
        .close()
}
```

- [ ] **Step 5: Create the changelogs**

`liquibase/src/main/resources/db/changelog/db.changelog-master.yaml`

```yaml
databaseChangeLog:
  - include:
      file: db/changelog/001-schema.sql
  - include:
      file: db/changelog/100-dev-seed.sql
```

`liquibase/src/main/resources/db/changelog/001-schema.sql`

```sql
--liquibase formatted sql

--changeset ahmadk47:001-venue
CREATE TABLE venue (
    id         BIGSERIAL PRIMARY KEY,
    name       VARCHAR(200) NOT NULL,
    city       VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE venue_section (
    id         BIGSERIAL PRIMARY KEY,
    venue_id   BIGINT       NOT NULL REFERENCES venue (id),
    name       VARCHAR(100) NOT NULL,
    price_tier VARCHAR(50)  NOT NULL
);

CREATE TABLE seat (
    id          BIGSERIAL PRIMARY KEY,
    section_id  BIGINT      NOT NULL REFERENCES venue_section (id),
    row_label   VARCHAR(10) NOT NULL,
    seat_number INT         NOT NULL,
    CONSTRAINT uq_seat UNIQUE (section_id, row_label, seat_number)
);

--changeset ahmadk47:002-event
CREATE TABLE event (
    id            BIGSERIAL PRIMARY KEY,
    venue_id      BIGINT       NOT NULL REFERENCES venue (id),
    name          VARCHAR(200) NOT NULL,
    starts_at     TIMESTAMPTZ  NOT NULL,
    sale_opens_at TIMESTAMPTZ  NOT NULL,
    status        VARCHAR(20)  NOT NULL
);

CREATE TABLE event_price (
    id         BIGSERIAL PRIMARY KEY,
    event_id   BIGINT         NOT NULL REFERENCES event (id),
    price_tier VARCHAR(50)    NOT NULL,
    amount     NUMERIC(12, 2) NOT NULL,
    currency   VARCHAR(3)     NOT NULL,
    CONSTRAINT uq_event_price UNIQUE (event_id, price_tier)
);

--changeset ahmadk47:003-order-and-seat
CREATE TABLE customer_order (
    id           BIGSERIAL PRIMARY KEY,
    event_id     BIGINT         NOT NULL REFERENCES event (id),
    customer_ref VARCHAR(100)   NOT NULL,
    status       VARCHAR(20)    NOT NULL,
    total_amount NUMERIC(12, 2) NOT NULL,
    currency     VARCHAR(3)     NOT NULL,
    payment_ref  VARCHAR(100),
    created_at   TIMESTAMPTZ    NOT NULL,
    updated_at   TIMESTAMPTZ    NOT NULL
);

CREATE TABLE event_seat (
    id              BIGSERIAL PRIMARY KEY,
    event_id        BIGINT      NOT NULL REFERENCES event (id),
    seat_id         BIGINT      NOT NULL REFERENCES seat (id),
    status          VARCHAR(10) NOT NULL DEFAULT 'FREE',
    held_by         VARCHAR(100),
    hold_expires_at TIMESTAMPTZ,
    order_id        BIGINT REFERENCES customer_order (id),
    version         BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT uq_event_seat UNIQUE (event_id, seat_id)
);

CREATE INDEX ix_event_seat_event_status ON event_seat (event_id, status);
CREATE INDEX ix_event_seat_hold_expiry ON event_seat (hold_expires_at) WHERE status = 'HELD';

CREATE TABLE order_item (
    id            BIGSERIAL PRIMARY KEY,
    order_id      BIGINT         NOT NULL REFERENCES customer_order (id),
    event_seat_id BIGINT         NOT NULL REFERENCES event_seat (id),
    price         NUMERIC(12, 2) NOT NULL
);

--changeset ahmadk47:004-integration
CREATE TABLE promo_code (
    id           BIGSERIAL PRIMARY KEY,
    event_id     BIGINT      NOT NULL REFERENCES event (id),
    code         VARCHAR(50) NOT NULL UNIQUE,
    discount_pct INT         NOT NULL,
    max_uses     INT         NOT NULL,
    used_count   INT         NOT NULL DEFAULT 0
);

CREATE TABLE integration_log (
    id          BIGSERIAL PRIMARY KEY,
    channel     VARCHAR(20)  NOT NULL,
    direction   VARCHAR(10)  NOT NULL,
    payload_ref VARCHAR(500),
    status      VARCHAR(20)  NOT NULL,
    error       TEXT,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
```

`liquibase/src/main/resources/db/changelog/100-dev-seed.sql`

```sql
--liquibase formatted sql

--changeset ahmadk47:100-dev-seed context:dev
INSERT INTO venue (id, name, city) VALUES (1, 'Amman Arena', 'Amman');
INSERT INTO venue_section (id, venue_id, name, price_tier) VALUES (1, 1, 'VIP', 'VIP'), (2, 1, 'Floor', 'STANDARD');

INSERT INTO seat (section_id, row_label, seat_number)
SELECT s.id, chr(64 + r), n
FROM venue_section s
         CROSS JOIN generate_series(1, 10) AS r
         CROSS JOIN generate_series(1, 20) AS n
ORDER BY s.id, r, n;

INSERT INTO event (id, venue_id, name, starts_at, sale_opens_at, status)
VALUES (1, 1, 'Launch Night', now() + INTERVAL '30 days', now() - INTERVAL '1 hour', 'ON_SALE');

INSERT INTO event_price (event_id, price_tier, amount, currency)
VALUES (1, 'VIP', 150.00, 'JOD'), (1, 'STANDARD', 50.00, 'JOD');

INSERT INTO event_seat (event_id, seat_id)
SELECT 1, id FROM seat ORDER BY id;

SELECT setval('venue_id_seq', 1);
SELECT setval('venue_section_id_seq', 2);
SELECT setval('event_id_seq', 1);
```

With this seed, `event_seat` ids 1–200 are VIP (tier `VIP`) and 201–400 are Floor (tier `STANDARD`).

- [ ] **Step 6: Create `entities/pom.xml`**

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

    <artifactId>entities</artifactId>

    <dependencies>
        <dependency>
            <groupId>jakarta.persistence</groupId>
            <artifactId>jakarta.persistence-api</artifactId>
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

- [ ] **Step 7: Create entity classes**

`entities/src/main/kotlin/com/pdl/ticketdrop/entities/VenueSectionEntity.kt`

```kotlin
package com.pdl.ticketdrop.entities

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "venue_section")
class VenueSectionEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(name = "venue_id", nullable = false)
    var venueId: Long = 0,

    @Column(nullable = false)
    var name: String = "",

    @Column(name = "price_tier", nullable = false)
    var priceTier: String = "",
)
```

`entities/src/main/kotlin/com/pdl/ticketdrop/entities/SeatEntity.kt`

```kotlin
package com.pdl.ticketdrop.entities

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table

@Entity
@Table(name = "seat")
class SeatEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "section_id", nullable = false)
    var section: VenueSectionEntity? = null,

    @Column(name = "row_label", nullable = false)
    var rowLabel: String = "",

    @Column(name = "seat_number", nullable = false)
    var seatNumber: Int = 0,
)
```

`entities/src/main/kotlin/com/pdl/ticketdrop/entities/EventEntity.kt`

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
@Table(name = "event")
class EventEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(name = "venue_id", nullable = false)
    var venueId: Long = 0,

    @Column(nullable = false)
    var name: String = "",

    @Column(name = "starts_at", nullable = false)
    var startsAt: Instant = Instant.EPOCH,

    @Column(name = "sale_opens_at", nullable = false)
    var saleOpensAt: Instant = Instant.EPOCH,

    @Column(nullable = false)
    var status: String = "DRAFT",
)
```

`entities/src/main/kotlin/com/pdl/ticketdrop/entities/EventPriceEntity.kt`

```kotlin
package com.pdl.ticketdrop.entities

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.math.BigDecimal

@Entity
@Table(name = "event_price")
class EventPriceEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(name = "event_id", nullable = false)
    var eventId: Long = 0,

    @Column(name = "price_tier", nullable = false)
    var priceTier: String = "",

    @Column(nullable = false, precision = 12, scale = 2)
    var amount: BigDecimal = BigDecimal.ZERO,

    @Column(nullable = false, length = 3)
    var currency: String = "",
)
```

`entities/src/main/kotlin/com/pdl/ticketdrop/entities/EventSeatEntity.kt`

```kotlin
package com.pdl.ticketdrop.entities

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "event_seat")
class EventSeatEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(name = "event_id", nullable = false)
    var eventId: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seat_id", nullable = false)
    var seat: SeatEntity? = null,

    @Column(nullable = false)
    var status: String = "FREE",

    @Column(name = "held_by")
    var heldBy: String? = null,

    @Column(name = "hold_expires_at")
    var holdExpiresAt: Instant? = null,

    @Column(name = "order_id")
    var orderId: Long? = null,
)
```

`entities/src/main/kotlin/com/pdl/ticketdrop/entities/OrderItemEntity.kt`

```kotlin
package com.pdl.ticketdrop.entities

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.math.BigDecimal

@Entity
@Table(name = "order_item")
class OrderItemEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(name = "event_seat_id", nullable = false)
    var eventSeatId: Long = 0,

    @Column(nullable = false, precision = 12, scale = 2)
    var price: BigDecimal = BigDecimal.ZERO,
)
```

`entities/src/main/kotlin/com/pdl/ticketdrop/entities/CustomerOrderEntity.kt`

```kotlin
package com.pdl.ticketdrop.entities

import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.OneToMany
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant

@Entity
@Table(name = "customer_order")
class CustomerOrderEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(name = "event_id", nullable = false)
    var eventId: Long = 0,

    @Column(name = "customer_ref", nullable = false)
    var customerRef: String = "",

    @Column(nullable = false)
    var status: String = "PENDING_PAYMENT",

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    var totalAmount: BigDecimal = BigDecimal.ZERO,

    @Column(nullable = false, length = 3)
    var currency: String = "",

    @Column(name = "payment_ref")
    var paymentRef: String? = null,

    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.EPOCH,

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.EPOCH,

    @OneToMany(cascade = [CascadeType.ALL], orphanRemoval = true)
    @JoinColumn(name = "order_id", nullable = false)
    var items: MutableList<OrderItemEntity> = mutableListOf(),
)
```

- [ ] **Step 8: Build everything**

Run: `mvn -q clean install -DskipTests`
Expected: BUILD SUCCESS; `liquibase/target/liquibase-1.0-SNAPSHOT-exec.jar` exists.

- [ ] **Step 9: Smoke-run the migrator against local Postgres**

```bash
docker compose up -d postgres
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/ticketdrop \
SPRING_DATASOURCE_USERNAME=ticketdrop SPRING_DATASOURCE_PASSWORD=ticketdrop \
SPRING_LIQUIBASE_CONTEXTS=dev \
java -jar liquibase/target/liquibase-1.0-SNAPSHOT-exec.jar
docker exec ticketdrop-postgres psql -U ticketdrop -d ticketdrop -tAc "select count(*) from event_seat"
```

Expected: migrator exits 0; the query prints `400`.

- [ ] **Step 10: Commit**

```bash
git add pom.xml docker-compose.yml entities liquibase
git commit -m "feat(db): add liquibase schema, dev seed and jpa entities"
```

---

### Task 5: DAO module (JPA implementations of the core SPI)

**Files:**
- Create: `app/dao/pom.xml`
- Modify: `app/pom.xml` (add `dao` module)
- Create: `app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/repository/EventJpaRepository.kt`
- Create: `app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/repository/EventSeatJpaRepository.kt`
- Create: `app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/repository/EventPriceJpaRepository.kt`
- Create: `app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/repository/CustomerOrderJpaRepository.kt`
- Create: `app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/Mappers.kt`
- Create: `app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/JpaEventDao.kt`
- Create: `app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/JpaEventSeatDao.kt`
- Create: `app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/JpaEventPriceDao.kt`
- Create: `app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/JpaOrderDao.kt`
- Test: `app/dao/src/test/kotlin/com/pdl/ticketdrop/dao/DaoTestApplication.kt`
- Test: `app/dao/src/test/kotlin/com/pdl/ticketdrop/dao/PostgresTestConfig.kt`
- Test: `app/dao/src/test/resources/application.yml`
- Test: `app/dao/src/test/kotlin/com/pdl/ticketdrop/dao/JpaDaoTest.kt`

**Interfaces:**
- Consumes: core SPI (Task 2), entities + changelog (Task 4).
- Produces: Spring beans `JpaEventDao : EventDao`, `JpaEventSeatDao : EventSeatDao`, `JpaEventPriceDao : EventPriceDao`, `JpaOrderDao : OrderDao`, all `@Repository` in package `com.pdl.ticketdrop.dao`; JPA repositories in `com.pdl.ticketdrop.dao.repository`.

Requires Docker (Testcontainers).

- [ ] **Step 1: Create `app/dao/pom.xml` and register module**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.pdl.ticketdrop.app</groupId>
        <artifactId>app</artifactId>
        <version>${revision}</version>
    </parent>

    <artifactId>dao</artifactId>

    <dependencies>
        <dependency>
            <groupId>com.pdl.ticketdrop.app</groupId>
            <artifactId>core</artifactId>
        </dependency>
        <dependency>
            <groupId>com.pdl.ticketdrop</groupId>
            <artifactId>entities</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-jpa</artifactId>
        </dependency>
        <dependency>
            <groupId>org.postgresql</groupId>
            <artifactId>postgresql</artifactId>
            <scope>runtime</scope>
        </dependency>

        <dependency>
            <groupId>com.pdl.ticketdrop</groupId>
            <artifactId>liquibase</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.liquibase</groupId>
            <artifactId>liquibase-core</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-testcontainers</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.testcontainers</groupId>
            <artifactId>postgresql</artifactId>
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

`app/pom.xml` modules:

```xml
    <modules>
        <module>core</module>
        <module>app-test</module>
        <module>usecase</module>
        <module>dao</module>
    </modules>
```

- [ ] **Step 2: Create test support**

`app/dao/src/test/kotlin/com/pdl/ticketdrop/dao/DaoTestApplication.kt`

```kotlin
package com.pdl.ticketdrop.dao

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.autoconfigure.domain.EntityScan

@SpringBootApplication
@EntityScan("com.pdl.ticketdrop.entities")
class DaoTestApplication
```

`app/dao/src/test/kotlin/com/pdl/ticketdrop/dao/PostgresTestConfig.kt`

```kotlin
package com.pdl.ticketdrop.dao

import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Bean
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName

@TestConfiguration(proxyBeanMethods = false)
class PostgresTestConfig {

    @Bean
    @ServiceConnection
    fun postgres(): PostgreSQLContainer<*> = PostgreSQLContainer<Nothing>(DockerImageName.parse("postgres:16-alpine"))
}
```

`app/dao/src/test/resources/application.yml`

```yaml
spring:
  jpa:
    open-in-view: false
    hibernate:
      ddl-auto: validate
  liquibase:
    change-log: classpath:db/changelog/db.changelog-master.yaml
    contexts: dev
```

- [ ] **Step 3: Write the failing DAO test**

`app/dao/src/test/kotlin/com/pdl/ticketdrop/dao/JpaDaoTest.kt`

```kotlin
package com.pdl.ticketdrop.dao

import com.pdl.ticketdrop.core.dao.SeatHold
import com.pdl.ticketdrop.core.domain.EventStatus
import com.pdl.ticketdrop.core.domain.NewOrder
import com.pdl.ticketdrop.core.domain.OrderItem
import com.pdl.ticketdrop.core.domain.OrderStatus
import com.pdl.ticketdrop.core.domain.Price
import com.pdl.ticketdrop.core.domain.SeatStatus
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.context.annotation.Import
import java.math.BigDecimal
import java.time.Instant

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestConfig::class, JpaEventDao::class, JpaEventSeatDao::class, JpaEventPriceDao::class, JpaOrderDao::class)
class JpaDaoTest(
    @Autowired private val eventDao: JpaEventDao,
    @Autowired private val seatDao: JpaEventSeatDao,
    @Autowired private val priceDao: JpaEventPriceDao,
    @Autowired private val orderDao: JpaOrderDao,
) {

    private val now = Instant.parse("2026-11-01T10:00:00Z")

    @Test
    fun `reads seeded event`() {
        val event = eventDao.findById(1)!!

        assertThat(event.name).isEqualTo("Launch Night")
        assertThat(event.status).isEqualTo(EventStatus.ON_SALE)
        assertThat(eventDao.findAll().map { it.id }).contains(1L)
        assertThat(eventDao.findById(999)).isNull()
    }

    @Test
    fun `reads seats with section and tier`() {
        val seats = seatDao.findByEvent(1)

        assertThat(seats).hasSize(400)
        val first = seats.first()
        assertThat(first.id).isEqualTo(1L)
        assertThat(first.section).isEqualTo("VIP")
        assertThat(first.priceTier).isEqualTo("VIP")
        assertThat(first.rowLabel).isEqualTo("A")
        assertThat(first.seatNumber).isEqualTo(1)
        assertThat(first.status).isEqualTo(SeatStatus.FREE)
        assertThat(seatDao.findByIds(1, listOf(1, 201, 9999)).map { it.priceTier }).containsExactly("VIP", "STANDARD")
    }

    @Test
    fun `reads prices by tier`() {
        val prices = priceDao.findByEvent(1)

        assertThat(prices.getValue("VIP").amount).isEqualByComparingTo("150.00")
        assertThat(prices.getValue("STANDARD").currency).isEqualTo("JOD")
    }

    @Test
    fun `creates an order and holds a free seat only once`() {
        val orderId = orderDao.create(
            NewOrder(1, "alice", Price(BigDecimal("150.00"), "JOD"), listOf(OrderItem(5, BigDecimal("150.00")))),
            now,
        )
        val hold = SeatHold(orderId, "alice", now.plusSeconds(300))

        assertThat(seatDao.tryHold(1, 5, hold)).isTrue()
        assertThat(seatDao.tryHold(1, 5, hold)).isFalse()
        assertThat(seatDao.tryHold(2, 6, hold)).isFalse()
        assertThat(seatDao.findByIds(1, listOf(5)).single().status).isEqualTo(SeatStatus.HELD)

        val order = orderDao.findById(orderId)!!
        assertThat(order.status).isEqualTo(OrderStatus.PENDING_PAYMENT)
        assertThat(order.total.amount).isEqualByComparingTo("150.00")
        assertThat(order.items.map { it.eventSeatId }).containsExactly(5L)
        assertThat(order.createdAt).isEqualTo(now)
    }
}
```

- [ ] **Step 4: Run test to verify it fails**

Run: `mvn -q -pl app/dao -am test -Dtest=JpaDaoTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: compilation FAIL, `Unresolved reference 'JpaEventDao'`.

- [ ] **Step 5: Create the JPA repositories**

`app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/repository/EventJpaRepository.kt`

```kotlin
package com.pdl.ticketdrop.dao.repository

import com.pdl.ticketdrop.entities.EventEntity
import org.springframework.data.jpa.repository.JpaRepository

interface EventJpaRepository : JpaRepository<EventEntity, Long>
```

`app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/repository/EventSeatJpaRepository.kt`

```kotlin
package com.pdl.ticketdrop.dao.repository

import com.pdl.ticketdrop.entities.EventSeatEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import java.time.Instant

interface EventSeatJpaRepository : JpaRepository<EventSeatEntity, Long> {

    @Query(
        "select es from EventSeatEntity es join fetch es.seat s join fetch s.section " +
            "where es.eventId = :eventId order by es.id",
    )
    fun findByEventWithSeat(eventId: Long): List<EventSeatEntity>

    @Query(
        "select es from EventSeatEntity es join fetch es.seat s join fetch s.section " +
            "where es.eventId = :eventId and es.id in :ids order by es.id",
    )
    fun findByEventAndIdsWithSeat(eventId: Long, ids: Collection<Long>): List<EventSeatEntity>

    /** Oversell guard: only one concurrent caller can move a FREE seat to HELD. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(
        "update EventSeatEntity es set es.status = 'HELD', es.heldBy = :heldBy, " +
            "es.holdExpiresAt = :expiresAt, es.orderId = :orderId " +
            "where es.id = :id and es.eventId = :eventId and es.status = 'FREE'",
    )
    fun holdIfFree(eventId: Long, id: Long, orderId: Long, heldBy: String, expiresAt: Instant): Int
}
```

`app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/repository/EventPriceJpaRepository.kt`

```kotlin
package com.pdl.ticketdrop.dao.repository

import com.pdl.ticketdrop.entities.EventPriceEntity
import org.springframework.data.jpa.repository.JpaRepository

interface EventPriceJpaRepository : JpaRepository<EventPriceEntity, Long> {
    fun findByEventId(eventId: Long): List<EventPriceEntity>
}
```

`app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/repository/CustomerOrderJpaRepository.kt`

```kotlin
package com.pdl.ticketdrop.dao.repository

import com.pdl.ticketdrop.entities.CustomerOrderEntity
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository

interface CustomerOrderJpaRepository : JpaRepository<CustomerOrderEntity, Long> {

    @EntityGraph(attributePaths = ["items"])
    fun findWithItemsById(id: Long): CustomerOrderEntity?
}
```

- [ ] **Step 6: Create mappers and DAO implementations**

`app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/Mappers.kt`

```kotlin
package com.pdl.ticketdrop.dao

import com.pdl.ticketdrop.core.domain.Event
import com.pdl.ticketdrop.core.domain.EventSeat
import com.pdl.ticketdrop.core.domain.EventStatus
import com.pdl.ticketdrop.core.domain.Order
import com.pdl.ticketdrop.core.domain.OrderItem
import com.pdl.ticketdrop.core.domain.OrderStatus
import com.pdl.ticketdrop.core.domain.Price
import com.pdl.ticketdrop.core.domain.SeatStatus
import com.pdl.ticketdrop.entities.CustomerOrderEntity
import com.pdl.ticketdrop.entities.EventEntity
import com.pdl.ticketdrop.entities.EventSeatEntity

internal fun EventEntity.toDomain() = Event(
    id = id!!,
    venueId = venueId,
    name = name,
    startsAt = startsAt,
    saleOpensAt = saleOpensAt,
    status = EventStatus.valueOf(status),
)

internal fun EventSeatEntity.toDomain(): EventSeat {
    val seat = requireNotNull(seat) { "event_seat $id has no seat" }
    val section = requireNotNull(seat.section) { "seat ${seat.id} has no section" }
    return EventSeat(
        id = id!!,
        eventId = eventId,
        section = section.name,
        rowLabel = seat.rowLabel,
        seatNumber = seat.seatNumber,
        priceTier = section.priceTier,
        status = SeatStatus.valueOf(status),
    )
}

internal fun CustomerOrderEntity.toDomain() = Order(
    id = id!!,
    eventId = eventId,
    customerRef = customerRef,
    status = OrderStatus.valueOf(status),
    total = Price(totalAmount, currency),
    items = items.map { OrderItem(it.eventSeatId, it.price) },
    createdAt = createdAt,
)
```

`app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/JpaEventDao.kt`

```kotlin
package com.pdl.ticketdrop.dao

import com.pdl.ticketdrop.core.dao.EventDao
import com.pdl.ticketdrop.core.domain.Event
import com.pdl.ticketdrop.dao.repository.EventJpaRepository
import org.springframework.data.domain.Sort
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Repository

@Repository
class JpaEventDao(private val repository: EventJpaRepository) : EventDao {

    override fun findAll(): List<Event> = repository.findAll(Sort.by("startsAt")).map { it.toDomain() }

    override fun findById(id: Long): Event? = repository.findByIdOrNull(id)?.toDomain()
}
```

`app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/JpaEventSeatDao.kt`

```kotlin
package com.pdl.ticketdrop.dao

import com.pdl.ticketdrop.core.dao.EventSeatDao
import com.pdl.ticketdrop.core.dao.SeatHold
import com.pdl.ticketdrop.core.domain.EventSeat
import com.pdl.ticketdrop.dao.repository.EventSeatJpaRepository
import org.springframework.stereotype.Repository

@Repository
class JpaEventSeatDao(private val repository: EventSeatJpaRepository) : EventSeatDao {

    override fun findByEvent(eventId: Long): List<EventSeat> =
        repository.findByEventWithSeat(eventId).map { it.toDomain() }

    override fun findByIds(eventId: Long, ids: Collection<Long>): List<EventSeat> =
        if (ids.isEmpty()) emptyList()
        else repository.findByEventAndIdsWithSeat(eventId, ids).map { it.toDomain() }

    override fun tryHold(eventId: Long, eventSeatId: Long, hold: SeatHold): Boolean =
        repository.holdIfFree(eventId, eventSeatId, hold.orderId, hold.customerRef, hold.expiresAt) == 1
}
```

`app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/JpaEventPriceDao.kt`

```kotlin
package com.pdl.ticketdrop.dao

import com.pdl.ticketdrop.core.dao.EventPriceDao
import com.pdl.ticketdrop.core.domain.Price
import com.pdl.ticketdrop.dao.repository.EventPriceJpaRepository
import org.springframework.stereotype.Repository

@Repository
class JpaEventPriceDao(private val repository: EventPriceJpaRepository) : EventPriceDao {

    override fun findByEvent(eventId: Long): Map<String, Price> =
        repository.findByEventId(eventId).associate { it.priceTier to Price(it.amount, it.currency) }
}
```

`app/dao/src/main/kotlin/com/pdl/ticketdrop/dao/JpaOrderDao.kt`

```kotlin
package com.pdl.ticketdrop.dao

import com.pdl.ticketdrop.core.dao.OrderDao
import com.pdl.ticketdrop.core.domain.NewOrder
import com.pdl.ticketdrop.core.domain.Order
import com.pdl.ticketdrop.core.domain.OrderStatus
import com.pdl.ticketdrop.dao.repository.CustomerOrderJpaRepository
import com.pdl.ticketdrop.entities.CustomerOrderEntity
import com.pdl.ticketdrop.entities.OrderItemEntity
import org.springframework.stereotype.Repository
import java.time.Instant

@Repository
class JpaOrderDao(private val repository: CustomerOrderJpaRepository) : OrderDao {

    override fun create(order: NewOrder, createdAt: Instant): Long {
        val entity = CustomerOrderEntity(
            eventId = order.eventId,
            customerRef = order.customerRef,
            status = OrderStatus.PENDING_PAYMENT.name,
            totalAmount = order.total.amount,
            currency = order.total.currency,
            createdAt = createdAt,
            updatedAt = createdAt,
            items = order.items.map { OrderItemEntity(eventSeatId = it.eventSeatId, price = it.price) }.toMutableList(),
        )
        return repository.save(entity).id!!
    }

    override fun findById(id: Long): Order? = repository.findWithItemsById(id)?.toDomain()
}
```

- [ ] **Step 7: Run test to verify it passes**

Run: `mvn -q -pl app/dao -am test -Dtest=JpaDaoTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: `Tests run: 4, Failures: 0`. Liquibase log shows changesets applied; Hibernate `validate` passes.

- [ ] **Step 8: Commit**

```bash
git add app
git commit -m "feat(dao): add jpa dao implementations with atomic seat hold"
```

---

### Task 6: Service module (transaction boundary)

**Files:**
- Create: `app/service/pom.xml`
- Modify: `app/pom.xml` (add `service` module)
- Create: `app/service/src/main/kotlin/com/pdl/ticketdrop/service/EventService.kt`
- Create: `app/service/src/main/kotlin/com/pdl/ticketdrop/service/ReservationService.kt`
- Create: `app/service/src/main/kotlin/com/pdl/ticketdrop/service/OrderService.kt`
- Test: `app/service/src/test/kotlin/com/pdl/ticketdrop/service/ServicesTest.kt`

**Interfaces:**
- Consumes: use cases from Task 3.
- Produces (`@Service`, package `com.pdl.ticketdrop.service`):
  - `EventService(listEvents: ListEventsUseCase, getEvent: GetEventUseCase, getEventSeats: GetEventSeatsUseCase)` — `listEvents(): List<Event>`, `getEvent(eventId: Long): Event`, `seats(eventId: Long): List<EventSeat>` (all `@Transactional(readOnly = true)`)
  - `ReservationService(reserveSeats: ReserveSeatsUseCase)` — `reserve(command: ReserveSeatsCommand): Reservation` (`@Transactional`, rolls back on any `RuntimeException`)
  - `OrderService(getOrder: GetOrderUseCase)` — `get(orderId: Long): Order` (`@Transactional(readOnly = true)`)

Rollback behaviour is verified end-to-end in Task 8 (real transactions). This task's test checks delegation with the fakes.

- [ ] **Step 1: Create `app/service/pom.xml` and register module**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.pdl.ticketdrop.app</groupId>
        <artifactId>app</artifactId>
        <version>${revision}</version>
    </parent>

    <artifactId>service</artifactId>

    <dependencies>
        <dependency>
            <groupId>com.pdl.ticketdrop.app</groupId>
            <artifactId>usecase</artifactId>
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

`app/pom.xml` modules:

```xml
    <modules>
        <module>core</module>
        <module>app-test</module>
        <module>usecase</module>
        <module>dao</module>
        <module>service</module>
    </modules>
```

- [ ] **Step 2: Write the failing test**

`app/service/src/test/kotlin/com/pdl/ticketdrop/service/ServicesTest.kt`

```kotlin
package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.apptest.FakeEventDao
import com.pdl.ticketdrop.apptest.FakeEventPriceDao
import com.pdl.ticketdrop.apptest.FakeEventSeatDao
import com.pdl.ticketdrop.apptest.FakeOrderDao
import com.pdl.ticketdrop.core.domain.Event
import com.pdl.ticketdrop.core.domain.EventSeat
import com.pdl.ticketdrop.core.domain.EventStatus
import com.pdl.ticketdrop.core.domain.OrderStatus
import com.pdl.ticketdrop.core.domain.Price
import com.pdl.ticketdrop.core.domain.SeatStatus
import com.pdl.ticketdrop.usecase.event.GetEventSeatsUseCase
import com.pdl.ticketdrop.usecase.event.GetEventUseCase
import com.pdl.ticketdrop.usecase.event.ListEventsUseCase
import com.pdl.ticketdrop.usecase.order.GetOrderUseCase
import com.pdl.ticketdrop.usecase.reservation.ReserveSeatsCommand
import com.pdl.ticketdrop.usecase.reservation.ReserveSeatsUseCase
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

class ServicesTest {

    private val now = Instant.parse("2026-11-01T10:00:00Z")
    private val eventDao = FakeEventDao(Event(1, 1, "Launch Night", now, now, EventStatus.ON_SALE))
    private val seatDao = FakeEventSeatDao(EventSeat(1, 1, "VIP", "A", 1, "VIP", SeatStatus.FREE))
    private val orderDao = FakeOrderDao()
    private val getEvent = GetEventUseCase(eventDao)

    private val eventService = EventService(ListEventsUseCase(eventDao), getEvent, GetEventSeatsUseCase(getEvent, seatDao))
    private val reservationService = ReservationService(
        ReserveSeatsUseCase(
            eventDao, seatDao,
            FakeEventPriceDao(mapOf(1L to mapOf("VIP" to Price(BigDecimal("150.00"), "JOD")))),
            orderDao, Clock.fixed(now, ZoneOffset.UTC), Duration.ofMinutes(5),
        ),
    )
    private val orderService = OrderService(GetOrderUseCase(orderDao))

    @Test
    fun `event service exposes events and seats`() {
        assertThat(eventService.listEvents()).hasSize(1)
        assertThat(eventService.getEvent(1).name).isEqualTo("Launch Night")
        assertThat(eventService.seats(1)).hasSize(1)
    }

    @Test
    fun `reservation then order lookup`() {
        val reservation = reservationService.reserve(ReserveSeatsCommand(1, listOf(1), "alice"))

        assertThat(orderService.get(reservation.orderId).status).isEqualTo(OrderStatus.PENDING_PAYMENT)
    }
}
```

- [ ] **Step 3: Run test to verify it fails**

Run: `mvn -q -pl app/service -am test -Dtest=ServicesTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: compilation FAIL, `Unresolved reference 'EventService'`.

- [ ] **Step 4: Implement services**

`app/service/src/main/kotlin/com/pdl/ticketdrop/service/EventService.kt`

```kotlin
package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.core.domain.Event
import com.pdl.ticketdrop.core.domain.EventSeat
import com.pdl.ticketdrop.usecase.event.GetEventSeatsUseCase
import com.pdl.ticketdrop.usecase.event.GetEventUseCase
import com.pdl.ticketdrop.usecase.event.ListEventsUseCase
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class EventService(
    private val listEvents: ListEventsUseCase,
    private val getEvent: GetEventUseCase,
    private val getEventSeats: GetEventSeatsUseCase,
) {

    @Transactional(readOnly = true)
    fun listEvents(): List<Event> = listEvents.execute()

    @Transactional(readOnly = true)
    fun getEvent(eventId: Long): Event = getEvent.execute(eventId)

    @Transactional(readOnly = true)
    fun seats(eventId: Long): List<EventSeat> = getEventSeats.execute(eventId)
}
```

`app/service/src/main/kotlin/com/pdl/ticketdrop/service/ReservationService.kt`

```kotlin
package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.usecase.reservation.ReserveSeatsCommand
import com.pdl.ticketdrop.usecase.reservation.Reservation
import com.pdl.ticketdrop.usecase.reservation.ReserveSeatsUseCase
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ReservationService(private val reserveSeats: ReserveSeatsUseCase) {

    /** Any failure (e.g. SeatUnavailableException) rolls back the order and partial holds. */
    @Transactional
    fun reserve(command: ReserveSeatsCommand): Reservation = reserveSeats.execute(command)
}
```

`app/service/src/main/kotlin/com/pdl/ticketdrop/service/OrderService.kt`

```kotlin
package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.core.domain.Order
import com.pdl.ticketdrop.usecase.order.GetOrderUseCase
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class OrderService(private val getOrder: GetOrderUseCase) {

    @Transactional(readOnly = true)
    fun get(orderId: Long): Order = getOrder.execute(orderId)
}
```

- [ ] **Step 5: Run test to verify it passes**

Run: `mvn -q -pl app/service -am test -Dtest=ServicesTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: `Tests run: 2, Failures: 0`.

- [ ] **Step 6: Commit**

```bash
git add app
git commit -m "feat(service): add transactional services over use cases"
```

---

### Task 7: Controller module (REST API + error mapping)

**Files:**
- Create: `app/controller/pom.xml`
- Modify: `app/pom.xml` (add `controller` module)
- Create: `app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/dto/EventDtos.kt`
- Create: `app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/dto/ReservationDtos.kt`
- Create: `app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/dto/OrderDtos.kt`
- Create: `app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/EventController.kt`
- Create: `app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/OrderController.kt`
- Create: `app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/ApiExceptionHandler.kt`
- Test: `app/controller/src/test/kotlin/com/pdl/ticketdrop/controller/EventControllerTest.kt`
- Test: `app/controller/src/test/kotlin/com/pdl/ticketdrop/controller/OrderControllerTest.kt`

**Interfaces:**
- Consumes: services from Task 6.
- Produces REST API:
  - `GET /events` → `200 [EventResponse]`
  - `GET /events/{eventId}` → `200 EventResponse` | `404`
  - `GET /events/{eventId}/seats` → `200 [SeatResponse]` | `404`
  - `POST /events/{eventId}/reservations` body `{"seatIds":[Long],"customerRef":String}` → `201 ReservationResponse` | `400` | `404` | `409`
  - `GET /orders/{orderId}` → `200 OrderResponse` | `404`
  - Errors are RFC 7807 `ProblemDetail`; `409` for seat conflicts includes property `seatIds`.
- DTO JSON fields:
  - `EventResponse { id, name, startsAt, saleOpensAt, status }`
  - `SeatResponse { id, section, row, number, priceTier, status }`
  - `ReservationResponse { orderId, expiresAt, totalAmount, currency }`
  - `OrderResponse { id, eventId, customerRef, status, totalAmount, currency, seatIds, createdAt }`

- [ ] **Step 1: Create `app/controller/pom.xml` and register module**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.pdl.ticketdrop.app</groupId>
        <artifactId>app</artifactId>
        <version>${revision}</version>
    </parent>

    <artifactId>controller</artifactId>

    <dependencies>
        <dependency>
            <groupId>com.pdl.ticketdrop.app</groupId>
            <artifactId>service</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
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
        </plugins>
    </build>
</project>
```

`app/pom.xml` modules:

```xml
    <modules>
        <module>core</module>
        <module>app-test</module>
        <module>usecase</module>
        <module>dao</module>
        <module>service</module>
        <module>controller</module>
    </modules>
```

- [ ] **Step 2: Write the failing controller tests**

`app/controller/src/test/kotlin/com/pdl/ticketdrop/controller/EventControllerTest.kt`

```kotlin
package com.pdl.ticketdrop.controller

import com.pdl.ticketdrop.core.domain.Event
import com.pdl.ticketdrop.core.domain.EventSeat
import com.pdl.ticketdrop.core.domain.EventStatus
import com.pdl.ticketdrop.core.domain.Price
import com.pdl.ticketdrop.core.domain.SeatStatus
import com.pdl.ticketdrop.core.exception.NotFoundException
import com.pdl.ticketdrop.core.exception.SaleNotOpenException
import com.pdl.ticketdrop.core.exception.SeatUnavailableException
import com.pdl.ticketdrop.core.exception.ValidationException
import com.pdl.ticketdrop.service.EventService
import com.pdl.ticketdrop.service.ReservationService
import com.pdl.ticketdrop.usecase.reservation.ReserveSeatsCommand
import com.pdl.ticketdrop.usecase.reservation.Reservation
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import java.math.BigDecimal
import java.time.Instant

class EventControllerTest {

    private val eventService = mockk<EventService>()
    private val reservationService = mockk<ReservationService>()
    private val mockMvc = MockMvcBuilders
        .standaloneSetup(EventController(eventService, reservationService))
        .setControllerAdvice(ApiExceptionHandler())
        .build()

    private val t = Instant.parse("2026-11-01T10:00:00Z")

    @Test
    fun `lists events`() {
        every { eventService.listEvents() } returns listOf(Event(1, 1, "Launch Night", t, t, EventStatus.ON_SALE))

        mockMvc.get("/events").andExpect {
            status { isOk() }
            jsonPath("$[0].id") { value(1) }
            jsonPath("$[0].name") { value("Launch Night") }
            jsonPath("$[0].status") { value("ON_SALE") }
            jsonPath("$[0].startsAt") { value("2026-11-01T10:00:00Z") }
        }
    }

    @Test
    fun `returns 404 for unknown event`() {
        every { eventService.getEvent(9) } throws NotFoundException("Event 9 not found")

        mockMvc.get("/events/9").andExpect {
            status { isNotFound() }
            jsonPath("$.detail") { value("Event 9 not found") }
        }
    }

    @Test
    fun `lists seats`() {
        every { eventService.seats(1) } returns listOf(EventSeat(7, 1, "VIP", "A", 3, "VIP", SeatStatus.HELD))

        mockMvc.get("/events/1/seats").andExpect {
            status { isOk() }
            jsonPath("$[0].id") { value(7) }
            jsonPath("$[0].section") { value("VIP") }
            jsonPath("$[0].row") { value("A") }
            jsonPath("$[0].number") { value(3) }
            jsonPath("$[0].priceTier") { value("VIP") }
            jsonPath("$[0].status") { value("HELD") }
        }
    }

    @Test
    fun `reserves seats with 201`() {
        every { reservationService.reserve(ReserveSeatsCommand(1, listOf(7, 8), "alice")) } returns
            Reservation(42, t, Price(BigDecimal("300.00"), "JOD"))

        mockMvc.post("/events/1/reservations") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"seatIds":[7,8],"customerRef":"alice"}"""
        }.andExpect {
            status { isCreated() }
            jsonPath("$.orderId") { value(42) }
            jsonPath("$.totalAmount") { value(300.00) }
            jsonPath("$.currency") { value("JOD") }
            jsonPath("$.expiresAt") { value("2026-11-01T10:00:00Z") }
        }
    }

    @Test
    fun `maps seat conflict to 409 with seat ids`() {
        every { reservationService.reserve(any()) } throws SeatUnavailableException(listOf(8))

        mockMvc.post("/events/1/reservations") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"seatIds":[7,8],"customerRef":"alice"}"""
        }.andExpect {
            status { isConflict() }
            jsonPath("$.seatIds[0]") { value(8) }
        }
    }

    @Test
    fun `maps closed sale to 409 and validation to 400`() {
        every { reservationService.reserve(ReserveSeatsCommand(2, listOf(1), "alice")) } throws SaleNotOpenException(2)
        every { reservationService.reserve(ReserveSeatsCommand(1, emptyList(), "alice")) } throws
            ValidationException("at least one seat is required")

        mockMvc.post("/events/2/reservations") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"seatIds":[1],"customerRef":"alice"}"""
        }.andExpect { status { isConflict() } }

        mockMvc.post("/events/1/reservations") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"customerRef":"alice"}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.detail") { value("at least one seat is required") }
        }
    }
}
```

`app/controller/src/test/kotlin/com/pdl/ticketdrop/controller/OrderControllerTest.kt`

```kotlin
package com.pdl.ticketdrop.controller

import com.pdl.ticketdrop.core.domain.Order
import com.pdl.ticketdrop.core.domain.OrderItem
import com.pdl.ticketdrop.core.domain.OrderStatus
import com.pdl.ticketdrop.core.domain.Price
import com.pdl.ticketdrop.service.OrderService
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import java.math.BigDecimal
import java.time.Instant

class OrderControllerTest {

    private val orderService = mockk<OrderService>()
    private val mockMvc = MockMvcBuilders
        .standaloneSetup(OrderController(orderService))
        .setControllerAdvice(ApiExceptionHandler())
        .build()

    @Test
    fun `returns order with seat ids`() {
        every { orderService.get(42) } returns Order(
            id = 42,
            eventId = 1,
            customerRef = "alice",
            status = OrderStatus.PENDING_PAYMENT,
            total = Price(BigDecimal("150.00"), "JOD"),
            items = listOf(OrderItem(7, BigDecimal("150.00"))),
            createdAt = Instant.parse("2026-11-01T10:00:00Z"),
        )

        mockMvc.get("/orders/42").andExpect {
            status { isOk() }
            jsonPath("$.id") { value(42) }
            jsonPath("$.status") { value("PENDING_PAYMENT") }
            jsonPath("$.seatIds[0]") { value(7) }
            jsonPath("$.currency") { value("JOD") }
        }
    }
}
```

- [ ] **Step 3: Run tests to verify they fail**

Run: `mvn -q -pl app/controller -am test -Dtest='*ControllerTest' -Dsurefire.failIfNoSpecifiedTests=false`
Expected: compilation FAIL, `Unresolved reference 'EventController'`.

- [ ] **Step 4: Create DTOs**

`app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/dto/EventDtos.kt`

```kotlin
package com.pdl.ticketdrop.controller.dto

import com.pdl.ticketdrop.core.domain.Event
import com.pdl.ticketdrop.core.domain.EventSeat
import java.time.Instant

data class EventResponse(
    val id: Long,
    val name: String,
    val startsAt: Instant,
    val saleOpensAt: Instant,
    val status: String,
) {
    companion object {
        fun from(event: Event) = EventResponse(event.id, event.name, event.startsAt, event.saleOpensAt, event.status.name)
    }
}

data class SeatResponse(
    val id: Long,
    val section: String,
    val row: String,
    val number: Int,
    val priceTier: String,
    val status: String,
) {
    companion object {
        fun from(seat: EventSeat) =
            SeatResponse(seat.id, seat.section, seat.rowLabel, seat.seatNumber, seat.priceTier, seat.status.name)
    }
}
```

`app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/dto/ReservationDtos.kt`

```kotlin
package com.pdl.ticketdrop.controller.dto

import com.pdl.ticketdrop.usecase.reservation.ReserveSeatsCommand
import com.pdl.ticketdrop.usecase.reservation.Reservation
import java.math.BigDecimal
import java.time.Instant

data class ReserveSeatsRequest(
    val seatIds: List<Long> = emptyList(),
    val customerRef: String = "",
) {
    fun toCommand(eventId: Long) = ReserveSeatsCommand(eventId, seatIds, customerRef)
}

data class ReservationResponse(
    val orderId: Long,
    val expiresAt: Instant,
    val totalAmount: BigDecimal,
    val currency: String,
) {
    companion object {
        fun from(reservation: Reservation) = ReservationResponse(
            reservation.orderId,
            reservation.expiresAt,
            reservation.total.amount,
            reservation.total.currency,
        )
    }
}
```

`app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/dto/OrderDtos.kt`

```kotlin
package com.pdl.ticketdrop.controller.dto

import com.pdl.ticketdrop.core.domain.Order
import java.math.BigDecimal
import java.time.Instant

data class OrderResponse(
    val id: Long,
    val eventId: Long,
    val customerRef: String,
    val status: String,
    val totalAmount: BigDecimal,
    val currency: String,
    val seatIds: List<Long>,
    val createdAt: Instant,
) {
    companion object {
        fun from(order: Order) = OrderResponse(
            id = order.id,
            eventId = order.eventId,
            customerRef = order.customerRef,
            status = order.status.name,
            totalAmount = order.total.amount,
            currency = order.total.currency,
            seatIds = order.items.map { it.eventSeatId },
            createdAt = order.createdAt,
        )
    }
}
```

- [ ] **Step 5: Create controllers and exception handler**

`app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/EventController.kt`

```kotlin
package com.pdl.ticketdrop.controller

import com.pdl.ticketdrop.controller.dto.EventResponse
import com.pdl.ticketdrop.controller.dto.ReservationResponse
import com.pdl.ticketdrop.controller.dto.ReserveSeatsRequest
import com.pdl.ticketdrop.controller.dto.SeatResponse
import com.pdl.ticketdrop.service.EventService
import com.pdl.ticketdrop.service.ReservationService
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/events")
class EventController(
    private val eventService: EventService,
    private val reservationService: ReservationService,
) {

    @GetMapping
    fun list(): List<EventResponse> = eventService.listEvents().map(EventResponse::from)

    @GetMapping("/{eventId}")
    fun get(@PathVariable eventId: Long): EventResponse = EventResponse.from(eventService.getEvent(eventId))

    @GetMapping("/{eventId}/seats")
    fun seats(@PathVariable eventId: Long): List<SeatResponse> = eventService.seats(eventId).map(SeatResponse::from)

    @PostMapping("/{eventId}/reservations")
    @ResponseStatus(HttpStatus.CREATED)
    fun reserve(@PathVariable eventId: Long, @RequestBody request: ReserveSeatsRequest): ReservationResponse =
        ReservationResponse.from(reservationService.reserve(request.toCommand(eventId)))
}
```

`app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/OrderController.kt`

```kotlin
package com.pdl.ticketdrop.controller

import com.pdl.ticketdrop.controller.dto.OrderResponse
import com.pdl.ticketdrop.service.OrderService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/orders")
class OrderController(private val orderService: OrderService) {

    @GetMapping("/{orderId}")
    fun get(@PathVariable orderId: Long): OrderResponse = OrderResponse.from(orderService.get(orderId))
}
```

`app/controller/src/main/kotlin/com/pdl/ticketdrop/controller/ApiExceptionHandler.kt`

```kotlin
package com.pdl.ticketdrop.controller

import com.pdl.ticketdrop.core.exception.NotFoundException
import com.pdl.ticketdrop.core.exception.SaleNotOpenException
import com.pdl.ticketdrop.core.exception.SeatUnavailableException
import com.pdl.ticketdrop.core.exception.ValidationException
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class ApiExceptionHandler {

    @ExceptionHandler(ValidationException::class)
    fun validation(e: ValidationException) = problem(HttpStatus.BAD_REQUEST, e)

    @ExceptionHandler(NotFoundException::class)
    fun notFound(e: NotFoundException) = problem(HttpStatus.NOT_FOUND, e)

    @ExceptionHandler(SaleNotOpenException::class)
    fun saleNotOpen(e: SaleNotOpenException) = problem(HttpStatus.CONFLICT, e)

    @ExceptionHandler(SeatUnavailableException::class)
    fun seatUnavailable(e: SeatUnavailableException): ResponseEntity<ProblemDetail> =
        problem(HttpStatus.CONFLICT, e).also { it.body!!.setProperty("seatIds", e.eventSeatIds) }

    private fun problem(status: HttpStatus, e: RuntimeException): ResponseEntity<ProblemDetail> =
        ResponseEntity.status(status).body(ProblemDetail.forStatusAndDetail(status, e.message ?: status.reasonPhrase))
}
```

- [ ] **Step 6: Run tests to verify they pass**

Run: `mvn -q -pl app/controller -am test -Dtest='*ControllerTest' -Dsurefire.failIfNoSpecifiedTests=false`
Expected: `Tests run: 7, Failures: 0` (6 event + 1 order).

- [ ] **Step 7: Commit**

```bash
git add app
git commit -m "feat(controller): add events, reservations and orders rest api"
```

---

### Task 8: Launcher (wiring, config, end-to-end + concurrency test)

**Files:**
- Create: `app/launcher/pom.xml`
- Modify: `app/pom.xml` (add `launcher` module)
- Create: `app/launcher/src/main/kotlin/com/pdl/ticketdrop/launcher/TicketDropApplication.kt`
- Create: `app/launcher/src/main/kotlin/com/pdl/ticketdrop/launcher/UseCaseConfig.kt`
- Create: `app/launcher/src/main/resources/application.yml`
- Test: `app/launcher/src/test/kotlin/com/pdl/ticketdrop/launcher/PostgresTestConfig.kt`
- Test: `app/launcher/src/test/kotlin/com/pdl/ticketdrop/launcher/ReservationFlowTest.kt`

**Interfaces:**
- Consumes: all previous tasks.
- Produces: runnable `app/launcher/target/launcher-1.0-SNAPSHOT.jar` on port 8090; config key `ticketdrop.hold-ttl` (ISO-8601 duration, default `PT5M`); env vars `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `SERVER_PORT`.

- [ ] **Step 1: Create `app/launcher/pom.xml` and register module**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.pdl.ticketdrop.app</groupId>
        <artifactId>app</artifactId>
        <version>${revision}</version>
    </parent>

    <artifactId>launcher</artifactId>

    <dependencies>
        <dependency>
            <groupId>com.pdl.ticketdrop.app</groupId>
            <artifactId>controller</artifactId>
        </dependency>
        <dependency>
            <groupId>com.pdl.ticketdrop.app</groupId>
            <artifactId>dao</artifactId>
        </dependency>

        <dependency>
            <groupId>com.pdl.ticketdrop</groupId>
            <artifactId>liquibase</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.liquibase</groupId>
            <artifactId>liquibase-core</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-testcontainers</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.testcontainers</groupId>
            <artifactId>postgresql</artifactId>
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

`app/pom.xml` modules:

```xml
    <modules>
        <module>core</module>
        <module>app-test</module>
        <module>usecase</module>
        <module>dao</module>
        <module>service</module>
        <module>controller</module>
        <module>launcher</module>
    </modules>
```

- [ ] **Step 2: Write the failing end-to-end test**

`app/launcher/src/test/kotlin/com/pdl/ticketdrop/launcher/PostgresTestConfig.kt`

```kotlin
package com.pdl.ticketdrop.launcher

import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Bean
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName

@TestConfiguration(proxyBeanMethods = false)
class PostgresTestConfig {

    @Bean
    @ServiceConnection
    fun postgres(): PostgreSQLContainer<*> = PostgreSQLContainer<Nothing>(DockerImageName.parse("postgres:16-alpine"))
}
```

`app/launcher/src/test/kotlin/com/pdl/ticketdrop/launcher/ReservationFlowTest.kt`

```kotlin
package com.pdl.ticketdrop.launcher

import com.pdl.ticketdrop.core.exception.SeatUnavailableException
import com.pdl.ticketdrop.service.EventService
import com.pdl.ticketdrop.service.ReservationService
import com.pdl.ticketdrop.usecase.reservation.ReserveSeatsCommand
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.client.TestRestTemplate
import org.springframework.context.annotation.Import
import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.JdbcTemplate
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = [
        "spring.liquibase.enabled=true",
        "spring.liquibase.change-log=classpath:db/changelog/db.changelog-master.yaml",
        "spring.liquibase.contexts=dev",
    ],
)
@Import(PostgresTestConfig::class)
class ReservationFlowTest(
    @Autowired private val rest: TestRestTemplate,
    @Autowired private val reservationService: ReservationService,
    @Autowired private val eventService: EventService,
    @Autowired private val jdbc: JdbcTemplate,
) {

    @Test
    fun `reserve then read the pending order over http`() {
        val reserve = rest.postForEntity(
            "/events/1/reservations",
            mapOf("seatIds" to listOf(10, 11), "customerRef" to "alice"),
            Map::class.java,
        )
        assertThat(reserve.statusCode).isEqualTo(HttpStatus.CREATED)
        val orderId = (reserve.body!!["orderId"] as Number).toLong()

        val order = rest.getForEntity("/orders/$orderId", Map::class.java)
        assertThat(order.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(order.body!!["status"]).isEqualTo("PENDING_PAYMENT")
        assertThat((order.body!!["totalAmount"] as Number).toDouble()).isEqualTo(300.0)

        val seats = eventService.seats(1).associateBy { it.id }
        assertThat(seats.getValue(10).status.name).isEqualTo("HELD")
    }

    @Test
    fun `reserving a taken seat returns 409 and leaves no orphan order`() {
        rest.postForEntity("/events/1/reservations", mapOf("seatIds" to listOf(20), "customerRef" to "alice"), Map::class.java)
        val ordersBefore = jdbc.queryForObject("select count(*) from customer_order", Long::class.java)

        val conflict = rest.postForEntity(
            "/events/1/reservations",
            mapOf("seatIds" to listOf(21, 20), "customerRef" to "bob"),
            Map::class.java,
        )

        assertThat(conflict.statusCode).isEqualTo(HttpStatus.CONFLICT)
        assertThat(conflict.body!!["seatIds"]).isEqualTo(listOf(20))
        assertThat(jdbc.queryForObject("select count(*) from customer_order", Long::class.java)).isEqualTo(ordersBefore)
        assertThat(jdbc.queryForObject("select status from event_seat where id = 21", String::class.java)).isEqualTo("FREE")
    }

    @Test
    fun `only one of 50 concurrent reservations for the same seat wins`() {
        val seatId = 30L
        val start = CountDownLatch(1)
        val pool = Executors.newFixedThreadPool(50)
        val results = (1..50).map { n ->
            pool.submit(Callable {
                start.await()
                try {
                    reservationService.reserve(ReserveSeatsCommand(1, listOf(seatId), "user-$n"))
                    true
                } catch (e: SeatUnavailableException) {
                    false
                }
            })
        }
        start.countDown()
        val wins = results.count { it.get() }
        pool.shutdown()

        assertThat(wins).isEqualTo(1)
        assertThat(
            jdbc.queryForObject("select count(*) from order_item where event_seat_id = ?", Long::class.java, seatId),
        ).isEqualTo(1)
    }

    @Test
    fun `lists seeded event and its seats over http`() {
        val events = rest.getForEntity("/events", List::class.java)
        assertThat(events.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(events.body).isNotEmpty

        val seats = rest.getForEntity("/events/1/seats", List::class.java)
        assertThat(seats.body).hasSize(400)

        assertThat(rest.getForEntity("/events/999", Map::class.java).statusCode).isEqualTo(HttpStatus.NOT_FOUND)
    }
}
```

- [ ] **Step 3: Run test to verify it fails**

Run: `mvn -q -pl app/launcher -am test -Dtest=ReservationFlowTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: FAIL — `Unable to find a @SpringBootConfiguration` (no application class yet).

- [ ] **Step 4: Create application, wiring and config**

`app/launcher/src/main/kotlin/com/pdl/ticketdrop/launcher/TicketDropApplication.kt`

```kotlin
package com.pdl.ticketdrop.launcher

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.autoconfigure.domain.EntityScan
import org.springframework.boot.runApplication
import org.springframework.data.jpa.repository.config.EnableJpaRepositories

@SpringBootApplication(
    scanBasePackages = [
        "com.pdl.ticketdrop.launcher",
        "com.pdl.ticketdrop.controller",
        "com.pdl.ticketdrop.service",
        "com.pdl.ticketdrop.dao",
    ],
)
@EnableJpaRepositories("com.pdl.ticketdrop.dao.repository")
@EntityScan("com.pdl.ticketdrop.entities")
class TicketDropApplication

fun main(args: Array<String>) {
    runApplication<TicketDropApplication>(*args)
}
```

`app/launcher/src/main/kotlin/com/pdl/ticketdrop/launcher/UseCaseConfig.kt`

```kotlin
package com.pdl.ticketdrop.launcher

import com.pdl.ticketdrop.core.dao.EventDao
import com.pdl.ticketdrop.core.dao.EventPriceDao
import com.pdl.ticketdrop.core.dao.EventSeatDao
import com.pdl.ticketdrop.core.dao.OrderDao
import com.pdl.ticketdrop.usecase.event.GetEventSeatsUseCase
import com.pdl.ticketdrop.usecase.event.GetEventUseCase
import com.pdl.ticketdrop.usecase.event.ListEventsUseCase
import com.pdl.ticketdrop.usecase.order.GetOrderUseCase
import com.pdl.ticketdrop.usecase.reservation.ReserveSeatsUseCase
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock
import java.time.Duration

@Configuration
class UseCaseConfig {

    @Bean
    fun clock(): Clock = Clock.systemUTC()

    @Bean
    fun listEventsUseCase(eventDao: EventDao) = ListEventsUseCase(eventDao)

    @Bean
    fun getEventUseCase(eventDao: EventDao) = GetEventUseCase(eventDao)

    @Bean
    fun getEventSeatsUseCase(getEventUseCase: GetEventUseCase, eventSeatDao: EventSeatDao) =
        GetEventSeatsUseCase(getEventUseCase, eventSeatDao)

    @Bean
    fun getOrderUseCase(orderDao: OrderDao) = GetOrderUseCase(orderDao)

    @Bean
    fun reserveSeatsUseCase(
        eventDao: EventDao,
        eventSeatDao: EventSeatDao,
        eventPriceDao: EventPriceDao,
        orderDao: OrderDao,
        clock: Clock,
        @Value("\${ticketdrop.hold-ttl:PT5M}") holdTtl: Duration,
    ) = ReserveSeatsUseCase(eventDao, eventSeatDao, eventPriceDao, orderDao, clock, holdTtl)
}
```

`app/launcher/src/main/resources/application.yml`

```yaml
server:
  port: ${SERVER_PORT:8090}

spring:
  application:
    name: ticket-drop
  datasource:
    url: ${DB_URL:jdbc:postgresql://localhost:5433/ticketdrop}
    username: ${DB_USERNAME:ticketdrop}
    password: ${DB_PASSWORD:ticketdrop}
    hikari:
      maximum-pool-size: 20
  jpa:
    open-in-view: false
    hibernate:
      ddl-auto: validate
  liquibase:
    enabled: false

ticketdrop:
  hold-ttl: PT5M
```

- [ ] **Step 5: Run test to verify it passes**

Run: `mvn -q -pl app/launcher -am test -Dtest=ReservationFlowTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: `Tests run: 4, Failures: 0`.

- [ ] **Step 6: Run the full build**

Run: `mvn -q clean install`
Expected: BUILD SUCCESS, all modules' tests green.

- [ ] **Step 7: Commit**

```bash
git add app
git commit -m "feat(launcher): wire spring boot app with end-to-end reservation tests"
```

---

### Task 9: Run locally, README, push

**Files:**
- Modify: `README.md` (replace GitLab template)

- [ ] **Step 1: Manual run against docker-compose Postgres**

Postgres must already be migrated (Task 4 Step 9). Then:

```bash
java -jar app/launcher/target/launcher-1.0-SNAPSHOT.jar &
sleep 15
curl -s localhost:8090/events
curl -s -X POST localhost:8090/events/1/reservations -H 'Content-Type: application/json' \
     -d '{"seatIds":[100,101],"customerRef":"manual"}'
curl -s -o /dev/null -w '%{http_code}\n' -X POST localhost:8090/events/1/reservations \
     -H 'Content-Type: application/json' -d '{"seatIds":[100],"customerRef":"other"}'
kill %1
```

Expected: events JSON with `Launch Night`; reservation JSON with `orderId`, `totalAmount` 300.0; last command prints `409`.

- [ ] **Step 2: Replace `README.md`**

````markdown
# Ticket Drop Engine

Concert flash-sale backend: reserve seats under heavy load without overselling.
Learning POC for Apache Camel, Kotlin, Angular, refactoring, design patterns,
integration/performance testing and artifact distribution.

Design: [docs/superpowers/specs/2026-10-03-ticket-drop-design.md](docs/superpowers/specs/2026-10-03-ticket-drop-design.md)

## Modules

| Module | Role |
|---|---|
| `entities` | JPA entities |
| `liquibase` | schema migrations + one-shot migrator |
| `app/core` | domain, DAO SPI, ports |
| `app/usecase` | one class per business operation |
| `app/service` | transactional services over use cases |
| `app/controller` | REST API |
| `app/dao` | JPA implementations of the DAO SPI |
| `app/app-test` | in-memory fakes for unit tests |
| `app/launcher` | Spring Boot entry point (port 8090) |

Flow: `controller → service → usecase → core ← dao`.

## Run locally

```bash
mvn clean install
docker compose up -d postgres
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/ticketdrop \
SPRING_DATASOURCE_USERNAME=ticketdrop SPRING_DATASOURCE_PASSWORD=ticketdrop \
SPRING_LIQUIBASE_CONTEXTS=dev \
java -jar liquibase/target/liquibase-1.0-SNAPSHOT-exec.jar
java -jar app/launcher/target/launcher-1.0-SNAPSHOT.jar
```

## API

| Method | Path |
|---|---|
| GET | `/events`, `/events/{id}`, `/events/{id}/seats` |
| POST | `/events/{id}/reservations` `{"seatIds":[1,2],"customerRef":"alice"}` |
| GET | `/orders/{id}` |

Tests need Docker (Testcontainers).
````

- [ ] **Step 3: Commit and push**

```bash
git add README.md
git commit -m "docs: replace gitlab template readme"
git push origin master
```

Expected: push succeeds; `git status -sb` shows `## master...origin/master`.

---

## Self-Review Notes

- Spec coverage (Phase 1 scope): modules §3 (app + entities + liquibase), data model §4 (all tables incl. promo/integration_log), oversell guard §5, REST §7 public endpoints (`/events`, `/events/{id}`, `/events/{id}/seats`, reservations, `/orders/{id}`), concurrency test §9 scenario 6. Deferred by design: payment, SSE, admin endpoints, Camel (Phase 2), UI (Phase 3), integration-tests module / K6 / pricing / artifacts / CI (Phase 4).
- `SeatLockStrategy` (spec §5) is introduced in Phase 4 alongside the optional `@Version` comparison; Phase 1 keeps the single conditional-update implementation in `JpaEventSeatDao`.
