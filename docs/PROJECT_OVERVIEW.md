# Ticket Drop Engine — Project Overview

Living document. Update it in the same commit as every finished task: tick the item, add the commit hash, bump "Last updated" and move "Next up".

Last updated: 2026-11-10

---

## 1. The idea

Concert tickets go on sale at a fixed moment, and thousands of people try to grab seats in the same few seconds. The Ticket Drop Engine is the backend (plus a small Angular front end) that runs that sale.

The one rule the system must never break is: **a seat is never sold twice.** Everything else (login, payment, file imports, notifications) is built around that rule.

How a purchase works:

1. A customer logs in and gets a token. They pick seats on an event's seat map and reserve them. The seats move from `FREE` to `HELD` for 5 minutes and a `PENDING_PAYMENT` order is created.
2. The customer pays. The payment request is queued and sent to a (mock) payment provider over HTTPS. If the provider is down, the call is retried a few times before the order fails.
3. The provider answers asynchronously over ActiveMQ. A dispatcher picks the result up and processes it on a worker thread pool. If paid, seats become `SOLD` and e-tickets are generated in parallel; if it failed, seats go back to `FREE`.
4. If nobody pays within 5 minutes, a timer releases the hold.

Around that core, other systems talk to us through different channels: venues upload seating maps over SFTP, promo codes arrive as CSV files, and seat changes are broadcast on an ActiveMQ topic. Anything that keeps failing after its retries ends up in a dead-letter queue and the integration log.

### What the project covers

| Technology / goal | Where it shows up |
|---|---|
| Apache Camel | every integration route (Phase 3) |
| Message queues: Artemis (JMS), SEDA, direct | payment buffer, payment results, seat events, DLQ (Phase 3) |
| SFTP | venue seating maps in, attendance lists out (Phase 3) |
| Dispatcher | one component routes every inbound message type to its handler (Phase 3) |
| Multithreading | dispatcher thread pools, SEDA consumers, parallel e-tickets, oversell race test (Phases 1, 3) |
| Retry mechanism | Camel redelivery for transport errors + dispatcher retry policy for transient DB errors (Phase 3) |
| Authentication / authorization | JWT login, roles `CUSTOMER` / `ADMIN`, own-orders-only rule (Phase 2) |
| JKS | JWT signing keys, HTTPS to the payment mock with a truststore, optional backend TLS (Phases 2, 3) |
| CORS | lets the Angular dev server call the backend (Phase 2) |
| Kotlin | the whole backend |
| Angular | login, seat map, checkout, admin page (Phase 4) |
| Spring integration tests + K6 | `integration-tests/`, `k6/` (Phase 5) |
| Refactoring (Fowler) | real code, logged in `docs/REFACTORING.md` (Phase 5) |
| Head First design patterns | used across modules, mapped in `docs/PATTERNS.md` |
| Build and distribute artifacts | Jib images, bin tarball, GitHub Packages, GitHub Actions (Phase 5) |

Kept out on purpose: waiting room, refunds, dynamic pricing, live push (the UI polls), user registration, refresh tokens.

---

## 2. How it's built

Kotlin 2.2, Java 17, Spring Boot 3.5, Spring Security, PostgreSQL 16 with Liquibase, Apache Camel 4.18, ActiveMQ Artemis, Angular 20. Maven multi-module with a strict layered layout.

```
controller  →  service  →  usecase  →  core (interfaces)  ←  dao / integration
```

- **core** holds the contracts: DTOs, enums, DAO / use case / service interfaces, ports, exceptions.
- **usecase** holds the business rules, one class per operation, plus validation rules (one class per rule).
- **service** owns the transaction boundary.
- **controller** handles HTTP, with formatters converting between API payloads and use case requests/responses.
- **dao** implements the DAO interfaces with Hibernate, one package per feature with its own entity mapper.
- **security** (Phase 2) issues and validates JWTs, loads keys from JKS, applies role rules and CORS.
- **integration** (Phase 3) implements core ports with Camel; the dispatcher and its thread pools live here. Use cases never see Camel.

The oversell guard is a single atomic SQL statement: `UPDATE event_seat SET status = 'HELD' ... WHERE id = ? AND status = 'FREE'`. Only one concurrent caller can win; everyone else gets `409 Conflict`.

