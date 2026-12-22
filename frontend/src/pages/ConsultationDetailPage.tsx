import { ArrowLeft } from 'lucide-react'
import { useQuery } from '@tanstack/react-query'
import { useRef, useState, type MouseEvent } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router'
import { Button } from '@/components/Button'
import { ErrorMessage } from '@/components/ErrorMessage'
import { Loading } from '@/components/Loading'
import { NotFound } from '@/components/NotFound'
import { consultationDetailQuery, useUpdateConsultation } from '@/features/consultations/api/consultationApi'
import { ConsultationForm } from '@/features/consultations/components/ConsultationForm'
import { ConsultationView } from '@/features/consultations/components/ConsultationView'
import type { ConsultationDetail } from '@/features/consultations/types'
import { SummaryPanel } from '@/features/summary/components/SummaryPanel'
import { ApiError } from '@/lib/apiClient'
import { toDateTimeInput } from '@/lib/dateTime'

export function ConsultationDetailPage() {
  const { id = '' } = useParams()
  // 숫자가 아니면 /api/consultations/stats처럼 다른 API를 부를 수 있다
  if (!/^\d+$/.test(id)) return <ConsultationNotFound />
  return <ConsultationDetailContent key={id} id={Number(id)} />
}

function ConsultationNotFound() {
  return <NotFound message="상담을 찾을 수 없습니다" />
}

function ConsultationDetailContent({ id }: { id: number }) {
  const { state } = useLocation()
  const navigate = useNavigate()
  const { data: consultation, error, isFetching, refetch } = useQuery(consultationDetailQuery(id))

  function goBackToList(event: MouseEvent) {
    const opensNewTab = event.metaKey || event.ctrlKey || event.shiftKey || event.altKey
    if (state?.listSearch === undefined || opensNewTab) return
    // 링크로 이동하면 방문 기록이 새로 쌓여 목록의 이전 버튼이 앞 페이지를 찾지 못한다
    event.preventDefault()
    void navigate(-1)
  }

  if (!consultation) {
    // ID가 서버의 숫자 범위를 벗어나면 404가 아니라 400이 온다
    if (error instanceof ApiError && (error.status === 404 || error.status === 400)) return <ConsultationNotFound />
    return error ? <ErrorMessage message={error.message} onRetry={() => void refetch()} isRetrying={isFetching} /> : <Loading />
  }

  return (
    <>
      <title>{`${consultation.customerName} | Consult History`}</title>
      <Link
        to={{ pathname: '/', search: state?.listSearch }}
        onClick={goBackToList}
        className="text-ink-muted hover:text-ink inline-flex items-center gap-1.5"
      >
        <ArrowLeft className="size-4" />
        목록으로
      </Link>
      {error && (
        <div className="mt-3">
          <ErrorMessage message={error.message} onRetry={() => void refetch()} isRetrying={isFetching} />
        </div>
      )}
      <div className="mt-3 grid items-start gap-5 lg:grid-cols-[minmax(0,1fr)_20rem]">
        <ConsultationSection consultation={consultation} isFetching={isFetching} />
        <SummaryPanel consultationId={id} />
      </div>
    </>
  )
}

type ConsultationSectionProps = { consultation: ConsultationDetail; isFetching: boolean }

function ConsultationSection({ consultation, isFetching }: ConsultationSectionProps) {
  const headingRef = useRef<HTMLHeadingElement>(null)
  const [isEditing, setIsEditing] = useState(false)
  const updateConsultation = useUpdateConsultation(consultation.id)

  function changeMode(editing: boolean) {
    setIsEditing(editing)
    // 누른 버튼이 화면에서 사라져 포커스를 잃는다
    headingRef.current?.focus()
  }

  return (
    <section aria-label="상담 상세" className="border-line bg-surface rounded-2xl border p-6">
      <div className="mb-6 flex min-h-9 items-center justify-between gap-4">
        <h1 ref={headingRef} tabIndex={-1} className="text-2xl font-extrabold tracking-tight wrap-anywhere">
          {isEditing ? '상담 수정' : consultation.customerName}
        </h1>
        {!isEditing && (
          <Button disabled={isFetching} onClick={() => changeMode(true)}>
            수정
          </Button>
        )}
      </div>
      {isEditing ? (
        <ConsultationForm
          defaultValues={{ ...consultation, consultedAt: toDateTimeInput(consultation.consultedAt) }}
          onSubmit={async (request) => {
            await updateConsultation.mutateAsync(request)
            changeMode(false)
          }}
          onCancel={() => changeMode(false)}
        />
      ) : (
        <ConsultationView consultation={consultation} />
      )}
    </section>
  )
}
