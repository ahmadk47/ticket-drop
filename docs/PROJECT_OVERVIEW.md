# Ticket Drop Engine — Project Overview

Living document. Update it in the same commit as every finished task: tick the item, add the commit hash, bump "Last updated" and move "Next up".

Last updated: 2026-11-13

---

## 1. The idea

Concert tickets go on sale at a fixed moment, and thousands of people try to grab seats in the same few seconds. The Ticket Drop Engine is the backend (plus a small Angular front end) that runs that sale.

The one rule the system must never break is: **a seat is never sold twice.** Everything else (payment, e-tickets, venue imports) is built around that rule.

How a purchase works:

1. A customer picks seats on an event's seat map, types their name and reserves them. There is no sign-in. The seats move from `FREE` to `HELD` for 5 minutes and a `PENDING_PAYMENT` order is created.
2. The customer pays. The payment request is queued and sent to a (mock) payment provider over HTTPS. If the provider is down, the call is retried a few times before the order fails.
3. The provider answers asynchronously over ActiveMQ. A dispatcher picks the result up and processes it on a worker thread pool. If paid, seats become `SOLD` and e-tickets are generated in parallel; if it failed, seats go back to `FREE`.
4. If nobody pays within 5 minutes, a timer releases the hold.

Around that core, venues upload seating maps over SFTP and e-tickets are written as files. Anything that keeps failing after its retries ends up in a dead-letter queue and the integration log.

### What the project covers

| Technology / goal | Where it shows up |
|---|---|
| Apache Camel | every integration route (Phase 3) |
| Message queues: Artemis (JMS), SEDA, direct | payment buffer (SEDA), payment results (Artemis), DLQ (Phase 3) |
| SFTP | venue seating maps in (Phase 3) |
| Dispatcher | one component routes every inbound message type to its handler (Phase 3) |
| Multithreading | dispatcher thread pools, SEDA consumers, parallel e-tickets, oversell race test (Phases 1, 3) |
| Retry mechanism | Camel redelivery for transport errors + dispatcher retry policy for transient DB errors (Phase 3) |
| JKS | HTTPS to the payment mock: its certificate keystore and the backend's truststore (Phase 3) |
| CORS | lets the Angular dev server call the backend (`controller/config/CorsConfig.kt`) |
| Kotlin | the whole backend |
| Angular | event list, seat map, checkout, admin page (Phase 4) |
| Spring integration tests + K6 | `integration-tests/`, `k6/` (Phase 5) |
| Refactoring (Fowler) | real code, logged in `docs/REFACTORING.md` (Phase 5) |
| Head First design patterns | used across modules, mapped in `docs/PATTERNS.md` |
| Build and distribute artifacts | Jib images, bin tarball, GitHub Packages, GitHub Actions (Phase 5) |

Kept out on purpose: sign-in and roles, promo codes, attendance export, seat-event broadcasts, waiting room, refunds, live push (the UI polls). Sign-in, promo codes, attendance export and the seat-events topic were built and then removed on 2026-11-13 to keep the project focused on its main features.

---

## 2. How it's built

Kotlin 2.2, Java 17, Spring Boot 3.5, PostgreSQL 16 with Liquibase, Apache Camel 4.18, ActiveMQ Artemis, Angular 20. Maven multi-module with a strict layered layout.

```
controller  →  service  →  usecase  →  core (interfaces)  ←  dao / integration
```

- **core** holds the contracts: DTOs, enums, DAO / use case / service interfaces, ports, exceptions.
- **usecase** holds the business rules, one class per operation, plus validation rules (one class per rule).
- **service** owns the transaction boundary.
- **controller** handles HTTP and CORS, with formatters converting between API payloads and use case requests/responses.
- **dao** implements the DAO interfaces with Hibernate, one package per feature with its own entity mapper.
- **integration** (Phase 3) implements core ports with Camel; the dispatcher and its thread pools live here. Use cases never see Camel.

The oversell guard is a single atomic SQL statement: `UPDATE event_seat SET status = 'HELD' ... WHERE id = ? AND status = 'FREE'`. Only one concurrent caller can win; everyone else gets `409 Conflict`.

Full design: [`superpowers/specs/2026-10-03-ticket-drop-design.md`](superpowers/specs/2026-10-03-ticket-drop-design.md)
Phase 1 plan: [`superpowers/plans/2026-10-03-phase-1-foundation-and-reserve-flow.md`](superpowers/plans/2026-10-03-phase-1-foundation-and-reserve-flow.md)
Phase 2 plan (removed later): [part 1](superpowers/plans/2026-11-10-phase-2-security-part-1.md) · [part 2](superpowers/plans/2026-11-10-phase-2-security-part-2.md) · [part 3](superpowers/plans/2026-11-10-phase-2-security-part-3.md)

---

## 3. Roadmap and status

| Phase | What it delivers | State |
|---|---|---|
| 1 Foundation | backend that lists events/seats, reserves without overselling, shows orders | done |
| 2 Security | login, JWT + JKS, roles, CORS, optional HTTPS | done, then removed (only CORS kept) |
| 3 Integration | Camel, queues, dispatcher, thread pools, retry + DLQ, payment mock over HTTPS, SFTP, files, timer | done |
| 4 Angular | event list, seat map, checkout, admin page | done |
| 5 Quality + delivery | integration tests, K6, refactoring, artifacts + CI, patterns doc | done |

Each phase gets its own detailed plan when it starts.

### Phase 1 — Foundation

