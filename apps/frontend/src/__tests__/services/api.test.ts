import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { apiClient, TokenManager } from '@/services/api'
import type { EmployeeCreateRequest, EmployeeFilters } from '@/types'

// The ApiClient class is not exported — only the shared `apiClient` singleton.
// It resolves its base URL from `import.meta.env.VITE_API_BASE_URL`, which is
// unset under test, so it falls back to http://localhost:8080/api/v1.
const BASE_URL = 'http://localhost:8080/api/v1'

interface MockResponse {
  ok: boolean
  status: number
  json: ReturnType<typeof vi.fn>
}

function jsonResponse(body: unknown, ok = true, status = 200): MockResponse {
  return {
    ok,
    status,
    json: vi.fn().mockResolvedValue(body),
  }
}

// Craft a JWT-shaped string with a chosen `exp` (seconds since epoch).
function makeToken(exp: number): string {
  const header = btoa(JSON.stringify({ alg: 'none', typ: 'JWT' }))
  const payload = btoa(JSON.stringify({ exp }))
  return `${header}.${payload}.signature`
}

describe('TokenManager', () => {
  beforeEach(() => {
    localStorage.clear()
  })

  it('stores access and refresh tokens', () => {
    TokenManager.setTokens('access-1', 'refresh-1')
    expect(localStorage.getItem('accessToken')).toBe('access-1')
    expect(localStorage.getItem('refreshToken')).toBe('refresh-1')
    expect(TokenManager.getAccessToken()).toBe('access-1')
    expect(TokenManager.getRefreshToken()).toBe('refresh-1')
  })

  it('clears both tokens', () => {
    TokenManager.setTokens('access-1', 'refresh-1')
    TokenManager.clearTokens()
    expect(localStorage.getItem('accessToken')).toBeNull()
    expect(localStorage.getItem('refreshToken')).toBeNull()
    expect(TokenManager.getAccessToken()).toBeNull()
    expect(TokenManager.getRefreshToken()).toBeNull()
  })

  it('reports not authenticated when no token exists', () => {
    expect(TokenManager.isAuthenticated()).toBe(false)
  })

  it('reports authenticated for a token that has not expired', () => {
    const future = Math.floor(Date.now() / 1000) + 3600
    localStorage.setItem('accessToken', makeToken(future))
    expect(TokenManager.isAuthenticated()).toBe(true)
  })

  it('reports not authenticated for an expired token', () => {
    const past = Math.floor(Date.now() / 1000) - 3600
    localStorage.setItem('accessToken', makeToken(past))
    expect(TokenManager.isAuthenticated()).toBe(false)
  })

  it('reports not authenticated for a malformed token', () => {
    localStorage.setItem('accessToken', 'not-a-real-jwt')
    expect(TokenManager.isAuthenticated()).toBe(false)
  })
})

