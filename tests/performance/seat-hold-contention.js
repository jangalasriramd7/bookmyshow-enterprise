import http from 'k6/http';
import { check, sleep } from 'k6';

const inventory = __ENV.INVENTORY_URL || 'http://localhost:8081';
const showId = __ENV.SHOW_ID;
const token = __ENV.ACCESS_TOKEN;
const baseSeatId = Number(__ENV.BASE_SEAT_ID || 10000);

export const options = {
  vus: Number(__ENV.VUS || 30),
  duration: __ENV.DURATION || '3m',
  thresholds: { http_req_duration: ['p(95)<400'], http_req_failed: ['rate<0.02'] }
};

export default function () {
  if (!showId || !token) throw new Error('Set SHOW_ID and ACCESS_TOKEN');
  const seatId = baseSeatId + __VU;
  const body = JSON.stringify({ showId, seatIds: [seatId], userId: 'ignored-client-value', holdSeconds: 30 });
  const headers = { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json' };
  const held = http.post(`${inventory}/api/v1/seat-holds`, body, { headers });
  if (check(held, { 'hold accepted or seat unavailable': r => r.status === 201 || r.status === 409 })) {
    if (held.status === 201) {
      const holdId = held.json('holdId');
      const released = http.del(`${inventory}/api/v1/seat-holds/${holdId}`, null, { headers });
      check(released, { 'hold released': r => r.status === 204 });
    }
  }
  sleep(0.2);
}
