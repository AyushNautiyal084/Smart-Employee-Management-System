import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { apiClient } from '@/services/api'
import type { FaceStatusResponse } from '@/types'

export const faceKeys = {
  all: ['face'] as const,
  status: (employeeId: number) => [...faceKeys.all, 'status', employeeId] as const,
}

// ============================================
// Queries
// ============================================

/** Fetch the face registration status for an employee. */
export function useFaceStatus(employeeId: number | undefined) {
  return useQuery({
    queryKey: faceKeys.status(employeeId as number),
    queryFn: () => apiClient.getFaceStatus(employeeId as number),
    enabled: employeeId != null,
    select: (res) => res.data as FaceStatusResponse,
  })
}

// ============================================
// Mutations
// ============================================

interface EnrollParams {
  employeeId: number
  file: File
  registrationSource?: string
}

/** Enroll a face image for an employee (multipart upload to AI service). */
export function useEnrollFace() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ employeeId, file, registrationSource }: EnrollParams) =>
      apiClient.enrollFace(employeeId, file, registrationSource),
    onSuccess: (_res, { employeeId }) => {
      queryClient.invalidateQueries({ queryKey: faceKeys.status(employeeId) })
    },
  })
}

/** Remove the face registration for an employee. */
export function useDeleteFace() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (employeeId: number) => apiClient.deleteFace(employeeId),
    onSuccess: (_res, employeeId) => {
      queryClient.invalidateQueries({ queryKey: faceKeys.status(employeeId) })
    },
  })
}

/** Match a face image against all enrolled faces (verification test). */
export function useMatchFace() {
  return useMutation({
    mutationFn: ({ file, threshold }: { file: File; threshold?: number }) =>
      apiClient.matchFace(file, threshold),
  })
}
