import { expect, test, type Page } from '@playwright/test'
import { loginAs, mockBackend, sampleEmployees } from './fixtures/mockApi'

/**
 * Employee directory / CRUD E2E tests (admin role).
 */

async function openEmployeesPage(page: Page): Promise<void> {
  await loginAs(page)
  await page.getByRole('link', { name: /Employees/ }).first().click()
  await expect(page.getByRole('heading', { name: 'Employees' })).toBeVisible()
}

/** Picks a Radix Select option: `comboboxIndex` is the Nth `role=combobox` on the page. */
async function selectOption(page: Page, comboboxIndex: number, optionName: string): Promise<void> {
  await page.locator('button[role="combobox"]').nth(comboboxIndex).click()
  await page.getByRole('option', { name: optionName }).click()
}

test.describe('Employees', () => {
  test.beforeEach(async ({ page }) => {
    await mockBackend(page)
  })

  test('lists employees returned by the API', async ({ page }) => {
    await openEmployeesPage(page)

    for (const emp of sampleEmployees as unknown as { employeeCode: string; fullName: string }[]) {
      await expect(page.getByText(emp.employeeCode)).toBeVisible()
      await expect(page.getByText(emp.fullName)).toBeVisible()
    }
    await expect(page.getByText('2 employees')).toBeVisible()
  })

  test('shows an empty state when there are no employees', async ({ page }) => {
    await mockBackend(page, {
      overrides: {
        'GET **/api/v1/employees?*': (route) =>
          route.fulfill({
            status: 200,
            contentType: 'application/json',
            body: JSON.stringify({
              success: true,
              message: 'Success',
              data: { content: [], pageNumber: 0, pageSize: 10, totalElements: 0, totalPages: 0, first: true, last: true, empty: true },
            }),
          }),
      },
    })
    await openEmployeesPage(page)
    await expect(page.getByText('No employees found')).toBeVisible()
  })

  test('search box forwards the search term to the API', async ({ page }) => {
    let capturedSearch: string | null = null
    await mockBackend(page, {
      overrides: {
        'GET **/api/v1/employees?*': (route) => {
          capturedSearch = new URL(route.request().url()).searchParams.get('search')
          return route.fulfill({
            status: 200,
            contentType: 'application/json',
            body: JSON.stringify({
              success: true,
              message: 'Success',
              data: { content: [], pageNumber: 0, pageSize: 10, totalElements: 0, totalPages: 0, first: true, last: true, empty: true },
            }),
          })
        },
      },
    })

    await openEmployeesPage(page)
    await page.getByPlaceholder('Search by name, code, or email...').fill('rahul')

    await expect(async () => {
      expect(capturedSearch).toBe('rahul')
    }).toPass({ timeout: 5_000 })
  })

  test('validates required fields on the create form', async ({ page }) => {
    await openEmployeesPage(page)
    await page.getByRole('link', { name: 'Add Employee' }).click()
    await expect(page.getByRole('heading', { name: 'Add New Employee' })).toBeVisible()

    await page.getByRole('button', { name: 'Create Employee' }).click()

    await expect(page.getByText('Employee code is required')).toBeVisible()
    await expect(page.getByText('First name is required')).toBeVisible()
    await expect(page.getByText('Last name is required')).toBeVisible()
    await expect(page.getByText('Invalid email address')).toBeVisible()
    await expect(page.getByText('Department is required')).toBeVisible()
    await expect(page.getByText('Designation is required')).toBeVisible()
    await expect(page.getByText('Date of joining is required')).toBeVisible()
  })

  test('creates an employee and shows the temporary password', async ({ page }) => {
    await openEmployeesPage(page)
    await page.getByRole('link', { name: 'Add Employee' }).click()
    await expect(page.getByRole('heading', { name: 'Add New Employee' })).toBeVisible()

    await page.getByLabel('Employee Code *').fill('THDC0100')
    await page.getByLabel('First Name *').fill('Test')
    await page.getByLabel('Last Name *').fill('User')
    await page.getByLabel('Email *').fill('test.user@thdc.co.in')
    await selectOption(page, 0, 'Male')
    await selectOption(page, 1, 'Finance')
    await selectOption(page, 2, 'Accountant')
    await page.getByLabel('Date of Joining *').fill('2024-01-15')
    await selectOption(page, 4, 'Contract')

    await page.getByRole('button', { name: 'Create Employee' }).click()

    await expect(page.getByRole('heading', { name: 'Employee Created' })).toBeVisible()
    await expect(page.getByText('Temp@12345')).toBeVisible()
  })

  test('edit form is pre-filled and updates persist', async ({ page }) => {
    await openEmployeesPage(page)
    await page.goto('/employees/1/edit')
    await expect(page.getByRole('heading', { name: 'Edit Employee' })).toBeVisible()

    await expect(page.getByLabel('Employee Code *')).toHaveValue('THDC0001')
    await expect(page.getByLabel('First Name *')).toHaveValue('Rahul')
    await expect(page.getByLabel('Last Name *')).toHaveValue('Sharma')
    await expect(page.getByLabel('Email *')).toHaveValue('rahul.sharma@thdc.co.in')

    await page.getByLabel('First Name *').fill('Rahul Kumar')
    await page.getByRole('button', { name: 'Update Employee' }).click()

    await expect(page).toHaveURL(/\/employees$/)
  })

  test('deletes an employee after confirmation', async ({ page }) => {
    await openEmployeesPage(page)

    let deleted = false
    // Register a focused route AFTER mockBackend so it takes precedence (LIFO).
    await page.route('**/api/v1/employees/1', (route) => {
      if (route.request().method() === 'DELETE') {
        deleted = true
        return route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ success: true, message: 'Employee deleted', data: null }) })
      }
      return route.fallback()
    })

    await page.on('dialog', (dialog) => dialog.accept())
    // Open the row actions and choose Delete.
    await page.getByText('THDC0001').locator('..').getByRole('button').click()
    await page.getByRole('menuitem', { name: 'Delete' }).click()

    await expect(async () => {
      expect(deleted).toBe(true)
    }).toPass({ timeout: 5_000 })
  })

  test('deactivate is available from the row actions', async ({ page }) => {
    await openEmployeesPage(page)

    let deactivated = false
    await page.route('**/api/v1/employees/1/deactivate', (route) => {
      deactivated = true
      return route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ success: true, message: 'Employee deactivated', data: null }) })
    })

    await page.on('dialog', (dialog) => dialog.accept())
    await page.getByText('THDC0001').locator('..').getByRole('button').click()
    await page.getByRole('menuitem', { name: 'Deactivate' }).click()

    await expect(async () => {
      expect(deactivated).toBe(true)
    }).toPass({ timeout: 5_000 })
  })
})
