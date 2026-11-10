# Load tests

Backend on `localhost:8090` (plus payment mock + Artemis for `checkout.js`), dev seed loaded.

```bash
k6 run k6/drop.js                       # flash sale: ramp to 300 VUs reserving random seats
k6 run k6/checkout.js                   # login -> reserve -> pay -> poll until PAID
docker exec -i ticketdrop-postgres psql -U ticketdrop -d ticketdrop -tA < k6/oversell_check.sql   # must print nothing
```

Results on a dev laptop (2026-11-10):

| Script | Result |
|---|---|
| `drop.js` | 158,734 requests (4,517/s), p95 126 ms, 0 errors; 399 seats reserved, 158,334 conflicts (409) |
| `checkout.js` | 136 purchases in 20 s, reserve → PAID avg 2.2 s / p95 3.0 s (mock answers after 1–3 s), 0 errors |
| `oversell_check.sql` | no rows: no seat in two live orders, held + sold never above capacity |
