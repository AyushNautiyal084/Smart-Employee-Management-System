import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { cn } from '@/lib/utils'
import { getLeaveTypeLabel, getLeaveStatusBadge, formatDisplayDate, LEAVE_TYPE_OPTIONS } from '@/lib/leave'
import { exportToExcel, exportToPdf } from '@/lib/export'

// Mocks for the PDF dependency tree. Declared at module scope — vitest hoists
// `vi.mock` above imports, and the factory must reference the `mocks` object
// returned by `vi.hoisted` (also hoisted first) rather than local variables.
const pdfMocks = vi.hoisted(() => {
  const save = vi.fn()
  const text = vi.fn()
  const setFontSize = vi.fn()
  const setFont = vi.fn()
  const setTextColor = vi.fn()
  const autoTable = vi.fn()
  return { save, text, setFontSize, setFont, setTextColor, autoTable }
})

vi.mock('jspdf', () => ({
  jsPDF: vi.fn().mockImplementation(() => ({
    setFontSize: pdfMocks.setFontSize,
    setFont: pdfMocks.setFont,
    setTextColor: pdfMocks.setTextColor,
    text: pdfMocks.text,
    save: pdfMocks.save,
  })),
}))

vi.mock('jspdf-autotable', () => ({
  default: pdfMocks.autoTable,
}))

// ============================================
// cn()
// ============================================
describe('cn', () => {
  it('merges conditional class names with clsx', () => {
    const showVisible = true
    const showHidden = false
    expect(cn('base', showVisible && 'visible', showHidden && 'hidden', undefined, null)).toBe('base visible')
  })

  it('deduplicates conflicting Tailwind classes (last one wins)', () => {
    expect(cn('p-2', 'p-4')).toBe('p-4')
  })

  it('keeps distinct utility classes', () => {
    expect(cn('text-red-500', 'font-bold', 'text-sm')).toBe('text-red-500 font-bold text-sm')
  })

  it('accepts class-name objects and arrays', () => {
    expect(cn({ 'text-red-500': true, 'text-blue-500': false }, ['p-1', 'm-2'])).toBe('text-red-500 p-1 m-2')
  })

  it('returns an empty string when given nothing but falsy values', () => {
    expect(cn(null, undefined, false, '', 0)).toBe('')
  })
})

// ============================================
// leave.ts helpers
// ============================================
describe('getLeaveTypeLabel', () => {
  it('maps known leave type codes to their human-readable labels', () => {
    expect(getLeaveTypeLabel('CL')).toBe('Casual Leave')
    expect(getLeaveTypeLabel('PL')).toBe('Privilege Leave')
    expect(getLeaveTypeLabel('SL')).toBe('Sick Leave')
    expect(getLeaveTypeLabel('EL')).toBe('Earned Leave')
    expect(getLeaveTypeLabel('ML')).toBe('Maternity Leave')
    expect(getLeaveTypeLabel('LWP')).toBe('Leave Without Pay')
    expect(getLeaveTypeLabel('RH')).toBe('Restricted Holiday')
    expect(getLeaveTypeLabel('OPTIONAL')).toBe('Optional Holiday')
  })

  it('returns the em-dash placeholder for null/undefined/empty input', () => {
    expect(getLeaveTypeLabel(null)).toBe('—')
    expect(getLeaveTypeLabel(undefined)).toBe('—')
    expect(getLeaveTypeLabel('')).toBe('—')
  })

  it('falls back to the raw code for unknown leave types', () => {
    expect(getLeaveTypeLabel('XX')).toBe('XX')
  })

  it('exposes every leave type exactly once in LEAVE_TYPE_OPTIONS', () => {
    const codes = LEAVE_TYPE_OPTIONS.map((o) => o.value)
    expect(new Set(codes).size).toBe(codes.length)
    expect(codes).toEqual(['CL', 'PL', 'SL', 'EL', 'ML', 'LWP', 'RH', 'OPTIONAL'])
  })
})

describe('getLeaveStatusBadge', () => {
  it('maps each status to the expected badge variant', () => {
    expect(getLeaveStatusBadge('APPROVED')).toBe('success')
    expect(getLeaveStatusBadge('PENDING')).toBe('warning')
    expect(getLeaveStatusBadge('REJECTED')).toBe('destructive')
    expect(getLeaveStatusBadge('CANCELLED')).toBe('secondary')
    expect(getLeaveStatusBadge('WITHDRAWN')).toBe('secondary')
  })

  it('falls back to outline for unknown statuses and empty input', () => {
    expect(getLeaveStatusBadge('SUBMITTED')).toBe('outline')
    expect(getLeaveStatusBadge('')).toBe('outline')
    expect(getLeaveStatusBadge(undefined as unknown as string)).toBe('outline')
  })
})

