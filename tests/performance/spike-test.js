/**
 * SEMS API - Spike test
 *
 * Models a sudden surge of users (e.g., the whole workforce logging in at the
 * same moment, or a batch event triggering the same window). Concurrency jumps
 * from near-idle to the spike ceiling within seconds, is held briefly, then
 * collapses back to normal. This validates auto-scaling behaviour, connection
 * pool limits, and recovery from load-induced queueing.
 *
 * Run:
 *   k6 run tests/performance/spike-test.js
 *   k6 run -e BASE_URL=http://staging.example.com/api/v1 tests/performance/spike-test.js
 */
import http from 'k6/http'
import { check, sleep, group } from 'k6'
import { Rate, Trend } from 'k6/metrics'
import { BASE_URL, USERS, loginToken, bearer, randomInt } from './lib/common.js'

const loginErrors = new Rate('sems_login_errors')
const apiErrors = new Rate('sems_api_errors')
const loginDuration = new Trend('sems_login_duration_ms', true)

export const options = {
  scenarios: {
    spike: {
      executor: 'ramping-vus',
      startVUs: 0,
      stages: [
        { duration: '10s', target: 10 },    // baseline
        { duration: '5s', target: 250 },    // sudden spike
        { duration: '1m', target: 250 },    // hold under load
        { duration: '10s', target: 10 },    // collapse back to baseline
        { duration: '20s', target: 0 },     // drain
      ],
      gracefulRampDown: '30s',
    },
  },
  thresholds: {
    // A spike will push p95 latency up — the tests are that the API keeps
    // answering and errors stay bounded.
    http_req_failed: ['rate<0.05'],
    sems_login_errors: ['rate<0.05'],
    sems_api_errors: ['rate<0.05'],
    http_req_duration: ['p(95)<4000', 'p(99)<8000'],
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
    throw new Error('No login succeeded during setup; aborting spike test.')
  }
  return sessions
}

export default function (sessions) {
  const session = sessions[__VU % sessions.length]
  const auth = bearer(session.token)

  // During a spike, login itself is the hottest endpoint — mimic users hitting
  // the login page simultaneously with a fresh POST each iteration.
  group('login', () => {
    const res = http.post(
      `${BASE_URL}/auth/login`,
      JSON.stringify({ username: session.username, password: session.password }),
      { headers: { 'Content-Type': 'application/json' } }
    )
    check(res, {
      'login is 200': (r) => r.status === 200,
      'login returns token': (r) => r.json('data.accessToken') !== undefined,
    })
    if (res.status !== 200) loginErrors.add(1)
    else loginErrors.add(0)
  })

  group('browse', () => {
    const res = http.get(`${BASE_URL}/employees?page=0&size=20`, { headers: auth })
    check(res, { 'employee list is 200': (r) => r.status === 200 })
    if (res.status >= 500) apiErrors.add(1)
    else apiErrors.add(0)

    const summary = http.get(`${BASE_URL}/attendance/my-summary?from=2026-01-01&to=2026-12-31`, {
      headers: auth,
    })
    check(summary, { 'attendance summary is 200': (r) => r.status === 200 })
  })

  sleep(randomInt(1, 3))
}