describe('ApiClient.request', () => {
  beforeEach(() => {
    localStorage.clear()
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('attaches the Authorization header when a token is present', async () => {
    TokenManager.setTokens('test-token', 'refresh-token')
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse({ success: true, data: { id: 1 } }))
    vi.stubGlobal('fetch', fetchMock)

    const result = await apiClient.getEmployee(1)

    expect(fetchMock).toHaveBeenCalledTimes(1)
    const [url, init] = fetchMock.mock.calls[0] as [string, RequestInit]
    expect(url).toBe(`${BASE_URL}/employees/1`)
    expect((init.headers as Record<string, string>).Authorization).toBe('Bearer test-token')
    expect(result.data.id).toBe(1)
  })

  it('omits the Authorization header when no token exists', async () => {
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse({ success: true, data: [] }))
    vi.stubGlobal('fetch', fetchMock)

    await apiClient.getManagers()

    const [, init] = fetchMock.mock.calls[0] as [string, RequestInit]
    expect((init.headers as Record<string, string>).Authorization).toBeUndefined()
  })

  it('refreshes the token on 401 and retries the original request', async () => {
    TokenManager.setTokens('expired-token', 'refresh-token')
    const fetchMock = vi.fn()
      .mockImplementationOnce(() => Promise.resolve(jsonResponse({ message: 'Unauthorized' }, false, 401)))
      .mockImplementationOnce(() => Promise.resolve(jsonResponse({
        success: true,
        data: { accessToken: 'new-token', refreshToken: 'new-refresh' },
      })))
      .mockImplementationOnce(() => Promise.resolve(jsonResponse({ success: true, data: { id: 7 } })))
    vi.stubGlobal('fetch', fetchMock)

    const result = await apiClient.getEmployee(7)

    expect(fetchMock).toHaveBeenCalledTimes(3)
    // First call: original request → 401.
    expect(fetchMock.mock.calls[0][0]).toBe(`${BASE_URL}/employees/7`)
    // Second call: refresh request with the refresh token.
    expect(fetchMock.mock.calls[1][0]).toBe(`${BASE_URL}/auth/refresh?refreshToken=refresh-token`)
    // Third call: retried request with the freshly issued token.
    expect(fetchMock.mock.calls[2][0]).toBe(`${BASE_URL}/employees/7`)
    const retryInit = fetchMock.mock.calls[2][1] as RequestInit
    expect((retryInit.headers as Record<string, string>).Authorization).toBe('Bearer new-token')
    // New tokens persisted.
    expect(TokenManager.getAccessToken()).toBe('new-token')
    expect(TokenManager.getRefreshToken()).toBe('new-refresh')
    expect(result.data.id).toBe(7)
  })

  it('clears tokens and throws the original 401 when refresh fails', async () => {
    TokenManager.setTokens('expired-token', 'refresh-token')
    const fetchMock = vi.fn()
      .mockImplementationOnce(() => Promise.resolve(jsonResponse({ message: 'Unauthorized' }, false, 401)))
      .mockImplementationOnce(() => Promise.resolve(jsonResponse({ message: 'Invalid refresh token' }, false, 400)))
    vi.stubGlobal('fetch', fetchMock)

    await expect(apiClient.getEmployee(1)).rejects.toMatchObject({ status: 401, message: 'Unauthorized' })
    expect(TokenManager.getAccessToken()).toBeNull()
    expect(TokenManager.getRefreshToken()).toBeNull()
  })

  it('throws a structured error when the API responds with a non-401 error', async () => {
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse({
      message: 'Employee not found',
      errorCode: 'EMPLOYEE_NOT_FOUND',
    }, false, 404))
    vi.stubGlobal('fetch', fetchMock)

    await expect(apiClient.getEmployee(999)).rejects.toMatchObject({
      status: 404,
      message: 'Employee not found',
      errorCode: 'EMPLOYEE_NOT_FOUND',
    })
  })

  it('falls back to defaults when the error response body is not JSON', async () => {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: false,
      status: 500,
      json: vi.fn().mockRejectedValue(new SyntaxError('Unexpected token')),
    })
    vi.stubGlobal('fetch', fetchMock)

    await expect(apiClient.getEmployee(1)).rejects.toMatchObject({
      status: 500,
      message: 'Request failed',
      errorCode: 'UNKNOWN_ERROR',
    })
  })

  it('propagates network errors from fetch', async () => {
    const fetchMock = vi.fn().mockRejectedValue(new TypeError('Network request failed'))
    vi.stubGlobal('fetch', fetchMock)

    await expect(apiClient.getEmployee(1)).rejects.toThrow('Network request failed')
  })
})

describe('ApiClient.login', () => {
  beforeEach(() => {
    localStorage.clear()
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('posts credentials and stores tokens on success', async () => {
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse({
      success: true,
      message: 'Login successful',
      data: {
        accessToken: 'access-token',
        refreshToken: 'refresh-token',
        tokenType: 'Bearer',
        expiresIn: 3600,
        user: { id: 1, username: 'admin', email: 'admin@thdc.co.in', employeeId: null, roles: ['ADMIN'] },
      },
    }))
    vi.stubGlobal('fetch', fetchMock)

    const result = await apiClient.login({ username: 'admin', password: 'Admin@123' })

    expect(fetchMock).toHaveBeenCalledTimes(1)
    const [url, init] = fetchMock.mock.calls[0] as [string, RequestInit]
    expect(url).toBe(`${BASE_URL}/auth/login`)
    expect(init.method).toBe('POST')
    expect((init.headers as Record<string, string>)['Content-Type']).toBe('application/json')
    expect(JSON.parse(init.body as string)).toEqual({ username: 'admin', password: 'Admin@123' })

    expect(TokenManager.getAccessToken()).toBe('access-token')
    expect(TokenManager.getRefreshToken()).toBe('refresh-token')
    expect(result.data.user.username).toBe('admin')
  })

  it('throws when the server rejects the credentials', async () => {
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse({ message: 'Invalid credentials' }, false, 401))
    vi.stubGlobal('fetch', fetchMock)

    await expect(apiClient.login({ username: 'bad', password: 'wrong' }))
      .rejects.toMatchObject({ status: 401, message: 'Invalid credentials' })
    expect(TokenManager.getAccessToken()).toBeNull()
  })
})

