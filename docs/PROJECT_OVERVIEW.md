# Ticket Drop Engine — Project Overview

Living document. Update it in the same commit as every finished task: tick the item, add the commit hash, and move "Next up" forward.

Last updated: 2026-10-26 · Target finish: ~2026-11-03

---

## 1. The idea

Concert tickets go on sale at a fixed moment, and thousands of people try to grab seats in the same few seconds. The Ticket Drop Engine is the backend (plus a small Angular front end) that runs that sale.

The one rule the system must never break is: **a seat is never sold twice.** Everything else (payment, notifications, file imports) is built around that rule.

How a purchase works:

1. A customer picks seats on an event's seat map and reserves them. The seats move from `FREE` to `HELD` for 5 minutes and a `PENDING_PAYMENT` order is created.
2. The customer pays. The payment request is queued and sent to a (mock) payment provider over REST.
3. The provider answers asynchronously over ActiveMQ. If paid, seats become `SOLD` and e-tickets are written out; if it failed, seats go back to `FREE`.
4. If nobody pays within 5 minutes, a timer releases the hold.

Around that core, other systems talk to us through different channels: venues upload seating maps over SFTP, promo codes arrive as CSV files, and seat changes are broadcast on an ActiveMQ topic so the UI can update live.

### Why this project

It's a learning POC that covers the 2026 performance goals in one realistic system:

| Goal | Where it shows up |
|---|---|
| Apache Camel: ActiveMQ, File, SEDA/Direct, SFTP, REST | `integration/*` modules (Phase 2) |
| Kotlin fundamentals | the whole backend |
| Angular fundamentals | `ui/` (Phase 3) |
| Refactoring (Fowler ch. 1–4) | `pricing/` module + `REFACTORING.md` (Phase 4) |
| Head First design patterns | used across modules, mapped in `PATTERNS.md` (Phase 4) |
| Spring integration tests + K6 | `integration-tests/`, `k6/` (Phase 4) |
| Build and distribute artifacts | Jib images, bin tarball, GitHub Packages (Phase 4) |

Scope is deliberately small: one sale flow, a mock payment provider, no auth, no refunds, no waiting room.

---

## 2. How it's built

Kotlin 2.2, Java 17, Spring Boot 3.5, PostgreSQL 16 with Liquibase, Apache Camel 4.18, Angular 20. Maven multi-module with a strict layered layout.

Request flow inside the backend:

```
controller  →  service  →  usecase  →  core (interfaces)  ←  dao / integration
```

- **core** holds the contracts: DTOs, enums, DAO / use case / service interfaces, exceptions.
- **usecase** holds the business rules, one class per operation, plus validation rules (one class per rule).
- **service** owns the transaction boundary.
- **controller** handles HTTP, with formatters converting between API payloads and use case requests/responses.
- **dao** implements the DAO interfaces with Hibernate, one package per feature with its own entity mapper.
- **integration** (Phase 2) will implement core ports with Camel, so use cases never see Camel.

The oversell guard is a single atomic SQL statement: `UPDATE event_seat SET status = 'HELD' ... WHERE id = ? AND status = 'FREE'`. Only one concurrent caller can win; everyone else gets `409 Conflict`.

Full design: [`superpowers/specs/2026-10-03-ticket-drop-design.md`](superpowers/specs/2026-10-03-ticket-drop-design.md)
Phase 1 plan: [`superpowers/plans/2026-10-03-phase-1-foundation-and-reserve-flow.md`](superpowers/plans/2026-10-03-phase-1-foundation-and-reserve-flow.md)

---

## 3. Status

| Phase | What it delivers | State |
|---|---|---|
| 1 Foundation + reserve flow | backend that lists events/seats, reserves without overselling, shows orders | 7 of 9 tasks done |
| 2 Camel integration | payment, hold expiry, seat events, SFTP, file import/export | not started |
| 3 Angular UI | seat map, checkout, admin dashboard | not started |
| 4 Tests, perf, refactoring, artifacts | integration tests, K6, pricing refactor, Jib/CI | not started |

### Phase 1 — done

All pushed to GitHub `master` (github.com/ahmadk47/ticket-drop, private). 37 tests pass; every commit builds on its own.

- [x] Maven skeleton and core contracts — `5ebb71b`
- [x] In-memory fake DAOs for unit tests — `83afdf9`
- [x] Use cases (list/get events, seats, reserve, get order) and validation rules — `ed38e90`
- [x] Liquibase schema, dev seed data (1 venue, 400 seats, 1 event on sale), JPA entities — `b8f4a35`
- [x] Hibernate DAOs with the atomic seat hold, tested against real Postgres — `7939c61`
- [x] Transactional services — `e726426`
- [x] REST controllers, formatters, global exception handler — `4c2e587`
- [x] Plan updated after the structure review — `b9f0749`

### Phase 1 — remaining

- [ ] Update Task 8 in the plan to the new class names; update the spec's structure section
- [ ] Task 8: `launcher` module (Spring Boot app, bean wiring, config) + end-to-end tests, including 50 threads racing for one seat (exactly 1 must win). After this the app runs.
- [ ] Task 9: run locally against docker-compose Postgres; replace the placeholder README

### Phase 2 — Camel integration (needs its own plan)

- [ ] `integration/` parent, `integration-common` (dead-letter channel, `integration_log`)
- [ ] `payment-mock` app; Artemis + SFTP in docker-compose
- [ ] Payment: `POST /orders/{id}/payment` → `seda:payments` → REST to mock → result on ActiveMQ → confirm or fail
- [ ] Hold expiry timer route
- [ ] Seat events on an ActiveMQ topic, pushed to the UI over SSE
- [ ] Venue seating maps in / attendance lists out over SFTP
- [ ] Promo-code CSV import and e-ticket export over File

### Phase 3 — Angular UI (needs its own plan)

- [ ] Admin REST endpoints (create event, prices, open sale, stats, integration log)
- [ ] Event list, seat map with live updates, checkout
- [ ] Admin: events, live sales dashboard, integration log

### Phase 4 — tests, performance, refactoring, artifacts (needs its own plan)

- [ ] `integration-tests` module (Testcontainers: Postgres, Artemis, SFTP)
- [ ] K6: `drop.js`, `checkout.js`, `oversell_check.sql`
- [ ] `pricing` refactoring module + `REFACTORING.md`
- [ ] Jib images, bin tarball, publish to GitHub Packages, GitHub Actions workflow
- [ ] `PATTERNS.md`

### Next up

Finish Phase 1 (plan update, Task 8, Task 9), then write the Phase 2 plan.

---

## 4. Working agreements

- Nothing is pushed without a review; work pauses after every task.
- Commit messages follow Conventional Commits: `feat|fix|docs|style|refactor|perf|test|chore|bug`.
- No company names, packages or emails in this repo; author is `Ahmad Khalil <ahmadkhalil.af@gmail.com>` (set in the repo's local git config).
- Build through the Maven reactor (`mvn -pl <module> -am ...`), never from stale jars in `~/.m2`.
- Ports: backend `8090`, Postgres `5433` (8080 is taken locally).

## 5. Running what exists today

There's no launcher yet, so the app can't start. You can build, run the tests (Docker required), and apply the schema:

```bash
mvn clean verify
docker compose up -d postgres
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/ticketdrop \
SPRING_DATASOURCE_USERNAME=ticketdrop SPRING_DATASOURCE_PASSWORD=ticketdrop \
SPRING_LIQUIBASE_CONTEXTS=dev \
java -jar liquibase/target/liquibase-1.0-SNAPSHOT-exec.jar
```
