# Ticket Drop Engine — Design

Date: 2026-10-03
Owner: Ahmad
Deadline: ~2026-11-03 (4 weeks)
Repo: https://github.com/ahmadk47/ticket-drop

## 1. Purpose

Learning POC covering the 2026 performance goals in a single project:

| Goal | Covered by |
|---|---|
| Apache Camel: ActiveMQ, File, SEDA/Direct, SFTP, REST | `integration/*` modules |
| Refactoring (Fowler ch. 1–4) | `pricing/` module + `REFACTORING.md` |
| Angular fundamentals | `ui/` |
| Kotlin fundamentals | all backend modules |
| Build and distribute artifacts | Jib images, `-bin.tar.gz`, GitHub Packages / container registry |
| Integration tests + K6 | `integration-tests/`, `k6/` |
| Head First design patterns | applied across modules + `PATTERNS.md` |

Domain: concert flash sales. Thousands of users try to reserve seats the moment a sale opens.
The system must never oversell a seat.

Scope A (focused POC): one sale flow, mock payment provider, no auth, no waiting room,
no refunds, no dynamic pricing, no Helm.

Architecture: layered Maven multi-module backend (controller → service → usecase → core ← dao).

## 2. Tech stack

- Kotlin 2.2, Java 17, Maven multi-module with `${revision}`
- Spring Boot 3.5, Spring Data JPA / Hibernate 6, HikariCP
- Apache Camel 4.x (spring-boot starters): `camel-sftp`, `camel-file`, `camel-seda`, `camel-direct`,
  `camel-activemq` (Artemis), `camel-http`, `camel-timer`, `camel-csv`
- PostgreSQL 16, Liquibase (separate one-shot migrator)
- ActiveMQ Artemis, atmoz/sftp (docker-compose for local)
- Angular 20 (standalone components, signals, Angular Material)
- Tests: JUnit 5, MockK, camel-test-spring-junit5, Testcontainers, WireMock
- K6 for load testing
- Jib for OCI images, maven-assembly for bin tarballs
- `kotlin-maven-plugin` with `spring` and `jpa` compiler plugins (all-open, no-arg)

## 3. Module layout

```
ticket-drop/                           root aggregator, ${revision}
├── pom.xml
├── entities/                          JPA entities (Kotlin)
├── liquibase/                         one-shot migrator (Jib image)
├── app/                               packaging pom
│   ├── core/                          domain types, DAO SPI, ports, Validator<T>
│   ├── usecase/                       one class per business operation
│   ├── service/                       per-feature services, transaction boundary, compose use cases
│   ├── controller/                    REST API, DTO <-> domain mapping
│   ├── dao/                           Hibernate implementations of core DAO SPI
│   ├── app-test/                      fake in-memory DAOs, fixtures
│   └── launcher/                      Spring Boot entry point, wires app + integration
├── integration/                       packaging pom
│   ├── integration-common/            shared Camel config, dead-letter channel, integration_log writer
│   ├── pipeline-integration-handler/  seda:payments, direct:confirm, timer hold-expiry
│   ├── payment-integration-handler/   REST out to payment provider, ActiveMQ results in
│   ├── messaging-integration-handler/ ActiveMQ seat events out (topic)
│   ├── venue-integration-handler/     SFTP: seating maps in, attendance lists out
│   └── file-integration-handler/      File: promo-code CSV in, e-ticket export out
├── pricing/                           refactoring module (Fowler-style invoice calculator)
├── payment-mock/                      small Kotlin app simulating the payment provider
├── integration-tests/                 @SpringBootTest + Testcontainers
├── ui/                                Angular SPA
├── k6/                                load scripts
└── docker-compose.yml                 postgres, artemis, sftp, payment-mock
```

### Dependency rules

- Request flow: `controller → service → usecase → core ports ← dao / integration`
- `controller`: HTTP + DTO mapping only.
- `service`: feature API and transaction boundary; composes use cases.
- `usecase`: one business operation; validation and rules; talks only to core ports.
- `integration/*` depend only on `app/core` and `integration-common`; they implement core ports
  (Adapter). Use cases never import Camel.
- `launcher` depends on `controller`, `service`, `dao` and all integration handlers.

## 4. Data model (PostgreSQL)

