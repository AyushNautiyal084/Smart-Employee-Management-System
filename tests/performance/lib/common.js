/**
 * Shared helpers for the SEMS k6 performance test suite.
 *
 * All scenario scripts (`load-test.js`, `stress-test.js`, `spike-test.js`)
 * import from this module. The backend base URL can be overridden at runtime:
 *
 *     k6 run -e BASE_URL=http://staging.example.com/api/v1 load-test.js
 *
 * API responses use the SEMS envelope `{ success, message, data }`, so the
 * access token is read from `data.accessToken`.
 */
import http from 'k6/http'
import { check } from 'k6'

/** Base URL for the SEMS REST API (defaults to local backend). */
export const BASE_URL = (__ENV.BASE_URL || 'http://localhost:8080/api/v1').replace(/\/+$/, '')

/** Well-known seeded accounts used across the suite. */
export const USERS = [
  { username: 'admin', password: 'Admin@123', role: 'ADMIN' },
  { username: 'hr', password: 'Hr@123', role: 'HR' },
  { username: 'manager', password: 'Manager@123', role: 'MANAGER' },
  { username: 'employee', password: 'Employee@123', role: 'EMPLOYEE' },
]

const JSON_HEADERS = { 'Content-Type': 'application/json' }

/** Picks the Nth user (deterministic per VU, stable across iterations). */
export function userForVU(vu) {
  return USERS[(vu - 1) % USERS.length]
}

/** Uniform integer in [min, max]. */
export function randomInt(min, max) {
  return Math.floor(Math.random() * (max - min + 1)) + min
}

/** Builds an Authorization header value from a JWT access token. */
export function bearer(token) {
  return { Authorization: `Bearer ${token}` }
}

/** Logs a user in and returns the raw ApiResponse body. */
export function login(username, password) {
  return http.post(
    `${BASE_URL}/auth/login`,
    JSON.stringify({ username, password }),
    { headers: JSON_HEADERS }
  )
}

/** Logs in and returns the access token, or null on failure. */
export function loginToken(username, password) {
  const res = login(username, password)
  if (res.status !== 200) return null
  const body = res.json()
  if (!body.success || !body.data || !body.data.accessToken) return null
  return body.data.accessToken
}

/** A realistic mix of read-only business traffic for a single user session. */
export function browseAsUser(token, vu) {
  const auth = bearer(token)
  const tag = { vu }
  const ok = { success: true }

  http.get(`${BASE_URL}/dashboard/my-stats`, { headers: auth, tags: { ...tag, name: 'dashboard/my-stats' } })

  const list = http.get(`${BASE_URL}/employees?page=0&size=20`, {
    headers: auth,
    tags: { ...tag, name: 'employees/list' },
  })
  check(list, { 'employees list is 200': (r) => r.status === 200 }, tag)

  http.get(`${BASE_URL}/attendance/my-summary?from=2026-01-01&to=2026-12-31`, {
    headers: auth,
    tags: { ...tag, name: 'attendance/my-summary' },
  })

  const balance = http.get(`${BASE_URL}/leave/requests/balance`, {
    headers: auth,
    tags: { ...tag, name: 'leave/balance' },
  })
  check(balance, { 'leave balance is 200': (r) => r.status === 200 }, tag)

  http.get(`${BASE_URL}/leave/requests?page=0&size=10&sortBy=createdAt&sortDir=desc`, {
    headers: auth,
    tags: { ...tag, name: 'leave/my-requests' },
  })

  http.get(`${BASE_URL}/departments?page=0&size=20`, {
    headers: auth,
    tags: { ...tag, name: 'departments/list' },
  })

  return ok
}
