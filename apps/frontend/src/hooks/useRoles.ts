import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { apiClient } from '@/services/api'
import type { RoleCreateRequest, RoleUpdateRequest } from '@/types'

// ============================================
// Query Keys
// ============================================
export const roleKeys = {
  all: ['roles'] as const,
  list: () => [...roleKeys.all, 'list'] as const,
  detail: (name: string) => [...roleKeys.all, 'detail', name] as const,
  permissions: ['permissions'] as const,
}

// ============================================
// Queries
// ============================================

/** Fetch all active roles (ADMIN / HR). */
export function useRoles() {
  return useQuery({
    queryKey: roleKeys.list(),
    queryFn: () => apiClient.getRoles(),
    select: (res) => res.data,
  })
}

/** Fetch a single role by name. */
export function useRole(name: string) {
  return useQuery({
    queryKey: roleKeys.detail(name),
    queryFn: () => apiClient.getRole(name),
    select: (res) => res.data,
    enabled: Boolean(name),
  })
}

/** Fetch all permissions (ADMIN / HR). */
export function usePermissions() {
  return useQuery({
    queryKey: roleKeys.permissions,
    queryFn: () => apiClient.getPermissions(),
    select: (res) => res.data,
  })
}

// ============================================
// Mutations
// ============================================

/** Create a new role. */
export function useCreateRole() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (data: RoleCreateRequest) => apiClient.createRole(data),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: roleKeys.all }),
  })
}

/** Update an existing role (description, active status). */
export function useUpdateRole() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ name, data }: { name: string; data: RoleUpdateRequest }) =>
      apiClient.updateRole(name, data),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: roleKeys.all }),
  })
}