```
venue            id, name, city, created_at
venue_section    id, venue_id, name, price_tier
seat             id, section_id, row_label, seat_number

event            id, venue_id, name, starts_at, sale_opens_at,
                 status (DRAFT | ON_SALE | SOLD_OUT | CLOSED)
event_price      id, event_id, price_tier, amount, currency

event_seat       id, event_id, seat_id, status (FREE | HELD | SOLD),
                 held_by, hold_expires_at, order_id, version
                 UNIQUE(event_id, seat_id)
                 INDEX(event_id, status)
                 INDEX(hold_expires_at) WHERE status = 'HELD'

customer_order   id, event_id, customer_ref,
                 status (PENDING_PAYMENT | PAID | FAILED | EXPIRED),
                 total_amount, currency, payment_ref, created_at, updated_at
order_item       id, order_id, event_seat_id, price

promo_code       id, event_id, code UNIQUE, discount_pct, max_uses, used_count
integration_log  id, channel, direction, payload_ref, status, error, created_at
```

- `seat` is the physical, reusable venue layout; `event_seat` is per-event sale state.
- `version` is reserved for the optional `@Version` lock strategy (K6 comparison).
- `customer_ref` is a client-supplied string (no auth in scope A).
- All schema changes go through Liquibase changesets.

## 5. Oversell prevention

Atomic conditional update, per seat, inside one transaction per reservation:

```sql
UPDATE event_seat
   SET status = 'HELD', held_by = :customerRef, hold_expires_at = :expiresAt, order_id = :orderId
 WHERE id = :eventSeatId AND status = 'FREE';
```

- 0 rows updated for any seat → whole reservation rolls back → HTTP 409.
- Hold TTL: 5 minutes.
- Lock strategy behind a `SeatLockStrategy` interface (Strategy). Default: conditional update.
  Optional stretch: optimistic `@Version` strategy, benchmarked against the default in K6.

## 6. Runtime flows

### 6.1 Venue onboarding — SFTP (`venue-integration-handler`)
- `sftp://.../venues/inbound?move=.done&moveFailed=.error` → CSV unmarshal →
  `direct:venue-import` → `VenueImportPort` creates venue, sections, seats → `integration_log`.
- On event close: attendance CSV → `sftp://.../venues/outbound`.

### 6.2 Promo codes and e-tickets — File (`file-integration-handler`)
- `file:data/promo/inbound` → CSV → split per line → upsert `promo_code`.
  Bad lines → dead-letter channel + `integration_log`.
- On order PAID: one e-ticket file per seat → `file:data/tickets/outbound/{eventId}`.

### 6.3 Reserve and buy — REST, SEDA/Direct, HTTP, ActiveMQ
1. `POST /events/{id}/reservations {seatIds, customerRef}` → `ReservationService` →
   `ReserveSeatsUseCase` (section 5) → creates `PENDING_PAYMENT` order →
   `201 {orderId, expiresAt}` or `409`.
2. `POST /orders/{id}/payment {promoCode?}` → price calculated (`pricing`) →
   `PaymentPort.requestPayment()` → `seda:payments?concurrentConsumers=10` →
   HTTP POST to payment-mock → `202`.
3. payment-mock waits 1–3 s, publishes `{orderId, status, paymentRef}` to
   `activemq:queue:payments.results`.
4. `payment-integration-handler` consumes → `direct:confirm` → `ConfirmPurchaseUseCase`:
   - PAID: seats → SOLD, order → PAID, e-ticket export triggered.
   - FAILED: seats → FREE, order → FAILED.
5. `GET /orders/{id}` for client polling.

### 6.4 Hold expiry — Timer (`pipeline-integration-handler`)
- `timer:hold-expiry?period=10s` → `ReleaseExpiredHoldsUseCase`:
  expired HELD seats → FREE, their orders → EXPIRED, seat-released events published.

### 6.5 Seat events — ActiveMQ topic (`messaging-integration-handler`)
- `SeatEventPort` → `activemq:topic:seat.events` (released, sold, event sold out).
- Backend subscribes to the topic and pushes to the UI over SSE (`GET /events/{id}/stream`).

### 6.6 Error handling (`integration-common`)
- Shared dead-letter channel → `activemq:queue:dlq` + `integration_log`.
- 3 redeliveries, exponential backoff.
- Payment HTTP timeouts retried; on exhaustion order → FAILED and seats released.

## 7. REST API (summary)

