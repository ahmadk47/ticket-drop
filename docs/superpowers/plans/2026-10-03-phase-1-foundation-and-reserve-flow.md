# Phase 1 — Foundation and Reserve Flow Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A runnable Kotlin/Spring Boot backend with a Liquibase-managed PostgreSQL schema that lists events and seats, reserves seats without overselling, and returns order status over REST.

**Architecture:** Maven multi-module (root aggregator with `${revision}`), grouping parent `app/` (packaging pom). Strict flow `controller → service → usecase → core ← dao`. Package layout per spec §3. Use case implementations are plain Kotlin classes wired in `launcher`; service implementations are Spring `@Service` beans owning the transaction boundary. Oversell guard is an atomic conditional `UPDATE ... WHERE status = 'FREE'`.

**Tech Stack:** Kotlin 2.2.21, Java 17, Spring Boot 3.5.16, Spring Data JPA / Hibernate 6, PostgreSQL 16, Liquibase (formatted SQL), JUnit 5, AssertJ, MockK 1.14.2, Testcontainers, Maven 3.8+.

Spec: `docs/superpowers/specs/2026-10-03-ticket-drop-design.md`

Later phases get their own plans when they start: 2 Security (JWT + JKS, roles, CORS, `https` profile), 3 Integration (Camel, queues, dispatcher, multithreading, retry, SFTP), 4 Angular, 5 integration tests + K6 + pricing refactor + artifacts/CI. Roadmap: `docs/PROJECT_OVERVIEW.md`.

## Global Constraints

- Base package and groupId: `com.pdl.ticketdrop`; version `${revision}` = `1.0-SNAPSHOT`.
- All backend code is Kotlin; sources in `src/main/kotlin`, tests in `src/test/kotlin`.
- No model module. No auth in Phase 1: `customerRef` is client-supplied; Phase 2 replaces it with the logged-in user and updates `ReservationFlowTest` to log in first.
- Dependency rule: `controller → service → usecase → core ← dao`. `usecase` and `core` have no Spring dependency.
- Package layout follows spec §3 — one class per responsibility, one package per feature.
- Hold TTL: 5 minutes (`ticketdrop.hold-ttl: PT5M`). Max 6 seats per order.
- Backend port `8090` (8080 is taken locally). Local Postgres on host port `5433`.
- Schema changes only through Liquibase changesets; Hibernate `ddl-auto: validate`.
- Files under 900 lines. No `Co-Authored-By` trailer. Conventional commit prefixes (`feat|fix|docs|style|refactor|perf|test|chore|bug`).
- No company names, packages, emails or internal paths anywhere in the repo.
- **Never push without the user's go-ahead.** Commit locally, update `docs/PROJECT_OVERVIEW.md` in the same commit, pause for review after every task.
- Always build through the reactor (`mvn -pl <module> -am ...`); never rely on module jars in `~/.m2`.
- Run all Maven commands from the repo root.

## Structure Conventions

Package layout and naming: spec §3 "Package conventions". All packages are under `com.pdl.ticketdrop`.

---

## Tasks 1–7 — Completed

Implemented, tested and pushed to GitHub. The code in the repo is the source of truth.

| Task | Commit | Delivered | Tests |
|---|---|---|---|
| 1 Skeleton + core contracts | `5ebb71b` | POMs, core `enums`, `dto/<feature>`, `dao`, `exception`, `validation` | build |
| 2 Fake DAOs | `83afdf9` | `app-test` `fakedao/{event,seat,eventprice,order}` | 3 |
| 3 Use cases | `ed38e90` | core `usecase/*` contracts; `XxxUseCaseImpl`; `ReserveSeatsValidator` + rules `CustomerRefRequiredRule`, `SeatsNotEmptyRule`, `MaxSeatsPerOrderRule`, `NoDuplicateSeatsRule`, `EventOnSaleRule` | 19 |
| 4 Schema | `b8f4a35` | `entities`, `liquibase` (schema + `dev` seed), `docker-compose.yml` | migrator: 400 seats |
| 5 DAO | `7939c61` | `dao/hibernate/{event,seat,eventprice,order}` + `repository`; Testcontainers tests via `HibernateDaoTest` base | 5 |
| 6 Service | `e726426` | core `service` interfaces; `EventServiceImpl`, `ReservationServiceImpl`, `OrderServiceImpl` | 2 |
| 7 Controller | `4c2e587` | `controller/{event,order}`, `formatter/{event,order}`, `GlobalExceptionHandler`; `standaloneMockMvc` test helper | 8 |

