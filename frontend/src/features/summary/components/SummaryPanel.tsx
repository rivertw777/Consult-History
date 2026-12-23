import { Sparkles } from 'lucide-react'
import { useQuery } from '@tanstack/react-query'
import { Button } from '@/components/Button'
import { ErrorMessage } from '@/components/ErrorMessage'
import { Loading } from '@/components/Loading'
import { isActive, summaryJobQuery, summaryQuery, useRequestSummary } from '../api/summaryApi'
import { CATEGORY_LABELS, SENTIMENT_LABELS, type Summary, type SummarySentiment } from '../types'

const SLOW_AFTER = 2 * 60_000

const LABEL = 'inline-block rounded-md px-2 py-0.5 text-xs leading-5 font-medium'

const SENTIMENT_COLORS: Record<SummarySentiment, string> = {
  POSITIVE: 'bg-accent-soft text-accent',
  NEUTRAL: 'bg-ink/5 text-ink-muted',
  NEGATIVE: 'bg-warning/10 text-warning',
}

export function SummaryPanel({ consultationId }: { consultationId: number }) {
  const { data: summary, error, isFetching, refetch } = useQuery(summaryQuery(consultationId))
  const jobQuery = useQuery(summaryJobQuery(consultationId))
  const requestSummary = useRequestSummary(consultationId)
  const job = jobQuery.data
  const isSummarizing = requestSummary.isPending || isActive(job)
  const isSlow = job && isActive(job) && jobQuery.dataUpdatedAt - Date.parse(job.createdAt) > SLOW_AFTER

  return (
    <section aria-label="AI 요약" className="border-line bg-surface rounded-2xl border p-5">
      <h2 className="mb-4 flex items-center gap-2 text-base font-bold">
        <Sparkles className="text-accent size-4" />
        AI 요약
      </h2>
      {error && (
        <div className={summary !== undefined ? 'mb-4' : undefined}>
          <ErrorMessage message={error.message} onRetry={() => void refetch()} isRetrying={isFetching} />
        </div>
      )}
      {summary === undefined ? (
        !error && <Loading />
      ) : (
        <>
          {summary ? (
            <SummaryContent summary={summary} />
          ) : (
            <p className="text-ink-muted leading-6">
              아직 요약이 없습니다. 상담 내용을 3줄 이내로 요약하고 카테고리와 고객 감정을 분류합니다.
            </p>
          )}
          <div className="mt-5 space-y-3">
            <div className="flex justify-end">
              <Button variant="soft" disabled={isSummarizing} onClick={() => requestSummary.mutate()}>
                {summary ? '다시 요약' : 'AI 요약'}
              </Button>
            </div>
            {isSummarizing && <Loading label="요약하는 중" />}
            {isSlow && (
              <p className="text-ink-muted leading-6">
                평소보다 오래 걸리고 있습니다. 화면을 닫아도 요약은 계속됩니다.
              </p>
            )}
            {job?.status === 'FAILED' && !isSummarizing && !requestSummary.error && (
              <ErrorMessage message="AI 요약에 실패했습니다. 잠시 후 다시 시도해 주세요." />
            )}
            {requestSummary.error && <ErrorMessage message={requestSummary.error.message} />}
            {jobQuery.error && (
              <ErrorMessage
                message={jobQuery.error.message}
                onRetry={() => void jobQuery.refetch()}
                isRetrying={jobQuery.isFetching}
              />
            )}
          </div>
        </>
      )}
    </section>
  )
}

function SummaryContent({ summary }: { summary: Summary }) {
  return (
    <>
      {summary.contentChanged && (
        <p className="text-warning mb-3 leading-6">요약한 뒤 상담 내용이 바뀌었습니다. 필요하면 다시 요약해 주세요.</p>
      )}
      <ul className="bg-canvas marker:text-accent list-disc space-y-2 rounded-lg py-3 pr-3 pl-7 leading-6 text-pretty wrap-anywhere">
        {summary.summary.split('\n').map((line, index) => (
          <li key={index}>{line}</li>
        ))}
      </ul>
      <dl className="mt-4 grid grid-cols-[auto_1fr] items-center gap-x-6 gap-y-2">
        <dt className="text-ink-muted">카테고리</dt>
        <dd>
          <span className={`${LABEL} bg-info/10 text-info`}>{CATEGORY_LABELS[summary.category]}</span>
        </dd>
        <dt className="text-ink-muted">고객 감정</dt>
        <dd>
          <span className={`${LABEL} ${SENTIMENT_COLORS[summary.sentiment]}`}>{SENTIMENT_LABELS[summary.sentiment]}</span>
        </dd>
      </dl>
    </>
  )
}
