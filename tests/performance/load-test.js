/**
 * SEMS API - Load test
 *
 * Simulates a typical business day: moderate concurrent users performing a
 * realistic read-heavy mix (dashboard, employee directory, attendance summary,
 * leave balances) with occasional writes (check-in/check-out, leave requests).
 *
 * Run:
 *   k6 run tests/performance/load-test.js
 *   k6 run -e BASE_URL=http://staging.example.com/api/v1 tests/performance/load-test.js
 *
 * Exit codes: 0 = passed thresholds, 1 = failed thresholds, 2+ = execution error.
 */
import http from 'k6/http'
import { check, sleep, group } from 'k6'
import { Rate, Trend } from 'k6/metrics'
import { BASE_URL, USERS, userForVU, loginToken, bearer, randomInt } from './lib/common.js'

const loginDuration = new Trend('sems_login_duration_ms', true)
const loginErrors = new Rate('sems_login_errors')
const apiErrors = new Rate('sems_api_errors')

export const options = {
  scenarios: {
    // "Browser"-style user sessions, ramped gradually like staff clocking in.
    employees: {
      executor: 'ramping-vus',
      startVUs: 0,
      stages: [
        { duration: '30s', target: 10 },  // morning ramp-up
        { duration: '2m', target: 40 },   // mid-morning peak
        { duration: '2m', target: 40 },   // sustained load
        { duration: '30s', target: 10 },  // lunchtime drop
        { duration: '1m', target: 30 },   // afternoon
        { duration: '30s', target: 0 },   // end of day
      ],
      gracefulRampDown: '30s',
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<500', 'p(99)<1000'],
    sems_login_errors: ['rate<0.01'],
    sems_api_errors: ['rate<0.01'],
    sems_login_duration_ms: ['p(95)<1500'],
  },
}

// Log in all seeded users once before the load phase begins.
export function setup() {
  const sessions = []
  for (const user of USERS) {
    const started = Date.now()
    const token = loginToken(user.username, user.password)
    loginDuration.add(Date.now() - started)
    if (!token) {
      loginErrors.add(1)
      console.error(`setup: login failed for ${user.username} — is the backend running?`)
      continue
    }
    loginErrors.add(0)
    sessions.push({ ...user, token })
  }
  if (sessions.length === 0) {
    throw new Error('No login succeeded during setup; aborting load test.')
  }
  return sessions
}

export default function (sessions) {
  const user = userForVU(__VU)
  // Prefer the session that matches this VU's role; fall back to the first one.
  const session = sessions.find((s) => s.role === user.role) || sessions[0]

  group('browse dashboard', () => {
    const res = http.get(`${BASE_URL}/dashboard/my-stats`, { headers: bearer(session.token) })
    check(res, { 'dashboard stats is 200': (r) => r.status === 200 })
  })

  group('browse employees', () => {
    const res = http.get(`${BASE_URL}/employees?page=0&size=20&sortBy=id&sortDir=asc`, {
      headers: bearer(session.token),
    })
    check(res, {
      'employee list is 200': (r) => r.status === 200,
      'employee list is paged': (r) => r.json('data') && r.json('data.content') !== undefined,
    })
  })

  group('check attendance summary', () => {
    const res = http.get(`${BASE_URL}/attendance/my-summary?from=2026-01-01&to=2026-12-31`, {
      headers: bearer(session.token),
    })
    check(res, { 'attendance summary is 200': (r) => r.status === 200 })
  })

  group('check leave balance', () => {
    const res = http.get(`${BASE_URL}/leave/requests/balance`, { headers: bearer(session.token) })
    check(res, {
      'leave balance is 200': (r) => r.status === 200,
      'leave balance has data': (r) => Array.isArray(r.json('data')),
    })
  })

  // Occasional write traffic: ~1 in 8 iterations checks in or out.
  if (randomInt(1, 8) === 1) {
    group('mark attendance', () => {
      const isCheckIn = randomInt(0, 1) === 0
      const payload = isCheckIn ? { checkInTime: '09:00:00' } : { checkOutTime: '17:30:00' }
      const res = http.post(`${BASE_URL}/attendance`, JSON.stringify(payload), {
        headers: { 'Content-Type': 'application/json', ...bearer(session.token) },
      })
      const okStatus = [200, 201]
      check(res, { 'attendance write accepted': (r) => okStatus.includes(r.status) })
      if (!okStatus.includes(res.status)) apiErrors.add(1)
      else apiErrors.add(0)
    })
  }

  // Occasional leave request write: ~1 in 25 iterations.
  if (randomInt(1, 25) === 1) {
    group('apply leave', () => {
      const today = new Date()
      const start = new Date(today)
      start.setDate(today.getDate() + 14)
      const end = new Date(start)
      end.setDate(start.getDate() + 1)
      const fmt = (d) => d.toISOString().split('T')[0]
      const res = http.post(
        `${BASE_URL}/leave/requests`,
        JSON.stringify({ leaveTypeId: 'CL', startDate: fmt(start), endDate: fmt(end), reason: 'Planned personal leave' }),
        { headers: { 'Content-Type': 'application/json', ...bearer(session.token) } },
      )
      check(res, { 'leave apply is 2xx': (r) => r.status >= 200 && r.status < 300 })
      if (res.status >= 400) apiErrors.add(1)
      else apiErrors.add(0)
    })
  }

sleep(randomInt(2, 6))
}