### Contracts Task 8 relies on

- `ListEventsUseCase` → `ListEventsUseCaseImpl(eventDao)`
- `GetEventUseCase` → `GetEventUseCaseImpl(eventDao)`
- `GetEventSeatsUseCase` → `GetEventSeatsUseCaseImpl(getEventUseCase, eventSeatDao)`
- `ReserveSeatsUseCase.execute(ReserveSeatsUseCaseReq(eventId, eventSeatIds, customerRef)): ReserveSeatsUseCaseRes(orderId, expiresAt, total)` → `ReserveSeatsUseCaseImpl(eventDao, eventSeatDao, eventPriceDao, orderDao, clock, holdTtl)`
- `GetOrderUseCase` → `GetOrderUseCaseImpl(orderDao)`
- Services: `EventService.listEvents()/getEvent(id)/getSeats(id)`, `ReservationService.reserve(ReserveSeatsUseCaseReq)`, `OrderService.getOrder(id)`.
- DAO beans in `com.pdl.ticketdrop.dao.hibernate.*`; repositories in `com.pdl.ticketdrop.dao.hibernate.repository`; controllers in `com.pdl.ticketdrop.controller.*`; formatters in `com.pdl.ticketdrop.formatter.*`.
- Dev seed: event 1 `Launch Night` ON_SALE; `event_seat` 1–200 VIP (150.00 JOD), 201–400 STANDARD (50.00 JOD).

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
- Modify: `docs/PROJECT_OVERVIEW.md` (tick Task 8)

**Produces:** runnable `app/launcher/target/launcher-1.0-SNAPSHOT.jar` on port 8090; config `ticketdrop.hold-ttl` (default `PT5M`); env vars `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `SERVER_PORT`.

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

Add `<module>launcher</module>` as the last entry in `app/pom.xml` `<modules>`.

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

import com.pdl.ticketdrop.enums.SeatStatus
import com.pdl.ticketdrop.exception.SeatUnavailableException
import com.pdl.ticketdrop.service.EventService
import com.pdl.ticketdrop.service.ReservationService
import com.pdl.ticketdrop.usecase.reservation.request.ReserveSeatsUseCaseReq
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

        val seats = eventService.getSeats(1).associateBy { it.id }
        assertThat(seats.getValue(10).status).isEqualTo(SeatStatus.HELD)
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
                    reservationService.reserve(ReserveSeatsUseCaseReq(1, listOf(seatId), "user-$n"))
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
        "com.pdl.ticketdrop.formatter",
        "com.pdl.ticketdrop.service",
        "com.pdl.ticketdrop.dao",
    ],
)
@EnableJpaRepositories("com.pdl.ticketdrop.dao.hibernate.repository")
@EntityScan("com.pdl.ticketdrop.entities")
class TicketDropApplication

fun main(args: Array<String>) {
    runApplication<TicketDropApplication>(*args)
}
```

`app/launcher/src/main/kotlin/com/pdl/ticketdrop/launcher/UseCaseConfig.kt`