Done. On GitHub `master` (github.com/ahmadk47/ticket-drop, private). 130 tests pass; every commit builds on its own; the app runs locally.

- [x] Maven skeleton and core contracts — `5ebb71b`
- [x] In-memory fake DAOs for unit tests — `83afdf9`
- [x] Use cases (list/get events, seats, reserve, get order) and validation rules — `ed38e90`
- [x] Liquibase schema, dev seed data (1 venue, 400 seats, 1 event on sale), JPA entities — `b8f4a35`
- [x] Hibernate DAOs with the atomic seat hold, tested against real Postgres — `7939c61`
- [x] Transactional services — `e726426`
- [x] REST controllers, formatters, global exception handler — `4c2e587`
- [x] Task 8: `launcher` module + end-to-end tests, including 50 threads racing for one seat (exactly 1 wins). The app now runs. — `7875575`
- [x] Task 9: run locally against docker-compose Postgres (reserve, 409 on a taken seat, order readback all verified); README

### Phase 2 — Security (removed on 2026-11-13)

Built and working, then removed to simplify the project. Only CORS stayed, moved into the controller module. Reservations now carry the buyer's name.


- [x] `app_user` table + dev users (admin, customers) with BCrypt passwords
- [x] `scripts/generate-keystores.sh`: JWT key pair, backend TLS cert, payment-mock cert, truststore (all JKS, never committed)
- [x] `POST /auth/login` issuing RS256 JWTs signed with the JKS key
- [x] Spring Security resource server: public browsing, `CUSTOMER` for reserve/pay/orders, `ADMIN` for `/admin/**`
- [x] Orders tied to the logged-in user; customers only see their own orders
- [x] CORS for `http://localhost:4200`
- [x] Optional `https` profile (backend TLS on 8443 from JKS)
- [x] Security tests: 401 / 403, ownership, CORS preflight

### Phase 3 — Integration

- [x] `integration/` parent, `integration-common` (Camel error handler with redelivery, DLQ, `integration_log`)
- [x] `integration-dispatcher`: typed messages, handler registry, `payments` and `imports` thread pools, retry policies
- [x] Artemis in docker-compose + payment mock (HTTPS from its own JKS, declines `customer2`)
- [x] SFTP server in docker-compose (`atmoz/sftp`, user `venues`)
- [x] Payment: `POST /orders/{id}/payment` → `seda:payments` → HTTPS (truststore) → result on ActiveMQ → dispatcher → confirm / fail
- [x] Parallel e-ticket generation and file export
- [x] ~~Seat events on an Artemis topic~~ (removed: nothing consumed it)
- [x] Hold-expiry timer route (`pipeline-integration-handler`, every 10 s)
- [x] Venue seating maps over SFTP (in) through the dispatcher (`venue-integration-handler`)
- [x] ~~Attendance lists over SFTP (out)~~ (removed: SFTP is covered by the venue import)
- [x] ~~Promo-code CSV import~~ (removed: file, dispatcher and DLQ are covered by e-tickets and the venue import)
- [x] Admin endpoints: event stats, integration log

### Phase 4 — Angular

- [x] ~~Login, token interceptor, role guards~~ (removed with Phase 2)
- [x] Event list, seat map (polled every 2 s), reserve
- [x] Checkout: hold countdown, pay, order status
- [x] Admin page: stats, integration log
- [x] Redesign: gradient theme with light and dark modes, event date cards, stage on the seat map, ticket-stub checkout, sales bar on the admin page

### Phase 5 — Quality and delivery

- [x] Integration tests in `app/launcher` (Testcontainers Postgres + Artemis): reservation, oversell race, payment retry → FAILED, PAID → tickets, duplicates, hold expiry, venue import, admin; real SFTP verified in the local run
- [x] K6: `drop.js` (4.5k req/s, p95 126 ms, 0 oversells), `checkout.js`, `oversell_check.sql` — see `k6/README.md`
- [x] Refactoring on the real code (not a kata) — `docs/REFACTORING.md`
- [x] Jib images (launcher, liquibase, payment-mock), `ticket-drop-<v>-bin.tar.gz`, GitHub Actions (`.github/workflows/ci.yml`: build + test + UI; on `v*` tags publish jars to GitHub Packages and images to ghcr.io)
- [x] Design patterns — `docs/PATTERNS.md`

### Next up

All phases done and the feature set trimmed. Next: rework the project guide artifact so it explains each technology (see `docs/session/SESSION_NOTES.md`).

---

## 4. Working agreements

- Nothing is pushed without a review; work pauses after every task.
- This document is updated in the same commit as each finished task.
- Commit messages follow Conventional Commits: `feat|fix|docs|style|refactor|perf|test|chore|bug`.
- No company names, packages or emails in this repo; author is `Ahmad Khalil <ahmadkhalil.af@gmail.com>` (set in the repo's local git config).
- Keystores and passwords are generated locally and never committed.
- Naming: JPA entities are `TD_<Name>` (e.g. `TD_EventSeat`), tables are `TD_*` (e.g. `TD_EVENT_SEAT`); new tables get the prefix from their first changeset.
- Build through the Maven reactor (`mvn -pl <module> -am ...`), never from stale jars in `~/.m2`.
- Ports: backend `8090`, payment mock `9443`, Postgres `5433`, Angular `4200` (8080 is taken locally).

## 5. Running what exists today

See the README: generate the payment-mock keystores once, migrate, then run on `8090`. No sign-in; the payment mock always declines the buyer name `customer2`.
