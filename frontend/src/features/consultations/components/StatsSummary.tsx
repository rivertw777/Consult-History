import { useQuery } from '@tanstack/react-query'
import { ErrorMessage } from '@/components/ErrorMessage'
import { Loading } from '@/components/Loading'
import { consultationStatsQuery } from '../api/consultationApi'
import { TYPE_LABELS, TYPES } from '../types'

export function StatsSummary() {
  const { data, error, isFetching, refetch } = useQuery(consultationStatsQuery())

  return (
    <section aria-label="통계 요약" className="border-line bg-surface min-h-24 rounded border px-5 py-4">
      {error && (
        <div className={data && 'mb-4'}>
          <ErrorMessage message={error.message} onRetry={() => void refetch()} isRetrying={isFetching} />
        </div>
      )}
      {data ? (
        <dl className="flex flex-wrap gap-x-12 gap-y-4">
          <Stat label="오늘 등록" value={data.todayCount} />
          <div className="sm:border-line flex flex-wrap gap-x-12 gap-y-4 sm:border-l sm:pl-12">
            {TYPES.map((type) => (
              <Stat key={type} label={TYPE_LABELS[type]} note="전체 기간" value={data.typeCounts[type]} />
            ))}
          </div>
        </dl>
      ) : (
        !error && <Loading />
      )}
    </section>
  )
}

function Stat({ label, note, value }: { label: string; note?: string; value: number }) {
  return (
    <div>
      <dt className="text-ink-muted">
        {label}
        {note && <span className="ml-1.5 text-xs">{note}</span>}
      </dt>
      <dd className="mt-1 text-2xl font-semibold tabular-nums">{value.toLocaleString('ko-KR')}</dd>
    </div>
  )
}
