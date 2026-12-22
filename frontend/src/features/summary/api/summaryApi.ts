import { queryOptions, useMutation, useQueryClient, type QueryClient } from '@tanstack/react-query'
import { ApiError, request } from '@/lib/apiClient'
import { POLL_INTERVAL } from '../pollInterval'
import type { Summary, SummaryJob } from '../types'

// 아직 만들지 않은 자원이면 null이다
async function requestOrNull<T>(path: string, signal: AbortSignal): Promise<T | null> {
  try {
    return await request<T>(path, { signal })
  } catch (error) {
    if (error instanceof ApiError && error.status === 404) return null
    throw error
  }
}

export function summaryQuery(consultationId: number) {
  return queryOptions({
    queryKey: ['summaries', consultationId],
    queryFn: ({ signal }) => requestOrNull<Summary>(`/consultations/${consultationId}/summary`, signal),
  })
}

export function isActive(job: SummaryJob | null | undefined) {
  return job?.status === 'PENDING' || job?.status === 'RUNNING'
}

export function summaryJobQuery(consultationId: number) {
  const queryKey = ['summary-jobs', consultationId]
  return queryOptions({
    queryKey,
    queryFn: async ({ client, signal }) => {
      const job = await requestOrNull<SummaryJob>(`/consultations/${consultationId}/summary-job`, signal)
      const previous = client.getQueryData<SummaryJob | null>(queryKey)
      if (job?.status === 'SUCCEEDED') {
        const needsRefetch =
          previous === undefined
            ? await isSummaryOlderThan(client, job)
            : previous?.id !== job.id || previous.status !== 'SUCCEEDED'
        // 새 요약을 받은 뒤에 작업을 끝내야 이전 요약이 완료된 결과처럼 보이지 않는다
        if (needsRefetch) await refetchSummary(client, consultationId)
      }
      return job
    },
    refetchInterval: ({ state }) => (isActive(state.data) ? POLL_INTERVAL : false),
  })
}

// 화면을 열 때 작업이 끝나기 전의 요약을 먼저 받았을 수 있다
async function isSummaryOlderThan(client: QueryClient, job: SummaryJob) {
  try {
    const summary = await client.ensureQueryData(summaryQuery(job.consultationId))
    return summary === null || Date.parse(summary.createdAt) < Date.parse(job.createdAt)
  } catch {
    // 요약 조회의 오류와 다시 시도 버튼은 요약 영역이 따로 보여준다
    return false
  }
}

async function refetchSummary(client: QueryClient, consultationId: number) {
  const { queryKey } = summaryQuery(consultationId)
  // 먼저 시작한 조회가 늦게 끝나면 새 요약을 이전 값으로 덮어쓴다
  await client.cancelQueries({ queryKey })
  await client.invalidateQueries({ queryKey })
}

export function useRequestSummary(consultationId: number) {
  const queryClient = useQueryClient()
  const mutationKey = ['summary-jobs', consultationId, 'request']
  const { mutate, isPending, error } = useMutation({
    mutationKey,
    mutationFn: () => request<SummaryJob>(`/consultations/${consultationId}/summary-job`, { method: 'POST' }),
    onSuccess: async (job) => {
      const { queryKey } = summaryJobQuery(consultationId)
      await queryClient.cancelQueries({ queryKey })
      queryClient.setQueryData(queryKey, job)
      // 요청하는 사이에 다른 사람의 작업이 끝났으면 그 작업을 돌려받는다
      if (job.status === 'SUCCEEDED') await refetchSummary(queryClient, consultationId)
    },
  })
  return {
    // 빠르게 두 번 누르면 버튼이 비활성화되기 전에 다시 호출된다
    request: () => {
      if (queryClient.isMutating({ mutationKey }) === 0) mutate()
    },
    isPending,
    error,
  }
}
