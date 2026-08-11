import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { apiClient } from '@/services/api'
import type {
  Employee,
  EmployeeCreateRequest,
  EmployeeCreateResponse,
  EmployeeFilters,
  PagedResponse,
  StatusChangeRequest,
} from '@/types'

export const employeeKeys = {
  all: ['employees'] as const,
  lists: () => [...employeeKeys.all, 'list'] as const,
  list: (filters: EmployeeFilters) => [...employeeKeys.lists(), filters] as const,
  details: () => [...employeeKeys.all, 'detail'] as const,
  detail: (id: number) => [...employeeKeys.details(), id] as const,
  managers: () => [...employeeKeys.all, 'managers'] as const,
}

// ============================================
// Queries
// ============================================

/** Fetch employees with optional combined filters + server-side pagination. */
export function useEmployees(filters: EmployeeFilters = {}) {
  return useQuery({
    queryKey: employeeKeys.list(filters),
    queryFn: () => apiClient.getEmployees(filters),
    select: (res): PagedResponse<Employee> => res.data,
    placeholderData: (prev) => prev,
  })
}

/** Fetch a single employee by ID. */
export function useEmployee(id: number | undefined) {
  return useQuery({
    queryKey: employeeKeys.detail(id as number),
    queryFn: () => apiClient.getEmployee(id as number),
    enabled: id != null,
    select: (res) => res.data,
  })
}

/** Fetch active employees who can be assigned as managers. */
export function useManagers() {
  return useQuery({
    queryKey: employeeKeys.managers(),
    queryFn: () => apiClient.getManagers(),
    select: (res) => res.data,
  })
}

// ============================================
// Mutations
// ============================================

/** Create an employee — also provisions a login account; returns temp password. */
export function useCreateEmployee() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (data: EmployeeCreateRequest) => apiClient.createEmployee(data),
    onSuccess: (res) => {
      // Invalidate list + managers so new employee appears as a potential manager
      queryClient.invalidateQueries({ queryKey: employeeKeys.lists() })
      queryClient.invalidateQueries({ queryKey: employeeKeys.managers() })
      return res.data as EmployeeCreateResponse
    },
  })
}

/** Update an existing employee. */
export function useUpdateEmployee() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, data }: { id: number; data: EmployeeCreateRequest }) =>
      apiClient.updateEmployee(id, data),
    onSuccess: (_res, { id }) => {
      queryClient.invalidateQueries({ queryKey: employeeKeys.lists() })
      queryClient.invalidateQueries({ queryKey: employeeKeys.detail(id) })
      queryClient.invalidateQueries({ queryKey: employeeKeys.managers() })
    },
  })
}

/** Soft-delete an employee (status -> TERMINATED). */
export function useDeleteEmployee() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: number) => apiClient.deleteEmployee(id),
    onSuccess: (_res, id) => {
      queryClient.invalidateQueries({ queryKey: employeeKeys.lists() })
      queryClient.invalidateQueries({ queryKey: employeeKeys.detail(id) })
      queryClient.invalidateQueries({ queryKey: employeeKeys.managers() })
    },
  })
}

/** Change an employee's status with transition validation on the server. */
export function useUpdateEmployeeStatus() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, request }: { id: number; request: StatusChangeRequest }) =>
      apiClient.updateEmployeeStatus(id, request),
    onSuccess: (_res, { id }) => {
      queryClient.invalidateQueries({ queryKey: employeeKeys.lists() })
      queryClient.invalidateQueries({ queryKey: employeeKeys.detail(id) })
      queryClient.invalidateQueries({ queryKey: employeeKeys.managers() })
    },
  })
}

/** Deactivate an employee (set status to INACTIVE). */
export function useDeactivateEmployee() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: number) => apiClient.deactivateEmployee(id),
    onSuccess: (_res, id) => {
      queryClient.invalidateQueries({ queryKey: employeeKeys.lists() })
      queryClient.invalidateQueries({ queryKey: employeeKeys.detail(id) })
    },
  })
}

/** Reactivate an employee (set status back to ACTIVE). */
export function useReactivateEmployee() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: number) => apiClient.reactivateEmployee(id),
    onSuccess: (_res, id) => {
      queryClient.invalidateQueries({ queryKey: employeeKeys.lists() })
      queryClient.invalidateQueries({ queryKey: employeeKeys.detail(id) })
    },
  })
}

/** Check whether an employee code is already taken (for form validation). */
export function useCheckEmployeeCode(code: string | undefined) {
  return useQuery({
    queryKey: [...employeeKeys.all, 'exists-code', code] as const,
    queryFn: () => apiClient.checkEmployeeCodeExists(code as string),
    enabled: !!code && code.length >= 2,
    select: (res) => res.data,
  })
}

/** Check whether an email is already in use (for form validation). */
export function useCheckEmail(email: string | undefined) {
  return useQuery({
    queryKey: [...employeeKeys.all, 'exists-email', email] as const,
    queryFn: () => apiClient.checkEmailExists(email as string),
    enabled: !!email && email.includes('@'),
    select: (res) => res.data,
  })
}