```kotlin
package com.pdl.ticketdrop.launcher

import com.pdl.ticketdrop.dao.EventDao
import com.pdl.ticketdrop.dao.EventPriceDao
import com.pdl.ticketdrop.dao.EventSeatDao
import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.usecase.event.GetEventSeatsUseCase
import com.pdl.ticketdrop.usecase.event.GetEventSeatsUseCaseImpl
import com.pdl.ticketdrop.usecase.event.GetEventUseCase
import com.pdl.ticketdrop.usecase.event.GetEventUseCaseImpl
import com.pdl.ticketdrop.usecase.event.ListEventsUseCase
import com.pdl.ticketdrop.usecase.event.ListEventsUseCaseImpl
import com.pdl.ticketdrop.usecase.order.GetOrderUseCase
import com.pdl.ticketdrop.usecase.order.GetOrderUseCaseImpl
import com.pdl.ticketdrop.usecase.reservation.ReserveSeatsUseCase
import com.pdl.ticketdrop.usecase.reservation.ReserveSeatsUseCaseImpl
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock
import java.time.Duration

/** Use case implementations are framework-free; they are wired here. */
@Configuration
class UseCaseConfig {

    @Bean
    fun clock(): Clock = Clock.systemUTC()

    @Bean
    fun listEventsUseCase(eventDao: EventDao): ListEventsUseCase = ListEventsUseCaseImpl(eventDao)

    @Bean
    fun getEventUseCase(eventDao: EventDao): GetEventUseCase = GetEventUseCaseImpl(eventDao)

    @Bean
    fun getEventSeatsUseCase(getEventUseCase: GetEventUseCase, eventSeatDao: EventSeatDao): GetEventSeatsUseCase =
        GetEventSeatsUseCaseImpl(getEventUseCase, eventSeatDao)

    @Bean
    fun getOrderUseCase(orderDao: OrderDao): GetOrderUseCase = GetOrderUseCaseImpl(orderDao)

    @Bean
    fun reserveSeatsUseCase(
        eventDao: EventDao,
        eventSeatDao: EventSeatDao,
        eventPriceDao: EventPriceDao,
        orderDao: OrderDao,
        clock: Clock,
        @Value("\${ticketdrop.hold-ttl:PT5M}") holdTtl: Duration,
    ): ReserveSeatsUseCase = ReserveSeatsUseCaseImpl(eventDao, eventSeatDao, eventPriceDao, orderDao, clock, holdTtl)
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

Run: `mvn -q clean verify`
Expected: BUILD SUCCESS, 41 tests green.

- [ ] **Step 7: Update overview, commit locally, pause for review**

Tick Task 8 in `docs/PROJECT_OVERVIEW.md`, bump "Last updated", set "Next up" to Task 9.

```bash
git add app/pom.xml app/launcher docs/PROJECT_OVERVIEW.md
git commit -m "feat(launcher): wire spring boot app with end-to-end reservation tests"
```

Do not push. Report to the user and wait.

---

### Task 9: Run locally and README

**Files:**
- Modify: `README.md` (replace placeholder)
- Modify: `docs/PROJECT_OVERVIEW.md` (tick Task 9, Phase 1 done)

- [ ] **Step 1: Reset the local DB once** (changeset authors changed during the history rewrite)

```bash
docker compose down -v
```

- [ ] **Step 2: Manual run against docker-compose Postgres**

```bash
mvn -q clean install -DskipTests
docker compose up -d postgres
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/ticketdrop \
SPRING_DATASOURCE_USERNAME=ticketdrop SPRING_DATASOURCE_PASSWORD=ticketdrop \
SPRING_LIQUIBASE_CONTEXTS=dev \
java -jar liquibase/target/liquibase-1.0-SNAPSHOT-exec.jar
java -jar app/launcher/target/launcher-1.0-SNAPSHOT.jar &
until curl -sf localhost:8090/events > /dev/null; do sleep 1; done
curl -s localhost:8090/events
curl -s -X POST localhost:8090/events/1/reservations -H 'Content-Type: application/json' \
     -d '{"seatIds":[100,101],"customerRef":"manual"}'
curl -s -o /dev/null -w '%{http_code}\n' -X POST localhost:8090/events/1/reservations \
     -H 'Content-Type: application/json' -d '{"seatIds":[100],"customerRef":"other"}'
kill %1
```

Expected: events JSON with `Launch Night`; reservation JSON with `orderId`, `totalAmount` 300.0; last command prints `409`.

- [ ] **Step 3: Replace `README.md`**

````markdown
# Ticket Drop Engine

Concert flash-sale backend: reserve seats under heavy load without overselling.
Learning POC for Apache Camel, message queues, SFTP, a multithreaded dispatcher, retry, JWT auth with JKS,
CORS, Kotlin, Angular, refactoring, design patterns, integration/performance testing and artifact distribution.

Project overview and status: [docs/PROJECT_OVERVIEW.md](docs/PROJECT_OVERVIEW.md)
Design: [docs/superpowers/specs/2026-10-03-ticket-drop-design.md](docs/superpowers/specs/2026-10-03-ticket-drop-design.md)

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

Backend: `http://localhost:8090`. Tests need Docker (Testcontainers).
````

- [ ] **Step 4: Update overview, commit locally, pause for review**

Tick Task 9 and mark Phase 1 done in `docs/PROJECT_OVERVIEW.md`; "Next up" = write the Phase 2 (Security) plan.

```bash
git add README.md docs/PROJECT_OVERVIEW.md
git commit -m "docs: add readme with local run instructions"
```

Do not push. The user decides when to push.
