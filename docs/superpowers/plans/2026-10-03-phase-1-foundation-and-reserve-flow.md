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
README.md                                          replace placeholder README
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

## Tasks 1–7 — Completed (restructured)

Implemented, tested and committed locally, not pushed. The code in the repo is the source of truth; the original task text was replaced after the structure review.

| Task | Commit | Delivered | Tests |
|---|---|---|---|
| 1 Skeleton + core contracts | `0072119` | POMs, core `enums`, `dto/<feature>`, `dao`, `exception`, `validation` | build |
| 2 Fake DAOs | `263c5e0` | `app-test` `fakedao/{event,seat,eventprice,order}` | 3 |
| 3 Use cases | `53c72bd` | core `usecase/<feature>` + `request/`/`response/`; `XxxUseCaseImpl`; `ReserveSeatsValidator` + `validation/rules/*Rule` | 19 |
| 4 Schema | `7a79a3d` | `entities`, `liquibase`, `docker-compose.yml` | migrator: 400 seats |
| 5 DAO | `3b45623` | `dao/hibernate/<feature>/XxxHibernateDao` + `XxxEntityMapper`, `dao/hibernate/repository` | 5 |
| 6 Service | `9a869c2` | core `service` interfaces, `XxxServiceImpl` | 2 |
| 7 Controller | `d4b29b1` | `controller/<feature>` + `request/`/`response/`, `formatter/<feature>`, `controller/exception/GlobalExceptionHandler` | 8 |

**TODO before Task 8 runs:** Task 8 below still uses pre-restructure names. Update it to: `ReserveSeatsUseCaseReq` (not `ReserveSeatsCommand`), `eventService.getSeats` (not `seats`), `XxxUseCaseImpl` beans typed by their interfaces in `UseCaseConfig`, scan packages adding `com.pdl.ticketdrop.formatter`, `@EnableJpaRepositories("com.pdl.ticketdrop.dao.hibernate.repository")`, imports from `...enums`/`...exception`. Never push; pause for review after each task.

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
- Modify: `README.md` (replace placeholder README)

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
git commit -m "docs: replace placeholder readme"
git push origin master
```

Expected: push succeeds; `git status -sb` shows `## master...origin/master`.

---

## Self-Review Notes

- Spec coverage (Phase 1 scope): modules §3 (app + entities + liquibase), data model §4 (all tables incl. promo/integration_log), oversell guard §5, REST §7 public endpoints (`/events`, `/events/{id}`, `/events/{id}/seats`, reservations, `/orders/{id}`), concurrency test §9 scenario 6. Deferred by design: payment, SSE, admin endpoints, Camel (Phase 2), UI (Phase 3), integration-tests module / K6 / pricing / artifacts / CI (Phase 4).
- `SeatLockStrategy` (spec §5) is introduced in Phase 4 alongside the optional `@Version` comparison; Phase 1 keeps the single conditional-update implementation in `JpaEventSeatDao`.
