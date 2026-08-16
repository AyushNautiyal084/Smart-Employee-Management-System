import { expect, test, type Page } from '@playwright/test'
import { loginAs, mockBackend } from './fixtures/mockApi'

/**
 * Leave management E2E tests (apply, balance, my requests, approvals).
 */

const futureDate = (daysAhead: number) => {
  const d = new Date()
  d.setDate(d.getDate() + daysAhead)
  return d.toISOString().split('T')[0]
}

async function openLeavePage(page: Page): Promise<void> {
  await loginAs(page)
  await page.getByRole('link', { name: 'Leave Management' }).click()
  await expect(page.getByRole('heading', { name: 'Leave Management' })).toBeVisible()
}

async function fillApplyForm(page: Page, startDate: string, endDate: string, reason = 'Family function'): Promise<void> {
  const dateInputs = page.locator('input[type="date"]')
  await dateInputs.nth(0).fill(startDate)
  await dateInputs.nth(1).fill(endDate)
  await page.getByPlaceholder('e.g. Family function').fill(reason)
}

test.describe('Leave Management', () => {
  test.beforeEach(async ({ page }) => {
    await mockBackend(page)
  })

  test('shows the apply form on the default tab', async ({ page }) => {
    await openLeavePage(page)

    await expect(page.getByText('Apply for Leave')).toBeVisible()
    await expect(page.getByText('Leave Type *')).toBeVisible()
    await expect(page.getByRole('button', { name: 'Submit Application' })).toBeVisible()
  })

  test('validates required dates on the apply form', async ({ page }) => {
    await openLeavePage(page)

    await page.getByRole('button', { name: 'Submit Application' }).click()
    await expect(page.getByText('Start date and end date are required.')).toBeVisible()
  })

  test('rejects a start date after the end date', async ({ page }) => {
    await openLeavePage(page)

    await fillApplyForm(page, futureDate(5), futureDate(2))
    await page.getByRole('button', { name: 'Submit Application' }).click()
    await expect(page.getByText('Start date cannot be after end date.')).toBeVisible()
  })

  test('submits a valid leave application and shows a success message', async ({ page }) => {
    await openLeavePage(page)

    await fillApplyForm(page, futureDate(1), futureDate(1), 'Medical appointment')
    await page.getByRole('button', { name: 'Submit Application' }).click()

    await expect(page.getByText('Leave request submitted successfully!')).toBeVisible()
  })

  test('shows leave balances on the Balance tab', async ({ page }) => {
    await openLeavePage(page)

    await page.getByRole('tab', { name: 'Balance' }).click()

    await expect(page.getByText('Casual Leave', { exact: true }).first()).toBeVisible()
    await expect(page.getByText('Earned Leave', { exact: true }).first()).toBeVisible()
    await expect(page.getByText('Sick Leave', { exact: true }).first()).toBeVisible()
    // Balance details table.
    await expect(page.getByRole('heading', { name: 'Balance Details' })).toBeVisible()
  })

  test('lists my requests and cancels a pending one', async ({ page }) => {
    await openLeavePage(page)

    let cancelled = false
    await page.route('**/api/v1/leave/requests/501/cancel?*', (route) => {
      cancelled = true
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ success: true, message: 'Leave cancelled', data: null }),
      })
    })
    await page.route('**/api/v1/leave/requests/501/cancel', (route) => {
      cancelled = true
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ success: true, message: 'Leave cancelled', data: null }),
      })
    })

    await page.getByRole('tab', { name: 'My Leaves' }).click()
    await expect(page.getByRole('heading', { name: 'My Leave Requests' })).toBeVisible()
    await expect(page.getByText('Casual Leave')).toBeVisible()
    await expect(page.getByText('PENDING')).toBeVisible()
    await expect(page.getByText('Family function')).toBeVisible()

    await page.on('dialog', (dialog) => dialog.accept())
    await page.getByRole('button', { name: 'Cancel' }).click()

    await expect(async () => {
      expect(cancelled).toBe(true)
    }).toPass({ timeout: 5_000 })
  })

  test('approves a pending request through the dialog', async ({ page }) => {
    await openLeavePage(page)

    let approved: { approvalRemarks?: string } | null = null
    await page.route('**/api/v1/leave/requests/501/approve', (route) => {
      approved = route.request().postDataJSON()
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ success: true, message: 'Leave approved', data: null }),
      })
    })

    await page.getByRole('tab', { name: 'Approvals' }).click()
    await expect(page.getByRole('heading', { name: 'Pending Approvals' })).toBeVisible()
    await expect(page.getByText('Rahul Sharma')).toBeVisible()

    await page.getByRole('button', { name: 'Approve' }).click()
    const dialog = page.getByRole('dialog')
    await expect(dialog.getByRole('heading', { name: 'Approve Leave Request' })).toBeVisible()

    await dialog.getByPlaceholder('Optional remarks...').fill('Looks good')
    await dialog.getByRole('button', { name: 'Approve' }).click()

    await expect(dialog).toBeHidden()
    await expect(async () => {
      expect(approved?.approvalRemarks).toBe('Looks good')
    }).toPass({ timeout: 5_000 })
  })

  test('reject requires a reason before it can be submitted', async ({ page }) => {
    await openLeavePage(page)

    let rejected: { rejectionReason?: string } | null = null
    await page.route('**/api/v1/leave/requests/501/reject', (route) => {
      rejected = route.request().postDataJSON()
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ success: true, message: 'Leave rejected', data: null }),
      })
    })

    await page.getByRole('tab', { name: 'Approvals' }).click()
    await page.getByRole('button', { name: 'Reject' }).click()

    const dialog = page.getByRole('dialog')
    const rejectSubmit = dialog.getByRole('button', { name: 'Reject' })
    await expect(rejectSubmit).toBeDisabled()

    await dialog.getByPlaceholder('Please provide a reason for rejection').fill('Headcount constraints')
    await expect(rejectSubmit).toBeEnabled()
    await rejectSubmit.click()

    await expect(dialog).toBeHidden()
    await expect(async () => {
      expect(rejected?.rejectionReason).toBe('Headcount constraints')
    }).toPass({ timeout: 5_000 })
  })
})
