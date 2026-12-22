import { useQuery } from '@tanstack/react-query'
import { ErrorMessage } from '@/components/ErrorMessage'
import { Loading } from '@/components/Loading'
import { consultationStatsQuery } from '../api/consultationApi'
import { TYPE_LABELS, TYPES } from '../types'

export function StatsSummary() {
  const { data, error, isFetching, refetch } = useQuery(consultationStatsQuery())

  return (
    <section aria-label="통계 요약" className="min-h-24">
      {error && (
        <div className={data && 'mb-4'}>
          <ErrorMessage message={error.message} onRetry={() => void refetch()} isRetrying={isFetching} />
        </div>
      )}
      {data ? (
        <dl className="grid grid-cols-2 gap-3 lg:grid-cols-5">
          <Stat label="오늘 등록" value={data.todayCount} className="bg-accent-soft text-accent col-span-2 lg:col-span-1" />
          {TYPES.map((type) => (
            <Stat
              key={type}
              label={TYPE_LABELS[type]}
              note="전체 기간"
              value={data.typeCounts[type]}
              className="bg-canvas"
            />
          ))}
        </dl>
      ) : (
        !error && <Loading />
      )}
    </section>
  )
}

type StatProps = { label: string; note?: string; value: number; className: string }

function Stat({ label, note, value, className }: StatProps) {
  return (
    <div className={`rounded-2xl px-5 py-4 ${className}`}>
      <dt className="font-medium">
        {label}
        {note && <span className="text-ink-muted ml-1.5 text-xs font-normal">{note}</span>}
      </dt>
      <dd className="mt-1 text-2xl font-semibold tabular-nums">{value.toLocaleString('ko-KR')}</dd>
    </div>
  )
}
