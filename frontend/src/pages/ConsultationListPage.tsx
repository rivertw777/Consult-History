import { ChevronLeft, ChevronRight, Inbox, Plus } from 'lucide-react'
import { useQuery } from '@tanstack/react-query'
import { Link, Navigate, useLocation, useNavigate, useSearchParams } from 'react-router'
import { Button } from '@/components/Button'
import { buttonStyles } from '@/components/buttonStyles'
import { ErrorMessage } from '@/components/ErrorMessage'
import { Loading } from '@/components/Loading'
import { consultationListQuery } from '@/features/consultations/api/consultationApi'
import { ConsultationFilters } from '@/features/consultations/components/ConsultationFilters'
import { ConsultationTable } from '@/features/consultations/components/ConsultationTable'
import { parseFilter } from '@/features/consultations/listParams'
import { PAGE_SIZES, SORTS, type ConsultationFilter } from '@/features/consultations/types'
import { ApiError } from '@/lib/apiClient'

export function ConsultationListPage() {
  const [params, setParams] = useSearchParams()
  const { state } = useLocation()
  const navigate = useNavigate()

  const filter = parseFilter(params)
  const cursor = params.get('cursor') || undefined
  // 커서가 있는 주소를 직접 열면 몇 번째 페이지인지 알 수 없다
  const page: number | undefined = cursor ? state?.page : 1
  const { data, error, isPlaceholderData, isFetching, refetch } = useQuery(consultationListQuery(filter, cursor))

  function changeFilter(name: keyof ConsultationFilter, value: string) {
    const next = new URLSearchParams({ ...filter, [name]: value })
    if (!value) next.delete(name)
    setParams(next)
  }

  function goToNextPage(nextCursor: string) {
    setParams({ ...filter, cursor: nextCursor }, { state: { hasPreviousPage: true, page: page && page + 1 } })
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
      <title>상담 목록 | Consult History</title>
      <div className="mb-5 flex items-center justify-between">
        <h1 className="text-2xl font-extrabold tracking-tight">상담 목록</h1>
        <Link to="/consultations/new" className={buttonStyles('primary')}>
          <Plus className="size-4" />
          상담 등록
        </Link>
      </div>

      <section aria-label="상담 목록">
        <div className="mb-4">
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
              <ConsultationTable
                items={data.items}
                sort={filter.sort ?? SORTS[0]}
                onSortChange={(sort) => changeFilter('sort', sort === SORTS[0] ? '' : sort)}
              />
            ) : (
              <div className="text-ink-muted border-line flex flex-col items-center gap-3 border-t px-5 py-20">
                <Inbox className="size-8" strokeWidth={1.5} />
                <p>조건에 맞는 상담이 없습니다</p>
              </div>
            )
          ) : (
            !error && (
              <div className="flex justify-center px-5 py-16">
                <Loading />
              </div>
            )
          )}
        </div>

        <nav aria-label="페이지 이동" className="border-line flex flex-wrap items-center justify-center gap-3 border-t py-5 sm:grid sm:grid-cols-[1fr_auto_1fr]">
          <div className="flex items-center gap-3 sm:col-start-2">
            <Button disabled={!cursor} onClick={goToPreviousPage}>
              <ChevronLeft className="-ml-1 size-4" />
              이전
            </Button>
            {page && (
              <span className="bg-brand text-surface grid h-10 min-w-10 place-items-center rounded-full px-3 font-semibold tabular-nums">
                <span>
                  {page}
                  <span className="sr-only">페이지</span>
                </span>
              </span>
            )}
            <Button
              disabled={!nextCursor || isPlaceholderData}
              onClick={() => nextCursor && goToNextPage(nextCursor)}
            >
              다음
              <ChevronRight className="-mr-1 size-4" />
            </Button>
          </div>
          <select
            aria-label="페이지당 건수"
            value={filter.size ?? PAGE_SIZES[0]}
            onChange={(event) => changeFilter('size', event.target.value)}
            className="border-line bg-surface h-10 w-28 rounded-full border px-4 tabular-nums sm:justify-self-end"
          >
            {PAGE_SIZES.map((size) => (
              <option key={size} value={size}>
                {size}건씩
              </option>
            ))}
          </select>
        </nav>
      </section>
    </>
  )
}
