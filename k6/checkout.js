import http from 'k6/http';
import { check, sleep } from 'k6';
import { Trend } from 'k6/metrics';

const BASE = __ENV.BASE_URL || 'http://localhost:8090';
const paidAfter = new Trend('reserve_to_paid_ms', true);

export const options = {
  vus: Number(__ENV.VUS || 10),
  duration: __ENV.DURATION || '30s',
  thresholds: { reserve_to_paid_ms: ['p(95)<6000'] },
};

http.setResponseCallback(http.expectedStatuses(200, 201, 202, 409));

export function setup() {
  const res = http.post(`${BASE}/auth/login`, JSON.stringify({ username: 'customer1', password: 'customer-pass' }), {
    headers: { 'Content-Type': 'application/json' },
  });
  return { headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${res.json('accessToken')}` } };
}

export default function ({ headers }) {
  const started = Date.now();
  const seatId = 201 + Math.floor(Math.random() * 200);
  const reserve = http.post(`${BASE}/events/1/reservations`, JSON.stringify({ seatIds: [seatId] }), { headers });
  if (reserve.status !== 201) return;

  const orderId = reserve.json('orderId');
  check(http.post(`${BASE}/orders/${orderId}/payment`, '{}', { headers }), { 'payment accepted': r => r.status === 202 });

  for (let i = 0; i < 20; i++) {
    sleep(0.5);
    const status = http.get(`${BASE}/orders/${orderId}`, { headers }).json('status');
    if (status !== 'PENDING_PAYMENT') {
      check(status, { 'order paid': s => s === 'PAID' });
      paidAfter.add(Date.now() - started);
      return;
    }
  }
}
