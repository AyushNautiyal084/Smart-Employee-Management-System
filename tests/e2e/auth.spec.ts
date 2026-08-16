import { expect, test, type Page } from '@playwright/test'
import { loginAs, mockBackend } from './fixtures/mockApi'

/**
 * Auth flow E2E tests.
 *
 * The suite runs against the Vite dev server with the backend API mocked at
 * the network layer. Login can take the "real API" path (login mocked to 200)
 * or the demo-mode path (health probe mocked to 503).
 */

const adminUser = {
  id: 1,
  username: 'admin',
  email: 'admin@thdc.co.in',
  employeeId: null,
  firstName: 'System',
  lastName: 'Admin',
  roles: ['ADMIN', 'HR'],
}

/** Seeds the zustand-persisted auth store as if a user were already logged in. */
async function seedAuthenticated(page: Page, user: typeof adminUser = adminUser): Promise<void> {
  await page.addInitScript(({ user: u, token }) => {
    localStorage.setItem(
      'auth-storage',
      JSON.stringify({ state: { user: u, isAuthenticated: true, isDemoMode: false }, version: 0 })
    )
    localStorage.setItem('accessToken', token)
    localStorage.setItem('refreshToken', 'e2e.refresh.token')
  }, { user, token: 'e2e.seeded.token' })
}

test.describe('Authentication', () => {
  test.beforeEach(async ({ page }) => {
    await mockBackend(page)
  })

  test('logs in with valid credentials and lands on the dashboard', async ({ page }) => {
    await loginAs(page)
  })

  test('shows inline validation errors for short credentials', async ({ page }) => {
    await page.goto('/login')
    await page.getByLabel('Username').fill('a')
    await page.getByLabel('Password').fill('short')
    await page.getByRole('button', { name: 'Sign in' }).click()

    await expect(page.getByText('Username must be at least 2 characters')).toBeVisible()
    await expect(page.getByText('Password must be at least 8 characters')).toBeVisible()
    await expect(page).toHaveURL(/\/login/)
  })

  test('shows an error message when the backend rejects the credentials', async ({ page }) => {
    // Override the login handler for this test to mimic a 401 rejection.
    await mockBackend(page, {
      overrides: {
        'POST **/api/v1/auth/login': (route) =>
          route.fulfill({
            status: 401,
            contentType: 'application/json',
            body: JSON.stringify({
              timestamp: new Date().toISOString(),
              status: 401,
              error: 'Unauthorized',
              message: 'Invalid username or password',
              errorCode: 'INVALID_CREDENTIALS',
              path: '/api/v1/auth/login',
            }),
          }),
      },
    })

    await page.goto('/login')
    await page.getByLabel('Username').fill('admin')
    await page.getByLabel('Password').fill('WrongPass123')
    await page.getByRole('button', { name: 'Sign in' }).click()

    await expect(page.getByText('Invalid username or password')).toBeVisible()
    await expect(page).toHaveURL(/\/login/)
  })

  test('forgot password page is reachable and submits an email', async ({ page }) => {
    await page.goto('/login')
    await page.getByRole('link', { name: 'Forgot password?' }).click()
    await expect(page).toHaveURL(/\/forgot-password/)

    await page.getByLabel(/Email/).fill('admin@thdc.co.in')
    await page.getByRole('button', { name: /Send|Reset/i }).first().click()
    // The forgot-password flow posts and then shows a confirmation state.
    await expect(page.getByText(/email|link|reset/i).first()).toBeVisible()
  })

  test('redirects an unauthenticated visitor from a protected route to login', async ({ page }) => {
    await page.goto('/dashboard')
    await expect(page).toHaveURL(/\/login/)
  })

  test('lets an authenticated user open a protected route directly', async ({ page }) => {
    await seedAuthenticated(page)
    await page.goto('/dashboard')
    await expect(page.getByRole('heading', { name: 'Dashboard' })).toBeVisible()
  })

  test('logs out from the user menu and clears the session', async ({ page }) => {
    await seedAuthenticated(page)
    await page.goto('/dashboard')
    await expect(page.getByRole('heading', { name: 'Dashboard' })).toBeVisible()

    // Open the avatar user menu in the header and choose "Log out".
    await page.locator('header button.relative.h-10.w-10').click()
    await page.getByRole('menuitem', { name: 'Log out' }).click()

    await expect(page).toHaveURL(/\/login/)
    const token = await page.evaluate(() => localStorage.getItem('accessToken'))
    expect(token).toBeNull()
    const state = await page.evaluate(() => localStorage.getItem('auth-storage'))
    expect(JSON.parse(state || '{}')?.state?.isAuthenticated).toBe(false)
  })

  test('demo mode accepts the seeded demo account and stores a demo token', async ({ page }) => {
    await mockBackend(page, { demoMode: true })
    await loginAs(page, 'admin', 'Admin@123')

    const token = await page.evaluate(() => localStorage.getItem('accessToken'))
    expect(token).toBe('demo-token')
    const state = await page.evaluate(() => localStorage.getItem('auth-storage'))
    expect(JSON.parse(state || '{}')?.state?.isDemoMode).toBe(true)
  })

  test('demo mode rejects an unknown account with a helpful message', async ({ page }) => {
    await mockBackend(page, { demoMode: true })
    await page.goto('/login')
    await page.getByLabel('Username').fill('nobody')
    await page.getByLabel('Password').fill('WrongPass123')
    await page.getByRole('button', { name: 'Sign in' }).click()

    await expect(page.getByText(/Invalid username or password/i)).toBeVisible()
    await expect(page).toHaveURL(/\/login/)
  })

  test('refreshes the access token when an API call returns 401', async ({ page }) => {
    let unreadCalls = 0
    let refreshCalls = 0

    await mockBackend(page, {
      overrides: {
        // First call fails with 401; the retry after refresh succeeds.
        'GET **/api/v1/notifications/unread-count': (route) => {
          unreadCalls += 1
          if (unreadCalls === 1) {
            return route.fulfill({
              status: 401,
              contentType: 'application/json',
              body: JSON.stringify({ timestamp: new Date().toISOString(), status: 401, error: 'Unauthorized', message: 'Token expired', errorCode: 'TOKEN_EXPIRED', path: '/api/v1/notifications/unread-count' }),
            })
          }
          return route.fulfill({
            status: 200,
            contentType: 'application/json',
            body: JSON.stringify({ success: true, message: 'Success', data: { count: 2 } }),
          })
        },
        'POST **/api/v1/auth/refresh?*': (route) => {
          refreshCalls += 1
          return route.fulfill({
            status: 200,
            contentType: 'application/json',
            body: JSON.stringify({
              success: true,
              message: 'Token refreshed',
              data: { accessToken: 'e2e.refreshed.token', refreshToken: 'e2e.refreshed.refresh' },
            }),
          })
        },
      },
    })

    await seedAuthenticated(page)
    await page.goto('/dashboard')
    // Sidebar fires the unread-count request; wait for the refresh flow to settle.
    await expect(async () => {
      expect(refreshCalls).toBeGreaterThanOrEqual(1)
    }).toPass({ timeout: 10_000 })

    const storedToken = await page.evaluate(() => localStorage.getItem('accessToken'))
    expect(storedToken).toBe('e2e.refreshed.token')
  })
})
