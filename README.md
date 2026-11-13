# Ticket Drop Engine

Concert flash-sale backend: reserve seats under heavy load without overselling.
Learning POC for Apache Camel, message queues, SFTP, a multithreaded dispatcher, retry, JKS (payment
provider TLS), CORS, Kotlin, Angular, refactoring, design patterns, integration/performance testing and artifact distribution.

Project overview and status: [docs/PROJECT_OVERVIEW.md](docs/PROJECT_OVERVIEW.md)
Design: [docs/superpowers/specs/2026-10-03-ticket-drop-design.md](docs/superpowers/specs/2026-10-03-ticket-drop-design.md)

## Run locally

```bash
scripts/generate-keystores.sh          # once: payment-mock TLS keystore + truststore (gitignored)
source config/keystores/keystores.env
mvn clean install
docker compose up -d postgres artemis
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/ticketdrop \
SPRING_DATASOURCE_USERNAME=ticketdrop SPRING_DATASOURCE_PASSWORD=ticketdrop \
SPRING_LIQUIBASE_CONTEXTS=dev \
java -jar liquibase/target/liquibase-1.0-SNAPSHOT-exec.jar
java -jar payment-mock/target/payment-mock-1.0-SNAPSHOT.jar                            # https://localhost:9443 (payment provider mock)
java -jar app/launcher/target/launcher-1.0-SNAPSHOT.jar                                # http://localhost:8090
```

There is no sign-in: a reservation carries the buyer's name (`customerRef`). Tests need Docker (Testcontainers).

## Artifacts

```bash
mvn clean package                                                     # app/launcher/target/ticket-drop-<v>-bin.tar.gz (jar + start.sh + config/)
mvn install -DskipTests && mvn -pl app/launcher,liquibase,payment-mock jib:dockerBuild   # local Docker images
git tag v1.0.0 && git push --tags                                     # CI publishes jars + ghcr.io images
```

## Front end

```bash
cd ui && npm install && npx ng serve      # http://localhost:4200 (talks to the backend on 8090 via CORS)
```

## Try it

```bash
curl -s localhost:8090/events
curl -s -X POST localhost:8090/events/1/reservations -H 'Content-Type: application/json' \
     -d '{"customerRef":"customer1","seatIds":[100,101]}'
curl -s -X POST localhost:8090/orders/1/payment     # 202, result arrives via Artemis
curl -s localhost:8090/orders/1                     # PAID after 1-3 s
```

The payment mock always declines `customer2`. Stop the mock to see transport retries: the order fails after 4 attempts and `TD_INTEGRATION_LOG` records them.
