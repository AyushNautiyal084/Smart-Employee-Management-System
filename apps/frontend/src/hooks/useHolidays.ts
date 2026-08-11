import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { apiClient } from '@/services/api'
import type { HolidayCreateRequest } from '@/types'

// ============================================
// Query Keys
// ============================================
export const holidayKeys = {
  all: ['holidays'] as const,
  byYear: (year?: number) => [...holidayKeys.all, 'year', year] as const,
  allHolidays: () => [...holidayKeys.all, 'allHolidays'] as const,
}

// ============================================
// Queries
// ============================================

/** Fetch active holidays for a given year. */
export function useHolidays(year?: number) {
  return useQuery({
    queryKey: holidayKeys.byYear(year),
    queryFn: () => apiClient.getHolidays(year),
    select: (res) => res.data,
  })
}

/** Fetch all holidays across years. */
export function useAllHolidays() {
  return useQuery({
    queryKey: holidayKeys.allHolidays(),
    queryFn: () => apiClient.getAllHolidays(),
    select: (res) => res.data,
  })
}

// ============================================
// Mutations
// ============================================

/** Create a new holiday. */
export function useCreateHoliday() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (data: HolidayCreateRequest) => apiClient.createHoliday(data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: holidayKeys.all })
    },
  })
}

/** Update an existing holiday. */
export function useUpdateHoliday() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, data }: { id: number; data: HolidayCreateRequest }) =>
      apiClient.updateHoliday(id, data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: holidayKeys.all })
    },
  })
}

/** Delete (deactivate) a holiday. */
export function useDeleteHoliday() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: number) => apiClient.deleteHoliday(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: holidayKeys.all })
    },
  })
}
