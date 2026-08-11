import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { apiClient } from '@/services/api'
import type { Department, DepartmentCreateRequest, PagedResponse } from '@/types'

export const departmentKeys = {
  all: ['departments'] as const,
  lists: () => [...departmentKeys.all, 'list'] as const,
  list: (params: { search?: string; page?: number; size?: number }) =>
    [...departmentKeys.lists(), params] as const,
  details: () => [...departmentKeys.all, 'detail'] as const,
  detail: (id: number) => [...departmentKeys.details(), id] as const,
}

// ============================================
// Queries
// ============================================

/** Fetch departments with optional search + pagination. */
export function useDepartments(params: { search?: string; page?: number; size?: number } = {}) {
  return useQuery({
    queryKey: departmentKeys.list(params),
    queryFn: () => apiClient.getDepartments(params),
    select: (res): PagedResponse<Department> => res.data,
    placeholderData: (prev) => prev,
  })
}

/** Fetch a single department by ID. */
export function useDepartment(id: number | undefined) {
  return useQuery({
    queryKey: departmentKeys.detail(id as number),
    queryFn: () => apiClient.getDepartment(id as number),
    enabled: id != null,
    select: (res) => res.data,
  })
}

// ============================================
// Mutations
// ============================================

export function useCreateDepartment() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (data: DepartmentCreateRequest) => apiClient.createDepartment(data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: departmentKeys.lists() })
    },
  })
}

export function useUpdateDepartment() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, data }: { id: number; data: DepartmentCreateRequest }) =>
      apiClient.updateDepartment(id, data),
    onSuccess: (_res, { id }) => {
      queryClient.invalidateQueries({ queryKey: departmentKeys.lists() })
      queryClient.invalidateQueries({ queryKey: departmentKeys.detail(id) })
    },
  })
}

export function useDeleteDepartment() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: number) => apiClient.deleteDepartment(id),
    onSuccess: (_res, id) => {
      queryClient.invalidateQueries({ queryKey: departmentKeys.lists() })
      queryClient.invalidateQueries({ queryKey: departmentKeys.detail(id) })
    },
  })
}

/** Check whether a department code is already taken (for form validation). */
export function useCheckDepartmentCode(code: string | undefined) {
  return useQuery({
    queryKey: [...departmentKeys.all, 'exists-code', code] as const,
    queryFn: () => apiClient.checkDepartmentCodeExists(code as string),
    enabled: !!code && code.length >= 2,
    select: (res) => res.data,
  })
}
