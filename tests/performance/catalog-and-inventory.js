import http from 'k6/http';
import { check, sleep } from 'k6';
import { Rate } from 'k6/metrics';

const failures = new Rate('bms_request_failures');
const base = __ENV.BASE_URL || 'http://localhost:8084';
const showId = __ENV.SHOW_ID;

export const options = {
  scenarios: {
    discovery: { executor: 'ramping-vus', startVUs: 0, stages: [
      { duration: '2m', target: 50 }, { duration: '5m', target: 50 },
      { duration: '2m', target: 150 }, { duration: '3m', target: 150 },
      { duration: '1m', target: 0 }
    ] }
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<500', 'p(99)<1000'],
    bms_request_failures: ['rate<0.01']
  }
};

export default function () {
  const movies = http.get(`${base}/api/v1/catalog/movies`);
  const movieOk = check(movies, { 'catalog returns 200': r => r.status === 200 });
  failures.add(!movieOk);
  if (showId) {
    const seats = http.get(`${__ENV.INVENTORY_URL || 'http://localhost:8081'}/api/v1/inventory/shows/${showId}`);
    const seatsOk = check(seats, { 'inventory returns 200': r => r.status === 200 });
    failures.add(!seatsOk);
  }
  sleep(1);
}