describe('ApiClient.getEmployees', () => {
  beforeEach(() => {
    localStorage.clear()
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('builds the query string from the provided filters', async () => {
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse({
      success: true,
      data: { content: [], pageNumber: 2, pageSize: 10, totalElements: 0, totalPages: 0, first: false, last: true, empty: true },
    }))
    vi.stubGlobal('fetch', fetchMock)

    const filters: EmployeeFilters = {
      search: 'john',
      departmentId: 5,
      designationId: 3,
      status: 'ACTIVE',
      employmentType: 'PERMANENT',
      managerId: 2,
      page: 2,
      size: 10,
      sortBy: 'firstName',
      sortDir: 'desc',
    }
    await apiClient.getEmployees(filters)

    const [url] = fetchMock.mock.calls[0] as [string]
    const parsed = new URL(url)
    expect(parsed.pathname).toBe('/api/v1/employees')
    expect(parsed.searchParams.get('page')).toBe('2')
    expect(parsed.searchParams.get('size')).toBe('10')
    expect(parsed.searchParams.get('sortBy')).toBe('firstName')
    expect(parsed.searchParams.get('sortDir')).toBe('desc')
    expect(parsed.searchParams.get('search')).toBe('john')
    expect(parsed.searchParams.get('departmentId')).toBe('5')
    expect(parsed.searchParams.get('designationId')).toBe('3')
    expect(parsed.searchParams.get('status')).toBe('ACTIVE')
    expect(parsed.searchParams.get('employmentType')).toBe('PERMANENT')
    expect(parsed.searchParams.get('managerId')).toBe('2')
  })

  it('uses sensible defaults when no filters are supplied', async () => {
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse({
      success: true,
      data: { content: [], pageNumber: 0, pageSize: 20, totalElements: 0, totalPages: 0, first: true, last: true, empty: true },
    }))
    vi.stubGlobal('fetch', fetchMock)

    await apiClient.getEmployees()

    const [url] = fetchMock.mock.calls[0] as [string]
    const parsed = new URL(url)
    expect(parsed.searchParams.get('page')).toBe('0')
    expect(parsed.searchParams.get('size')).toBe('20')
    expect(parsed.searchParams.get('sortBy')).toBe('id')
    expect(parsed.searchParams.get('sortDir')).toBe('asc')
  })

  it('omits empty-string and null filter values from the query string', async () => {
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse({
      success: true,
      data: { content: [], pageNumber: 0, pageSize: 20, totalElements: 0, totalPages: 0, first: true, last: true, empty: true },
    }))
    vi.stubGlobal('fetch', fetchMock)

    await apiClient.getEmployees({ search: '', departmentId: undefined, status: undefined })

    const [url] = fetchMock.mock.calls[0] as [string]
    expect(url).not.toContain('search=')
    expect(url).not.toContain('departmentId=')
    expect(url).not.toContain('status=')
    const parsed = new URL(url)
    expect(parsed.searchParams.has('search')).toBe(false)
    expect(parsed.searchParams.has('departmentId')).toBe(false)
    expect(parsed.searchParams.has('status')).toBe(false)
  })
})

describe('ApiClient.createEmployee', () => {
  beforeEach(() => {
    localStorage.clear()
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('sends a POST with a JSON body', async () => {
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse({
      success: true,
      data: { employee: { id: 11 }, tempPassword: 'Temp@123' },
    }))
    vi.stubGlobal('fetch', fetchMock)

    const payload: EmployeeCreateRequest = {
      employeeCode: 'EMP001',
      firstName: 'John',
      lastName: 'Doe',
      email: 'john.doe@thdc.co.in',
      gender: 'MALE',
      dateOfJoining: '2024-01-15',
      departmentId: 2,
    }
    await apiClient.createEmployee(payload)

    const [url, init] = fetchMock.mock.calls[0] as [string, RequestInit]
    expect(url).toBe(`${BASE_URL}/employees`)
    expect(init.method).toBe('POST')
    expect((init.headers as Record<string, string>)['Content-Type']).toBe('application/json')
    expect(JSON.parse(init.body as string)).toEqual(payload)
  })

  it('does not set Content-Type when sending FormData', async () => {
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse({
      success: true,
      data: { employeeId: 1, faceRegistered: true },
    }))
    vi.stubGlobal('fetch', fetchMock)

    const file = new File(['fake-image-bytes'], 'face.jpg', { type: 'image/jpeg' })
    await apiClient.enrollFace(1, file)

    const [, init] = fetchMock.mock.calls[0] as [string, RequestInit]
    expect(init.body).toBeInstanceOf(FormData)
    expect((init.headers as Record<string, string>)['Content-Type']).toBeUndefined()
  })
})

describe('ApiClient.logout and getDownloadUrl', () => {
  beforeEach(() => {
    localStorage.clear()
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('logout clears both tokens', async () => {
    TokenManager.setTokens('access-token', 'refresh-token')
    await apiClient.logout()
    expect(TokenManager.getAccessToken()).toBeNull()
    expect(TokenManager.getRefreshToken()).toBeNull()
  })

  it('getDownloadUrl includes the access token when present', () => {
    TokenManager.setTokens('download-token', 'refresh-token')
    const url = apiClient.getDownloadUrl(1, 2)
    expect(url).toContain('/employees/1/documents/2/download')
    expect(url).toContain('token=download-token')
  })

  it('getDownloadUrl omits the token query param when logged out', () => {
    TokenManager.clearTokens()
    const url = apiClient.getDownloadUrl(1, 2)
    expect(url).toContain('/employees/1/documents/2/download')
    expect(url).not.toContain('token=')
  })
})
