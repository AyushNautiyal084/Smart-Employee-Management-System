import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { apiClient } from '@/services/api'
import type { Designation, DesignationCreateRequest, PagedResponse } from '@/types'

export const designationKeys = {
  all: ['designations'] as const,
  lists: () => [...designationKeys.all, 'list'] as const,
  list: (params: { search?: string; page?: number; size?: number }) =>
    [...designationKeys.lists(), params] as const,
  details: () => [...designationKeys.all, 'detail'] as const,
  detail: (id: number) => [...designationKeys.details(), id] as const,
}

// ============================================
// Queries
// ============================================

/** Fetch designations with optional search + pagination. */
export function useDesignations(params: { search?: string; page?: number; size?: number } = {}) {
  return useQuery({
    queryKey: designationKeys.list(params),
    queryFn: () => apiClient.getDesignations(params),
    select: (res): PagedResponse<Designation> => res.data,
    placeholderData: (prev) => prev,
  })
}

/** Fetch a single designation by ID. */
export function useDesignation(id: number | undefined) {
  return useQuery({
    queryKey: designationKeys.detail(id as number),
    queryFn: () => apiClient.getDesignation(id as number),
    enabled: id != null,
    select: (res) => res.data,
  })
}

// ============================================
// Mutations
// ============================================

export function useCreateDesignation() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (data: DesignationCreateRequest) => apiClient.createDesignation(data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: designationKeys.lists() })
    },
  })
}

export function useUpdateDesignation() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, data }: { id: number; data: DesignationCreateRequest }) =>
      apiClient.updateDesignation(id, data),
    onSuccess: (_res, { id }) => {
      queryClient.invalidateQueries({ queryKey: designationKeys.lists() })
      queryClient.invalidateQueries({ queryKey: designationKeys.detail(id) })
    },
  })
}

export function useDeleteDesignation() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: number) => apiClient.deleteDesignation(id),
    onSuccess: (_res, id) => {
      queryClient.invalidateQueries({ queryKey: designationKeys.lists() })
      queryClient.invalidateQueries({ queryKey: designationKeys.detail(id) })
    },
  })
}

/** Check whether a designation code is already taken (for form validation). */
export function useCheckDesignationCode(code: string | undefined) {
  return useQuery({
    queryKey: [...designationKeys.all, 'exists-code', code] as const,
    queryFn: () => apiClient.checkDesignationCodeExists(code as string),
    enabled: !!code && code.length >= 2,
    select: (res) => res.data,
  })
}
