import { useQuery } from '@tanstack/react-query'
import { CalendarCheck, ChartColumn, type LucideIcon } from 'lucide-react'
import { useId, useState, type ReactNode } from 'react'
import { ErrorMessage } from '@/components/ErrorMessage'
import { Loading } from '@/components/Loading'
import { formatDateTime } from '@/lib/dateTime'
import { consultationStatsQuery } from '../api/consultationApi'
import {
  STATS_PERIOD_LABELS,
  STATS_PERIODS,
  TYPES,
  type ConsultationStats,
  type StatsPeriod,
} from '../types'
import { TypeLabel } from './TypeLabel'

const formatCount = (value: number) => value.toLocaleString('ko-KR')
const formatShare = (value: number) =>
  value.toLocaleString('ko-KR', { style: 'percent', maximumFractionDigits: 1 })

export function StatsSummary() {
  const [period, setPeriod] = useState<StatsPeriod>('TODAY')
  // 고른 기간의 응답만 쓰면 기간을 바꾸다 실패할 때 오늘 건수까지 사라진다
  const today = useQuery(consultationStatsQuery('TODAY'))
  const selected = useQuery(consultationStatsQuery(period))
  const failed = [selected, today].filter((query) => query.error)
  const error = failed[0]?.error

  function changePeriod(next: StatsPeriod) {
    setPeriod(next)
    // 함께 조회하지 않으면 그사이 등록된 상담이 유형별 건수에만 더해진다
    void today.refetch()
  }

  return (
    <div className="mx-auto flex max-w-5xl flex-col justify-center lg:min-h-[calc(100dvh-9.75rem)] lg:pb-28">
      {error && (
        <div className="mb-4">
          <ErrorMessage
            message={error.message}
            // 기간이 오늘이면 둘이 같은 조회라 요청을 한 번만 보낸다
            onRetry={() => failed.forEach((query) => void query.refetch({ cancelRefetch: false }))}
            isRetrying={failed.some((query) => query.isFetching)}
          />
        </div>
      )}
      <div className="grid gap-4 lg:grid-cols-[17rem_1fr]">
        <Panel title="오늘 등록 건수" Icon={CalendarCheck}>
          {today.data ? (
            <div className="from-accent-soft to-surface flex flex-1 flex-col items-center justify-center gap-3 bg-linear-to-b py-8 tabular-nums">
              <p className="text-accent flex items-baseline gap-1">
                <span
                  className={`font-bold tracking-tight ${today.data.todayCount < 1000 ? 'text-7xl lg:text-8xl' : 'text-6xl'}`}
                >
                  {formatCount(today.data.todayCount)}
                </span>
                <span className="text-xl font-semibold">건</span>
              </p>
              <p className="text-ink-muted">{formatDateTime(new Date(today.dataUpdatedAt).toISOString()).slice(0, 10)} 기준</p>
            </div>
          ) : (
            !today.error && <PanelLoading />
          )}
        </Panel>

        <Panel
          title="유형별 건수"
          Icon={ChartColumn}
          action={
            <select
              aria-label="기간"
              value={period}
              onChange={(event) => changePeriod(event.target.value as StatsPeriod)}
              className="border-control bg-surface h-9 w-30 rounded-full border px-4"
            >
              {STATS_PERIODS.map((value) => (
                <option key={value} value={value}>
                  {STATS_PERIOD_LABELS[value]}
                </option>
              ))}
            </select>
          }
        >
          {selected.data ? (
            <div
              aria-busy={selected.isPlaceholderData}
              className={`flex-1 p-5 ${selected.isPlaceholderData ? 'opacity-50' : ''}`}
            >
              <TypeTable counts={selected.data.typeCounts} />
            </div>
          ) : (
            !selected.error && <PanelLoading />
          )}
        </Panel>
      </div>
    </div>
  )
}

function TypeTable({ counts }: { counts: ConsultationStats['typeCounts'] }) {
  const total = TYPES.reduce((sum, type) => sum + counts[type], 0)
  const shareOf = (count: number) => (total === 0 ? 0 : count / total)

  return (
    <table className="w-full text-right tabular-nums">
      <thead className="bg-canvas text-ink-muted text-xs">
        <tr className="h-9">
          <th scope="col" className="rounded-l-lg pl-4 text-left font-medium">
            유형
          </th>
          <th scope="col" className="w-16 font-medium sm:w-24">
            건수
          </th>
          <th scope="col" className="w-18 rounded-r-lg pr-4 font-medium sm:w-24">
            비율
          </th>
        </tr>
      </thead>
      <tbody>
        {TYPES.map((type) => (
          <tr key={type} className="h-13 lg:h-14.5">
            <th scope="row" className="pl-4 text-left">
              <span className="inline-block w-14">
                <TypeLabel type={type} />
              </span>
              <div className="bg-ink/5 inline-block h-2 w-[calc(100%-3.5rem)] overflow-hidden rounded-full align-middle lg:h-2.5">
                <div
                  className="bg-accent h-full rounded-full transition-[width] duration-500 motion-reduce:transition-none"
                  style={{ width: `${shareOf(counts[type]) * 100}%` }}
                />
              </div>
            </th>
            <td className="text-base font-semibold lg:text-lg">{formatCount(counts[type])}</td>
            <td className="text-ink-muted pr-4 lg:text-base">{formatShare(shareOf(counts[type]))}</td>
          </tr>
        ))}
      </tbody>
      <tfoot className="border-line border-t">
        <tr className="h-13 lg:h-14.5">
          <th scope="row" className="pl-4 text-left font-bold">
            합계
          </th>
          <td className="text-accent text-lg font-bold lg:text-xl">{formatCount(total)}</td>
          <td className="text-ink-muted pr-4 lg:text-base">{formatShare(shareOf(total))}</td>
        </tr>
      </tfoot>
    </table>
  )
}

type PanelProps = { title: string; Icon: LucideIcon; action?: ReactNode; children: ReactNode }

function Panel({ title, Icon, action, children }: PanelProps) {
  const headingId = useId()
  return (
    <section
      aria-labelledby={headingId}
      className="border-line bg-surface flex min-h-48 flex-col overflow-hidden rounded-2xl border"
    >
      <div className="border-line flex h-16 shrink-0 items-center justify-between gap-3 border-b px-5 lg:h-18">
        <div className="flex items-center gap-2.5">
          <span className="bg-accent-soft text-accent grid size-8 place-items-center rounded-lg">
            <Icon className="size-4.5" />
          </span>
          <h2 id={headingId} className="text-base font-bold lg:text-lg">
            {title}
          </h2>
        </div>
        {action}
      </div>
      {children}
    </section>
  )
}

function PanelLoading() {
  return (
    <div className="flex flex-1 items-center justify-center p-5">
      <Loading />
    </div>
  )
}
