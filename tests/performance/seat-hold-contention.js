import http from 'k6/http';
import { check, sleep } from 'k6';
import { Counter } from 'k6/metrics';

const inventory = __ENV.INVENTORY_URL || 'http://localhost:8081';
const showId = __ENV.SHOW_ID;
const token = __ENV.ACCESS_TOKEN;
const mode = (__ENV.MODE || 'contention').toLowerCase();
const baseSeatId = Number(__ENV.BASE_SEAT_ID || 10000);
const sharedSeatId = Number(__ENV.SEAT_ID || baseSeatId);

const holdConflicts = new Counter('seat_hold_conflicts');
const holdSuccesses = new Counter('seat_hold_successes');
const unexpectedHoldResponses = new Counter('seat_hold_unexpected_responses');

export const options = {
  vus: Number(__ENV.VUS || 30),
  duration: __ENV.DURATION || '3m',
  thresholds: {
    http_req_duration: ['p(95)<400'],
    http_req_failed: ['rate<0.02'],
    seat_hold_unexpected_responses: ['count==0']
  }
};

export function setup() {
  if (!showId || !token) {
    throw new Error('Set SHOW_ID and ACCESS_TOKEN for a dedicated non-production environment');
  }
  if (!['contention', 'throughput'].includes(mode)) {
    throw new Error('MODE must be either contention or throughput');
  }
}

export default function () {
  // contention: every VU competes for the same seat.
  // throughput: each VU uses a distinct seat to measure independent-seat throughput.
  const seatId = mode === 'contention' ? sharedSeatId : baseSeatId + __VU;
  const body = JSON.stringify({
    showId,
    seatIds: [seatId],
    userId: 'ignored-client-value',
    holdSeconds: 30
  });
  const headers = {
    Authorization: `Bearer ${token}`,
    'Content-Type': 'application/json'
  };

  // 409 is an expected business outcome in a contention test, not an infrastructure failure.
  const held = http.post(
    `${inventory}/api/v1/seat-holds`,
    body,
    {
      headers,
      responseCallback: http.expectedStatuses(201, 409),
      tags: { scenario: mode, operation: 'seat_hold' }
    }
  );

  const accepted = check(held, {
    'hold created or seat conflict returned': r => r.status === 201 || r.status === 409
  });

  if (!accepted) {
    unexpectedHoldResponses.add(1);
  } else if (held.status === 409) {
    holdConflicts.add(1);
  } else {
    holdSuccesses.add(1);
    if (mode === 'throughput') {
      const holdId = held.json('holdId');
      const released = http.del(
        `${inventory}/api/v1/seat-holds/${holdId}`,
        null,
        {
          headers,
          responseCallback: http.expectedStatuses(204),
          tags: { scenario: mode, operation: 'seat_release' }
        }
      );
      check(released, { 'hold released': r => r.status === 204 });
    }
  }

  sleep(0.2);
}
