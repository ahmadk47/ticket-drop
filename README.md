# Ticket Drop Engine

Concert flash-sale backend: reserve seats under heavy load without overselling.
Learning POC for Apache Camel, message queues, SFTP, a multithreaded dispatcher, retry, JWT auth with JKS,
CORS, Kotlin, Angular, refactoring, design patterns, integration/performance testing and artifact distribution.

Project overview and status: [docs/PROJECT_OVERVIEW.md](docs/PROJECT_OVERVIEW.md)
Design: [docs/superpowers/specs/2026-10-03-ticket-drop-design.md](docs/superpowers/specs/2026-10-03-ticket-drop-design.md)

## Run locally

```bash
scripts/generate-keystores.sh          # once: JKS keystores + random passwords (gitignored)
source config/keystores/keystores.env
mvn clean install
docker compose up -d postgres
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/ticketdrop \
SPRING_DATASOURCE_USERNAME=ticketdrop SPRING_DATASOURCE_PASSWORD=ticketdrop \
SPRING_LIQUIBASE_CONTEXTS=dev \
java -jar liquibase/target/liquibase-1.0-SNAPSHOT-exec.jar
java -jar app/launcher/target/launcher-1.0-SNAPSHOT.jar                                # http://localhost:8090
java -jar app/launcher/target/launcher-1.0-SNAPSHOT.jar --spring.profiles.active=https # https://localhost:8443
```

Dev users: `admin` / `admin-pass`, `customer1` and `customer2` / `customer-pass`. Tests need Docker (Testcontainers).

## Try it

```bash
TOKEN=$(curl -s -X POST localhost:8090/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"customer1","password":"customer-pass"}' | python3 -c 'import sys,json; print(json.load(sys.stdin)["accessToken"])')
curl -s localhost:8090/events
curl -s -X POST localhost:8090/events/1/reservations -H "Authorization: Bearer $TOKEN" \
     -H 'Content-Type: application/json' -d '{"seatIds":[100,101]}'
curl -s localhost:8090/orders/1 -H "Authorization: Bearer $TOKEN"
```
