import { queryOptions, useMutation, useQueryClient } from '@tanstack/react-query'
import { ApiError, request } from '@/lib/apiClient'
import type { Summary } from '../types'

export function summaryQuery(consultationId: number) {
  return queryOptions({
    queryKey: ['summaries', consultationId],
    // 아직 요약하지 않은 상담이면 null이다
    queryFn: async ({ signal }): Promise<Summary | null> => {
      try {
        return await request<Summary>(`/consultations/${consultationId}/summary`, { signal })
      } catch (error) {
        if (error instanceof ApiError && error.status === 404) return null
        throw error
      }
    },
  })
}

export function useCreateSummary(consultationId: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: () => request<Summary>(`/consultations/${consultationId}/summary`, { method: 'POST' }),
    onSuccess: (summary) => queryClient.setQueryData(summaryQuery(consultationId).queryKey, summary),
  })
}
