import { QueryClient } from '@tanstack/react-query'
import { ApiError } from './apiClient'

export function createQueryClient() {
  return new QueryClient({
    defaultOptions: {
      queries: {
        // 기본값이면 오프라인일 때 오류 없이 로딩 상태로 멈춘다
        networkMode: 'always',
        refetchOnWindowFocus: false,
        retry: (failureCount, error) =>
          failureCount < 1 && !(error instanceof ApiError && error.status !== undefined && error.status < 500),
      },
      mutations: { networkMode: 'always' },
    },
  })
}
