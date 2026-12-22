import { useQuery } from '@tanstack/react-query'
import { Link, Navigate, useLocation, useNavigate, useSearchParams } from 'react-router'
import { Button } from '@/components/Button'
import { buttonStyles } from '@/components/buttonStyles'
import { ErrorMessage } from '@/components/ErrorMessage'
import { Loading } from '@/components/Loading'
import { consultationListQuery } from '@/features/consultations/api/consultationApi'
import { ConsultationFilters } from '@/features/consultations/components/ConsultationFilters'
import { ConsultationTable } from '@/features/consultations/components/ConsultationTable'
import { StatsSummary } from '@/features/consultations/components/StatsSummary'
import { parseFilter } from '@/features/consultations/listParams'
import type { ConsultationFilter } from '@/features/consultations/types'
import { ApiError } from '@/lib/apiClient'

export function ConsultationListPage() {
  const [params, setParams] = useSearchParams()
  const { state } = useLocation()
  const navigate = useNavigate()

  const filter = parseFilter(params)
  const cursor = params.get('cursor') || undefined
  const { data, error, isPlaceholderData, isFetching, refetch } = useQuery(consultationListQuery(filter, cursor))

  function changeFilter(name: keyof ConsultationFilter, value: string) {
    const next = new URLSearchParams({ ...filter, [name]: value })
    if (!value) next.delete(name)
    setParams(next)
  }

  function goToNextPage(nextCursor: string) {
    setParams({ ...filter, cursor: nextCursor }, { state: { hasPreviousPage: true } })
  }

  function goToPreviousPage() {
    if (state?.hasPreviousPage) void navigate(-1)
    else setParams({ ...filter })
  }

  // 커서가 올바른지는 서버만 알 수 있어, 거부되면 첫 페이지로 되돌린다
  if (cursor && error instanceof ApiError && error.status === 400) {
    return <Navigate replace to={{ search: new URLSearchParams(filter).toString() }} />
  }

  const nextCursor = data?.nextCursor

  return (
    <>
      <title>상담 목록 | 상담 이력 관리</title>
      <div className="mb-5 flex items-center justify-between">
        <h1 className="text-xl font-bold">상담 목록</h1>
        <Link to="/consultations/new" className={buttonStyles('primary')}>
          상담 등록
        </Link>
      </div>

      <StatsSummary />

      <section aria-label="상담 목록" className="border-line bg-surface mt-5 rounded border">
        <div className="border-line border-b px-5 py-4">
          <ConsultationFilters filter={filter} onChange={changeFilter} />
        </div>

        <div aria-busy={isPlaceholderData} className={isPlaceholderData ? 'opacity-50' : undefined}>
          {error && (
            <div className={`flex justify-center px-5 ${data ? 'py-4' : 'py-16'}`}>
              <ErrorMessage message={error.message} onRetry={() => void refetch()} isRetrying={isFetching} />
            </div>
          )}
          {data ? (
            data.items.length > 0 ? (
              <ConsultationTable items={data.items} />
            ) : (
              <p className="text-ink-muted px-5 py-16 text-center">조건에 맞는 상담이 없습니다</p>
            )
          ) : (
            !error && (
              <div className="flex justify-center px-5 py-16">
                <Loading />
              </div>
            )
          )}
        </div>

        <nav aria-label="페이지 이동" className="border-line flex justify-center gap-2 border-t px-5 py-4">
          <Button disabled={!cursor} onClick={goToPreviousPage}>
            이전
          </Button>
          <Button
            disabled={!nextCursor || isPlaceholderData}
            onClick={() => nextCursor && goToNextPage(nextCursor)}
          >
            다음
          </Button>
        </nav>
      </section>
    </>
  )
}
