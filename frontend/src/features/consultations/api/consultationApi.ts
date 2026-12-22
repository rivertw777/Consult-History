import { keepPreviousData, queryOptions, useMutation, useQueryClient } from '@tanstack/react-query'
import { request } from '@/lib/apiClient'
import {
  PAGE_SIZES,
  type ConsultationDetail,
  type ConsultationFilter,
  type ConsultationPage,
  type ConsultationRequest,
  type ConsultationStats,
  type ConsultationUpdateRequest,
  type StatsPeriod,
} from '../types'

export function consultationListQuery(filter: ConsultationFilter, cursor?: string) {
  return queryOptions({
    queryKey: ['consultations', 'list', filter, cursor],
    queryFn: ({ signal }) => {
      const params = new URLSearchParams({ size: PAGE_SIZES[0], ...filter })
      if (cursor) params.set('cursor', cursor)
      return request<ConsultationPage>(`/consultations?${params}`, { signal })
    },
    placeholderData: keepPreviousData,
  })
}

export function consultationDetailQuery(id: number) {
  return queryOptions({
    queryKey: ['consultations', 'detail', id],
    queryFn: ({ signal }) => request<ConsultationDetail>(`/consultations/${id}`, { signal }),
    // 0이면 등록 응답을 캐시에 넣어도 상세 화면이 열리면서 다시 조회한다
    staleTime: 5_000,
  })
}

export function consultationStatsQuery(period: StatsPeriod) {
  return queryOptions({
    queryKey: ['consultations', 'stats', period],
    queryFn: ({ signal }) => request<ConsultationStats>(`/consultations/stats?period=${period}`, { signal }),
    placeholderData: keepPreviousData,
  })
}

export function useCreateConsultation() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (body: ConsultationRequest) =>
      request<ConsultationDetail>('/consultations', { method: 'POST', body }),
    onSuccess: (created) => queryClient.setQueryData(consultationDetailQuery(created.id).queryKey, created),
  })
}

export function useUpdateConsultation(id: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (body: ConsultationUpdateRequest) =>
      request<ConsultationDetail>(`/consultations/${id}`, { method: 'PUT', body }),
    onSuccess: async (updated) => {
      const { queryKey } = consultationDetailQuery(id)
      // 먼저 시작한 조회가 늦게 끝나면 수정 전 값으로 되돌린다
      await queryClient.cancelQueries({ queryKey })
      queryClient.setQueryData(queryKey, updated)
    },
  })
}