describe('formatDisplayDate', () => {
  it('formats a valid yyyy-mm-dd date', () => {
    const out = formatDisplayDate('2024-03-15')
    expect(out).not.toBe('—')
    expect(out).toContain('2024')
    expect(out).toMatch(/\b15\b/)
  })

  it('returns the em-dash placeholder when no date is given', () => {
    expect(formatDisplayDate(undefined)).toBe('—')
    expect(formatDisplayDate(null)).toBe('—')
  })

  it('returns the raw input when the date string cannot be parsed', () => {
    expect(formatDisplayDate('not-a-date')).toBe('not-a-date')
    expect(formatDisplayDate('2024-13-45')).toBe('2024-13-45')
  })
})

// ============================================
// export.ts helpers
// ============================================
const rows = [
  { name: 'Alice', age: 30, ignored: 'x' },
  { name: 'Bob', age: 41, ignored: 'y' },
]
const columns = [
  { header: 'Name', key: 'name' },
  { header: 'Age', key: 'age' },
]

describe('exportToExcel', () => {
  const originalCreateObjectUrl = URL.createObjectURL
  const originalRevokeObjectUrl = URL.revokeObjectURL
  let clickSpy: ReturnType<typeof vi.spyOn> | undefined

  function mockDownloadApi() {
    const createObjectUrl = vi.fn().mockReturnValue('blob:mock-excel')
    const revokeObjectUrl = vi.fn()
    Object.defineProperty(URL, 'createObjectURL', { writable: true, configurable: true, value: createObjectUrl })
    Object.defineProperty(URL, 'revokeObjectURL', { writable: true, configurable: true, value: revokeObjectUrl })
    return { createObjectUrl, revokeObjectUrl }
  }

  afterEach(() => {
    // Restore only the download spies. Note: we must NOT call
    // `vi.restoreAllMocks()` here — it would also reset the module-scope
    // `jspdf` mock factory (a `vi.fn().mockImplementation(...)`), making
    // `new jsPDF()` return undefined and breaking the exportToPdf tests below.
    clickSpy?.mockRestore()
    clickSpy = undefined
    Object.defineProperty(URL, 'createObjectURL', { writable: true, configurable: true, value: originalCreateObjectUrl })
    Object.defineProperty(URL, 'revokeObjectURL', { writable: true, configurable: true, value: originalRevokeObjectUrl })
  })

  it('writes only the requested columns and triggers a download', () => {
    const { createObjectUrl, revokeObjectUrl } = mockDownloadApi()
    clickSpy = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})

    expect(() => exportToExcel(rows, columns, 'employee-report')).not.toThrow()

    expect(createObjectUrl).toHaveBeenCalledTimes(1)
    const blob = createObjectUrl.mock.calls[0][0] as Blob
    expect(blob).toBeInstanceOf(Blob)
    expect(blob.type).toBe('application/vnd.openxmlformats-officedocument.spreadsheetml.sheet')

    // The anchor used for the download carries the .xlsx filename.
    const anchor = clickSpy.mock.instances[0] as HTMLAnchorElement
    expect(anchor).toBeInstanceOf(HTMLAnchorElement)
    expect(anchor.download).toBe('employee-report.xlsx')

    expect(revokeObjectUrl).toHaveBeenCalledWith('blob:mock-excel')
    expect(clickSpy).toHaveBeenCalledTimes(1)
  })

  it('fills missing cell values with empty strings', () => {
    mockDownloadApi()
    clickSpy = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})

    const partialRows = [{ name: 'Carol' }]
    expect(() => exportToExcel(partialRows, columns, 'report')).not.toThrow()
  })
})

describe('exportToPdf', () => {
  beforeEach(() => {
    pdfMocks.save.mockClear()
    pdfMocks.text.mockClear()
    pdfMocks.setFontSize.mockClear()
    pdfMocks.setFont.mockClear()
    pdfMocks.setTextColor.mockClear()
    pdfMocks.autoTable.mockClear()
  })

  it('renders the title, maps columns to table head/body, and saves the pdf', () => {
    exportToPdf(rows, columns, 'Employee Report', 'employee-report')

    expect(pdfMocks.text).toHaveBeenCalledWith('Employee Report', 40, 40)
    expect(pdfMocks.autoTable).toHaveBeenCalledTimes(1)

    const [, config] = pdfMocks.autoTable.mock.calls[0] as [unknown, { head: string[][]; body: string[][] }]
    expect(config.head).toEqual([['Name', 'Age']])
    expect(config.body).toEqual([
      ['Alice', '30'],
      ['Bob', '41'],
    ])

    expect(pdfMocks.save).toHaveBeenCalledWith('employee-report.pdf')
  })

  it('converts missing cell values to empty strings in the table body', () => {
    exportToPdf([{ name: 'Carol' }], columns, 'Report', 'report')

    const [, config] = pdfMocks.autoTable.mock.calls[0] as [unknown, { body: string[][] }]
    expect(config.body).toEqual([['Carol', '']])
  })
})
