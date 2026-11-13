# Session notes — 2026-11-13

Handoff for the next session. Pick up from "Next up".

## State

- All 5 phases done and pushed to `master` (github.com/ahmadk47/ticket-drop, private).
- 2026-11-13: sign-in/security, promo codes, attendance export and the seat-events topic were removed to keep the main features only; the UI was redesigned. A floorplan of the code lives in `floorplan/` (not committed); ask Claude to "update the floorplan" after changes.
- Roadmap / checklist: `docs/PROJECT_OVERVIEW.md` (all items ticked). Patterns: `docs/PATTERNS.md`. Refactoring log: `docs/REFACTORING.md`. Load results: `k6/README.md`.
- Local branch `pricing-kata-backup` holds the dropped Fowler kata (not pushed); delete when no longer wanted.
- GitHub Actions workflow (`.github/workflows/ci.yml`) has not been checked on GitHub yet.

## Next up

1. **Rework the project guide artifact.** Current version: https://claude.ai/artifact/2NHDt2rKnA7ggW8dPw7Wtc (source copy: `docs/session/project-guide-artifact-v1.html`). Feedback: it does not explain the technologies. The new version must explain each technology (Camel, Artemis/JMS, SEDA/direct, SFTP, dispatcher + thread pools, retry, JKS (payment HTTPS), CORS, Liquibase, Testcontainers, k6, Jib, Angular) — what it is, why it is used here, where it lives in the code — while staying short and sectioned (project and its use, how to launch, design patterns and why they fit).
2. Check the first CI run on GitHub (Actions tab) after the next push.

## Running locally (as left)

| Service | Address | Credentials |
|---|---|---|
| UI (`ng serve`) | http://localhost:4200 | no sign-in; buyer name `customer2` is always declined |
| Backend | http://localhost:8090 | — |
| Payment mock | https://localhost:9443/payments | — |
| Postgres | `localhost:5433`, db `ticketdrop`, schema `public`, tables `td_*` | `ticketdrop` / `ticketdrop` (port 5432 is a different, unrelated Postgres) |
| Artemis | `localhost:61616`, console http://localhost:8161 | `artemis` / `artemis` |
| SFTP | `localhost:2222`, folder `inbound/` (seating maps in) | `venues` / `venues-pass` |

Start everything again (repo root):

```bash
source config/keystores/keystores.env
docker compose up -d postgres artemis sftp
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/ticketdrop SPRING_DATASOURCE_USERNAME=ticketdrop \
SPRING_DATASOURCE_PASSWORD=ticketdrop SPRING_LIQUIBASE_CONTEXTS=dev java -jar liquibase/target/liquibase-1.0-SNAPSHOT-exec.jar
java -jar payment-mock/target/payment-mock-1.0-SNAPSHOT.jar &
java -jar app/launcher/target/launcher-1.0-SNAPSHOT.jar &
(cd ui && npx ng serve --port 4200 &)
```

Stop: `pkill -f launcher-1.0-SNAPSHOT.jar; pkill -f payment-mock-1.0-SNAPSHOT.jar; pkill -f "ng serve"; docker compose stop`.

## Gotchas found this session

- Maven runs on JDK 25 here; embedded Artemis breaks on it (`Subject.getSubject`), so tests use an Artemis container.
- The host user is uid 1001 with ~4000 threads; containers whose user is uid 1001 hit the 4096 `nproc` limit. Artemis gets a raised `nproc` ulimit; the SFTP user uses uid 2001.
- `mvn -pl <module>` without `-am` picks up stale jars from `~/.m2`; always build through the reactor.
- No company names, packages, emails or internal paths in this repo. Conventional commit prefixes.
