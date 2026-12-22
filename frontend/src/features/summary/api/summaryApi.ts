import { queryOptions, useIsMutating, useMutation, useQueryClient } from '@tanstack/react-query'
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

const createSummaryKey = (consultationId: number) => ['summaries', consultationId, 'create']

export function useCreateSummary(consultationId: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationKey: createSummaryKey(consultationId),
    mutationFn: () => request<Summary>(`/consultations/${consultationId}/summary`, { method: 'POST' }),
    onSuccess: async (summary) => {
      const { queryKey } = summaryQuery(consultationId)
      // 먼저 시작한 조회가 늦게 끝나면 새 요약을 이전 값으로 덮어쓴다
      await queryClient.cancelQueries({ queryKey })
      queryClient.setQueryData(queryKey, summary)
    },
  })
}

// useMutation의 isPending은 화면을 떠났다 돌아오면 초기화된다
export function useIsSummarizing(consultationId: number) {
  return useIsMutating({ mutationKey: createSummaryKey(consultationId) }) > 0
}