Full design: [`superpowers/specs/2026-10-03-ticket-drop-design.md`](superpowers/specs/2026-10-03-ticket-drop-design.md)
Phase 1 plan: [`superpowers/plans/2026-10-03-phase-1-foundation-and-reserve-flow.md`](superpowers/plans/2026-10-03-phase-1-foundation-and-reserve-flow.md)
Phase 2 plan: [part 1](superpowers/plans/2026-11-10-phase-2-security-part-1.md) (users, login) · [part 2](superpowers/plans/2026-11-10-phase-2-security-part-2.md) (security module) · [part 3](superpowers/plans/2026-11-10-phase-2-security-part-3.md) (wiring, keystores, https)

---

## 3. Roadmap and status

| Phase | What it delivers | State |
|---|---|---|
| 1 Foundation | backend that lists events/seats, reserves without overselling, shows orders | done |
| 2 Security | login, JWT + JKS, roles, CORS, optional HTTPS | done |
| 3 Integration | Camel, queues, dispatcher, thread pools, retry + DLQ, payment mock over HTTPS, SFTP, files, timer | done |
| 4 Angular | login, seat map, checkout, admin page | done |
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

### Phase 2 — Security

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
- [x] Seat events on an Artemis topic
- [x] Hold-expiry timer route (`pipeline-integration-handler`, every 10 s)
- [x] Venue seating maps over SFTP (in) through the dispatcher (`venue-integration-handler`)
- [x] Attendance lists over SFTP (out): `POST /admin/events/{id}/attendance-export`
- [x] Promo-code CSV import through the dispatcher (`imports` pool; bad lines → DLQ + integration log)
- [x] Admin endpoints: event stats, integration log

### Phase 4 — Angular

- [x] Login, token interceptor, role guards
- [x] Event list, seat map (polled every 2 s), reserve
- [x] Checkout: hold countdown, promo code, pay, order status
- [x] Admin page: stats, integration log, attendance export

### Phase 5 — Quality and delivery

- [x] Integration tests in `app/launcher` (Testcontainers Postgres + Artemis): reservation, oversell race, auth/roles, payment retry → FAILED, PAID → tickets, duplicates, hold expiry, promo DLQ, venue import, admin; real SFTP verified in the local run
- [x] K6: `drop.js` (4.5k req/s, p95 126 ms, 0 oversells), `checkout.js`, `oversell_check.sql` — see `k6/README.md`
- [x] Refactoring on the real code (not a kata) — `docs/REFACTORING.md`
- [x] Jib images (launcher, liquibase, payment-mock), `ticket-drop-<v>-bin.tar.gz`, GitHub Actions (`.github/workflows/ci.yml`: build + test + UI; on `v*` tags publish jars to GitHub Packages and images to ghcr.io)
- [x] Design patterns — `docs/PATTERNS.md`

### Next up

All phases done. Possible extras: live push (SSE) instead of polling, refresh tokens, waiting room.

---

## 4. Working agreements

- Nothing is pushed without a review; work pauses after every task.
- This document is updated in the same commit as each finished task.
- Commit messages follow Conventional Commits: `feat|fix|docs|style|refactor|perf|test|chore|bug`.
- No company names, packages or emails in this repo; author is `Ahmad Khalil <ahmadkhalil.af@gmail.com>` (set in the repo's local git config).
- Keystores and passwords are generated locally and never committed.
- Naming: JPA entities are `TD_<Name>` (e.g. `TD_EventSeat`), tables are `TD_*` (e.g. `TD_EVENT_SEAT`); new tables get the prefix from their first changeset.
- Build through the Maven reactor (`mvn -pl <module> -am ...`), never from stale jars in `~/.m2`.
- Ports: backend `8090` (HTTPS profile `8443`), payment mock `9443`, Postgres `5433`, Angular `4200` (8080 is taken locally).

## 5. Running what exists today

See the README: generate keystores once, migrate, then run over HTTP (`8090`) or with the `https` profile (`8443`). Dev users: `admin` / `admin-pass`, `customer1` and `customer2` / `customer-pass`.
