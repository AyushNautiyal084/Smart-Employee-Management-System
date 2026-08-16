/**
 * SEMS API - Stress test
 *
 * Pushes concurrency well beyond normal capacity to determine the system's
 * breaking point (max throughput, degradation curve, error-rate knee). Unlike
 * the load test, response-time thresholds are deliberately relaxed — the goal
 * here is to measure whether the backend survives, degrades gracefully, and
 * recovers, not to enforce an SLA.
 *
 * Run:
 *   k6 run tests/performance/stress-test.js
 *   k6 run -e BASE_URL=http://staging.example.com/api/v1 tests/performance/stress-test.js
 */
import http from 'k6/http'
import { check, sleep, group } from 'k6'
import { Rate, Trend } from 'k6/metrics'
import { BASE_URL, USERS, loginToken, bearer, randomInt } from './lib/common.js'

const loginErrors = new Rate('sems_login_errors')
const apiErrors = new Rate('sems_api_errors')
const writeErrors = new Rate('sems_write_errors')
const loginDuration = new Trend('sems_login_duration_ms', true)

export const options = {
  scenarios: {
    stress: {
      executor: 'ramping-vus',
      startVUs: 0,
      stages: [
        { duration: '1m', target: 50 },    // normal load
        { duration: '1m', target: 100 },   // 2x normal
        { duration: '1m', target: 200 },   // 4x normal
        { duration: '2m', target: 300 },   // 6x normal — expected saturation
        { duration: '1m', target: 100 },   // recovery
        { duration: '1m', target: 0 },     // drain
      ],
      gracefulRampDown: '30s',
    },
  },
  thresholds: {
    // Survival thresholds — allow heavy degradation but no cascading failure.
    http_req_failed: ['rate<0.05'],
    sems_login_errors: ['rate<0.05'],
    sems_api_errors: ['rate<0.05'],
    sems_write_errors: ['rate<0.10'],
    http_req_duration: ['p(95)<3000', 'p(99)<6000'],
  },
}

export function setup() {
  const sessions = []
  for (const user of USERS) {
    const started = Date.now()
    const token = loginToken(user.username, user.password)
    loginDuration.add(Date.now() - started)
    if (!token) {
      loginErrors.add(1)
      console.error(`setup: login failed for ${user.username}`)
      continue
    }
    loginErrors.add(0)
    sessions.push({ ...user, token })
  }
  if (sessions.length === 0) {
    throw new Error('No login succeeded during setup; aborting stress test.')
  }
  return sessions
}

export default function (sessions) {
  const session = sessions[__VU % sessions.length]

  group('read endpoints', () => {
    const endpoints = [
      { name: 'employees/list', url: `${BASE_URL}/employees?page=0&size=20` },
      { name: 'attendance/my-summary', url: `${BASE_URL}/attendance/my-summary?from=2026-01-01&to=2026-12-31` },
      { name: 'leave/balance', url: `${BASE_URL}/leave/requests/balance` },
      { name: 'leave/my-requests', url: `${BASE_URL}/leave/requests?page=0&size=10` },
      { name: 'departments/list', url: `${BASE_URL}/departments?page=0&size=20` },
    ]
    const endpoint = endpoints[randomInt(0, endpoints.length - 1)]
    const res = http.get(endpoint.url, { headers: bearer(session.token) })
    check(res, { [`${endpoint.name} is 200`]: (r) => r.status === 200 })
    if (res.status >= 500) apiErrors.add(1)
    else apiErrors.add(0)
  })

  // A write on every iteration keeps pressure on the transactional path too.
  group('write endpoint', () => {
    const isCheckIn = randomInt(0, 1) === 0
    const payload = isCheckIn ? { checkInTime: '09:00:00' } : { checkOutTime: '17:30:00' }
    const res = http.post(`${BASE_URL}/attendance`, JSON.stringify(payload), {
      headers: { 'Content-Type': 'application/json', ...bearer(session.token) },
    })
    const accepted = [200, 201]
    check(res, { 'attendance write accepted': (r) => accepted.includes(r.status) })
    if (accepted.includes(res.status)) writeErrors.add(0)
    else writeErrors.add(1)
  })

  sleep(randomInt(1, 4))
}
