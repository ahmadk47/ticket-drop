import http from 'k6/http';
import { check } from 'k6';
import { Counter } from 'k6/metrics';

const BASE = __ENV.BASE_URL || 'http://localhost:8090';
const EVENT_ID = __ENV.EVENT_ID || 1;
const SEATS = Number(__ENV.SEATS || 400);

const reserved = new Counter('seats_reserved');
const conflicts = new Counter('seat_conflicts');

export const options = {
  scenarios: {
    ticket_drop: {
      executor: 'ramping-vus',
      stages: [
        { duration: '10s', target: Number(__ENV.PEAK_VUS || 300) },
        { duration: '20s', target: Number(__ENV.PEAK_VUS || 300) },
        { duration: '5s', target: 0 },
      ],
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<500'],
  },
};

http.setResponseCallback(http.expectedStatuses(200, 201, 409));

export function setup() {
  const res = http.post(`${BASE}/auth/login`, JSON.stringify({ username: 'customer1', password: 'customer-pass' }), {
    headers: { 'Content-Type': 'application/json' },
  });
  return { token: res.json('accessToken') };
}

export default function (data) {
  const seatId = 1 + Math.floor(Math.random() * SEATS);
  const res = http.post(`${BASE}/events/${EVENT_ID}/reservations`, JSON.stringify({ seatIds: [seatId] }), {
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${data.token}` },
  });
  check(res, { 'reserved or already taken': r => r.status === 201 || r.status === 409 });
  if (res.status === 201) reserved.add(1);
  if (res.status === 409) conflicts.add(1);
}
