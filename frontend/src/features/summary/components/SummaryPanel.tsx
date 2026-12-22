import { Sparkles } from 'lucide-react'
import { useQuery } from '@tanstack/react-query'
import { Button } from '@/components/Button'
import { ErrorMessage } from '@/components/ErrorMessage'
import { Loading } from '@/components/Loading'
import { formatDateTime } from '@/lib/dateTime'
import { summaryQuery, useCreateSummary, useIsSummarizing } from '../api/summaryApi'
import { CATEGORY_LABELS, SENTIMENT_LABELS, type Summary } from '../types'

export function SummaryPanel({ consultationId }: { consultationId: number }) {
  const { data: summary, error, isFetching, refetch } = useQuery(summaryQuery(consultationId))
  const createSummary = useCreateSummary(consultationId)
  const isSummarizing = useIsSummarizing(consultationId)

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
            <Button variant="soft" disabled={isSummarizing} onClick={() => createSummary.mutate()}>
              {summary ? '다시 요약' : 'AI 요약'}
            </Button>
            {isSummarizing && <Loading label="요약하는 중" />}
            {createSummary.error && <ErrorMessage message={createSummary.error.message} />}
          </div>
        </>
      )}
    </section>
  )
}

function SummaryContent({ summary }: { summary: Summary }) {
  return (
    <>
      <p className="leading-6 wrap-anywhere whitespace-pre-line">{summary.summary}</p>
      <dl className="border-line mt-4 grid grid-cols-[auto_1fr] gap-x-6 gap-y-2 border-t pt-4 tabular-nums">
        <dt className="text-ink-muted">카테고리</dt>
        <dd>{CATEGORY_LABELS[summary.category]}</dd>
        <dt className="text-ink-muted">고객 감정</dt>
        <dd>{SENTIMENT_LABELS[summary.sentiment]}</dd>
        <dt className="text-ink-muted">생성 일시</dt>
        <dd>{formatDateTime(summary.createdAt)}</dd>
        <dt className="text-ink-muted">모델</dt>
        <dd className="wrap-anywhere">{summary.model}</dd>
      </dl>
    </>
  )
}