| Method | Path | Purpose |
|---|---|---|
| GET | `/events` | list events |
| GET | `/events/{id}` | event detail |
| GET | `/events/{id}/seats` | seat map with status |
| GET | `/events/{id}/stream` | SSE seat events |
| POST | `/events/{id}/reservations` | reserve seats |
| POST | `/orders/{id}/payment` | request payment |
| GET | `/orders/{id}` | order status |
| POST | `/admin/events` | create event from venue |
| POST | `/admin/events/{id}/prices` | set price tiers |
| POST | `/admin/events/{id}/open` | open sale |
| GET | `/admin/events/{id}/stats` | sold / held / free counts |
| GET | `/admin/integration-log` | filterable integration log |

## 8. Angular UI (`ui/`)

Angular 20, standalone components, signals, Angular Material. Dev proxy to backend `:8080`.

- Customer
  - Event list with countdown to `sale_opens_at`.
  - Seat map: SVG grid per section, FREE/HELD/SOLD colours, live via SSE, select → Reserve.
  - Checkout: hold countdown, promo code, Pay, poll order until PAID/FAILED/EXPIRED.
- Admin (`/admin`, no auth)
  - Events: create from venue, set price tiers, open sale.
  - Live sales dashboard: sold/held/free counts, orders per minute (SSE).
  - Integration log: read-only table, filter by channel.
- Structure: `core/` (API client, SSE service), `features/events`, `features/checkout`,
  `features/admin`, `shared/` (seat-map component).

## 9. Testing

### Unit
- Use cases against fake DAOs in `app-test` (JUnit 5 + MockK).
- Camel routes with `camel-test-spring-junit5`; `AdviceWith` replaces SFTP/JMS/HTTP with `mock:`.

### Integration (`integration-tests/`)
`@SpringBootTest` + Testcontainers (Postgres, Artemis, atmoz/sftp), WireMock for payment provider.
Scenarios:
1. Reserve → pay → PAID; e-ticket file written.
2. Payment FAILED → seats released.
3. Hold expires via timer → seats FREE, order EXPIRED.
4. SFTP seating map upload → venue and seats created.
5. Bad promo CSV → DLQ + `integration_log` entry.
6. Concurrency: 200 threads reserve the same seat → exactly 1 succeeds.

### Performance (`k6/`)
- `drop.js`: ramp 0 → 5000 VUs in 10 s reserving random seats on one event.
  Thresholds: `http_req_duration p(95) < 500ms`, zero 5xx.
- `checkout.js`: reserve → pay → poll until PAID; end-to-end latency.
- `oversell_check.sql`: after run, SOLD + HELD per event ≤ capacity; no seat in two orders.
- Output: JSON summary + HTML report (k6-reporter).

## 10. Artifacts and CI

- `launcher`: Jib image + `maven-assembly` `-bin.tar.gz` (jar, `start.sh`, `application.yml`).
- `liquibase`: Jib image.
- `ui`: nginx Docker image.
- `payment-mock`: executable jar.
- `mvn deploy` → GitHub Packages (Maven); images → GitHub Container Registry (ghcr.io).
- Versioning via `${revision}`.
- GitHub Actions workflow: build → test → package → deploy (minimal).

## 11. Refactoring (`pricing/`)

- Commit 1: deliberately poor `InvoiceCalculator.statement()` — one long function handling
  tiers, service fees, tax, promo and early-bird (Fowler ch. 1 shape).
- Commit 2: characterization tests.
- Following commits: one refactoring each — Extract Function, Replace Temp with Query,
  Split Phase, Replace Conditional with Polymorphism, etc.
- `pricing/REFACTORING.md`: maps each commit to the Fowler technique and the smell it removed.

## 12. Design patterns

| Pattern | Where |
|---|---|
| Strategy | pricing tiers, `SeatLockStrategy`, seat colouring (UI) |
| Observer | seat events (ActiveMQ topic), SSE to UI |
| State | `event_seat` and `customer_order` lifecycles |
| Template Method | base Camel import route (parse → validate → persist → log) |
| Factory | file parsers per format |
| Decorator | price modifiers (promo, early-bird, fees) |
| Command | payment requests on SEDA |
| Facade | services over use cases; UI feature services |
| Adapter | integration handlers implementing core ports |

`PATTERNS.md` maps each pattern to its files.

## 13. Schedule

| Week | Work |
|---|---|
| 1 | parent POMs, entities, liquibase, core, usecase, service, controller, dao, reserve flow, unit tests |
| 2 | integration modules, payment-mock, docker-compose, DLQ |
| 3 | Angular UI, SSE feed |
| 4 | integration tests, K6, pricing refactoring, artifacts, CI |

## 14. Out of scope

Auth, waiting room, refunds, dynamic pricing, DLQ replay from UI, Helm, enterprise CI templates,
multi-instance deployment.
