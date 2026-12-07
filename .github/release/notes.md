## Run this release

Everything runs from the published images, so you don't need to build anything. Pick Kubernetes (Helm) or Docker Compose.

### Option A: Kubernetes with Helm

```bash
helm install ticket-drop oci://ghcr.io/ahmadk47/charts/ticket-drop --version __VERSION__ \
  -n ticket-drop --create-namespace
kubectl -n ticket-drop rollout status deploy/ticket-drop-backend
kubectl -n ticket-drop port-forward svc/ticket-drop-backend 8090:8090
curl localhost:8090/events
```

The chart brings its own Postgres, Artemis, SFTP inbox and payment mock. To use your own, set `postgres.enabled=false` with `postgres.externalUrl`, and do the same for `artemis`, `sftp` and `paymentMock`. Set `ingress.enabled=true` and `ingress.host` to expose the API without port-forward. Run `helm show values oci://ghcr.io/ahmadk47/charts/ticket-drop --version __VERSION__` to see all values.

### Option B: Docker Compose

You need Docker with Docker Compose. Download `docker-compose.yml` from the assets below into an empty folder, then run from that folder:

```bash
docker compose up -d
```

Compose pulls the images and waits for Postgres. The `liquibase` container then creates the schema with demo data and exits, and the payment mock and the app start. Give it 30 to 60 seconds the first time.

Use the `docker-compose.yml` from this release, not the one in the repository. The repository's file only starts Postgres, Artemis and SFTP, so nothing would answer on port 8090.

```bash
docker compose ps -a        # liquibase "exited (0)", everything else "running"
curl localhost:8090/events  # lists the demo event "Launch Night"
docker compose logs -f app
docker compose down         # stop, keep the data (down -v also deletes it)
```

### Try it

```bash
curl -s -X POST localhost:8090/events/1/reservations -H 'Content-Type: application/json' \
     -d '{"customerRef":"customer1","seatIds":[100,101]}'     # returns an orderId
curl -s -X POST localhost:8090/orders/1/payment               # 202
curl -s localhost:8090/orders/1                               # PAID after 1-3 s
curl -s localhost:8090/admin/events/1/stats
```

The payment mock always declines `customer2`, so you can see a failed payment too.

The default passwords and the `dev` seed are for trying the app out only. For a real deployment, change the passwords (`postgres.password`, `artemis.password`, `sftp.password` in Helm) and set `liquibase.contexts=""` (Helm) or remove `SPRING_LIQUIBASE_CONTEXTS: dev` (Compose) to start with an empty schema.

## Assets

- `docker-compose.yml`: the Compose setup for Option B.
- `ticket-drop-__VERSION__-bin.tar.gz`: the backend without Docker (Java 17). Unpack it, adjust `config/application.yml` and run `./start.sh`. It expects the database to be migrated already.
- `ticket-drop-v__VERSION__.zip`: the k6 load tests, for example `BASE_URL=http://localhost:8090 k6 run load-tests/drop.js`.
