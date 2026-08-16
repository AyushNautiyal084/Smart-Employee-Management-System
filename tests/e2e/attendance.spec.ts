import { expect, test, type Page } from '@playwright/test'
import { loginAs, mockBackend, sampleAttendance } from './fixtures/mockApi'

/**
 * Attendance page E2E tests.
 *
 * The check-in/check-out test uses a stateful mock: the attendance list starts
 * without the logged-in user's record, and a POST /attendance check-in adds one
 * so the UI's "Checked in at …" state becomes visible after the query refetch.
 */

const today = () => new Date().toISOString().split('T')[0]

async function openAttendancePage(page: Page): Promise<void> {
  await loginAs(page)
  await page.getByRole('link', { name: 'Attendance' }).click()
  await expect(page.getByRole('heading', { name: 'Attendance' })).toBeVisible()
}

test.describe('Attendance', () => {
  test.beforeEach(async ({ page }) => {
    await mockBackend(page)
  })

  test('shows today’s attendance records in the table', async ({ page }) => {
    await openAttendancePage(page)

    await expect(page.getByText('Rahul Sharma')).toBeVisible()
    await expect(page.getByText('Priya Verma')).toBeVisible()
    await expect(page.getByText('PRESENT')).toBeVisible()
    await expect(page.getByText('LATE')).toBeVisible()
  })

  test('shows the monthly attendance rate from the summary endpoint', async ({ page }) => {
    await openAttendancePage(page)

    await expect(page.getByText('Attendance rate this month: 91%')).toBeVisible()
  })

  test('shows the empty state when no records exist for the date', async ({ page }) => {
    await mockBackend(page, {
      overrides: {
        'GET **/api/v1/attendance?*': (route) =>
          route.fulfill({
            status: 200,
            contentType: 'application/json',
            body: JSON.stringify({
              success: true,
              message: 'Success',
              data: { content: [], pageNumber: 0, pageSize: 100, totalElements: 0, totalPages: 0, first: true, last: true, empty: true },
            }),
          }),
      },
    })

    await openAttendancePage(page)
    await expect(page.getByText('No records for this date')).toBeVisible()
  })

  test('check-in posts to the API and drives the check-out button state', async ({ page }) => {
    // Logged-in user is admin — give them an employeeId so "My Attendance Today"
    // can match a record.
    let myRecord = {
      id: 1000,
      employeeId: 1,
      employeeCode: 'THDC0001',
      employeeName: 'Rahul Sharma',
      departmentName: 'Corporate Planning',
      date: today(),
      checkInTime: null as string | null,
      checkOutTime: null as string | null,
      status: 'PRESENT',
      workingHours: 0,
      isLate: false,
    }

    await mockBackend(page, {
      overrides: {
        'POST **/api/v1/auth/login': (route) =>
          route.fulfill({
            status: 200,
            contentType: 'application/json',
            body: JSON.stringify({
              success: true,
              message: 'Success',
              data: {
                accessToken: 'e2e.access.token',
                refreshToken: 'e2e.refresh.token',
                tokenType: 'Bearer',
                expiresIn: 3600,
                user: {
                  id: 1,
                  username: 'admin',
                  email: 'admin@thdc.co.in',
                  employeeId: 1,
                  firstName: 'Rahul',
                  lastName: 'Sharma',
                  roles: ['ADMIN'],
                },
              },
            }),
          }),
        'GET **/api/v1/attendance?*': (route) =>
          route.fulfill({
            status: 200,
            contentType: 'application/json',
            body: JSON.stringify({
              success: true,
              message: 'Success',
              data: {
                content: [...(sampleAttendance as unknown as object[]), myRecord],
                pageNumber: 0,
                pageSize: 100,
                totalElements: 3,
                totalPages: 1,
                first: true,
                last: true,
                empty: false,
              },
            }),
          }),
        'POST **/api/v1/attendance': (route) => {
          const body = route.request().postDataJSON()
          if (body?.checkInTime) myRecord = { ...myRecord, checkInTime: body.checkInTime }
          if (body?.checkOutTime) myRecord = { ...myRecord, checkOutTime: body.checkOutTime }
          return route.fulfill({
            status: 200,
            contentType: 'application/json',
            body: JSON.stringify({ success: true, message: 'Success', data: myRecord }),
          })
        },
      },
    })

    await openAttendancePage(page)

    const checkInButton = page.getByRole('button', { name: 'Check In' })
    const checkOutButton = page.getByRole('button', { name: 'Check Out' })

    await expect(checkInButton).toBeEnabled()
    await expect(checkOutButton).toBeDisabled()

    await checkInButton.click()

    await expect(checkInButton).toBeDisabled()
    await expect(checkOutButton).toBeEnabled()
    await expect(page.getByText(/Checked in at/)).toBeVisible()

    await checkOutButton.click()
    await expect(checkOutButton).toBeDisabled()
  })

  test('records table lists date, status and hours for each entry', async ({ page }) => {
    await openAttendancePage(page)

    const firstRow = page.getByText('Rahul Sharma').locator('..')
    await expect(firstRow).toContainText(today())
    await expect(firstRow).toContainText('09:02:00')
    await expect(firstRow).toContainText('8.5h')
  })
})
