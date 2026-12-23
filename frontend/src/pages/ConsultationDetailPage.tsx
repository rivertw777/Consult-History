import { ArrowLeft, Pencil } from 'lucide-react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useRef, useState, type MouseEvent } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router'
import { Button } from '@/components/Button'
import { ErrorMessage } from '@/components/ErrorMessage'
import { Loading } from '@/components/Loading'
import { NotFound } from '@/components/NotFound'
import { consultationDetailQuery, useUpdateConsultation } from '@/features/consultations/api/consultationApi'
import { ConsultationForm } from '@/features/consultations/components/ConsultationForm'
import { ConsultationView } from '@/features/consultations/components/ConsultationView'
import { summaryQuery } from '@/features/summary/api/summaryApi'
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
  const updateConsultation = useUpdateConsultation(id)
  const queryClient = useQueryClient()
  const headingRef = useRef<HTMLHeadingElement>(null)
  // 폼을 연 동안 다시 불러온 version을 보내면 다른 사람의 수정을 덮어쓴다
  const [editingVersion, setEditingVersion] = useState<number | null>(null)
  const isEditing = editingVersion !== null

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
    if (error) return <ErrorMessage message={error.message} onRetry={() => void refetch()} isRetrying={isFetching} />
    return <Loading />
  }

  function changeMode(version: number | null) {
    setEditingVersion(version)
    // 누른 버튼이 화면에서 사라져 포커스를 잃는다
    headingRef.current?.focus()
  }

  function cancelEditing() {
    // 응답이 끊긴 저장은 서버에 반영됐을 수 있어 409가 아니어도 다시 조회한다
    if (updateConsultation.isError) {
      void refetch()
      void queryClient.invalidateQueries({ queryKey: summaryQuery(id).queryKey })
    }
    updateConsultation.reset()
    changeMode(null)
  }

  return (
    <>
      <title>{`${consultation.customerName} | Consult History`}</title>
      <div className="mb-5 flex h-10 items-center">
        <Link
          to={{ pathname: '/', search: state?.listSearch }}
          onClick={goBackToList}
          className="text-heading hover:text-accent inline-flex items-center gap-2 text-2xl font-extrabold tracking-tight"
        >
          <ArrowLeft className="size-6" />
          목록으로
        </Link>
      </div>
      {error && (
        <div className="mb-5">
          <ErrorMessage message={error.message} onRetry={() => void refetch()} isRetrying={isFetching} />
        </div>
      )}
      <div className="grid items-start gap-5 xl:grid-cols-[minmax(0,1fr)_24rem]">
        <section
          aria-label="상담 상세"
          className={`border-line bg-surface rounded-2xl border p-6 ${
            isEditing ? '' : 'flex flex-col xl:h-[calc(100dvh-9.25rem)] xl:min-h-144'
          }`}
        >
          <h1
            ref={headingRef}
            tabIndex={-1}
            className={`text-base font-bold ${isEditing ? 'mb-5' : 'sr-only focus-visible:not-sr-only focus-visible:mb-5'}`}
          >
            {isEditing ? '상담 수정' : '상담 상세'}
          </h1>
          {editingVersion !== null ? (
            <ConsultationForm
              defaultValues={{ ...consultation, consultedAt: toDateTimeInput(consultation.consultedAt) }}
              onSubmit={async (request) => {
                await updateConsultation.mutateAsync({ ...request, version: editingVersion })
                void queryClient.invalidateQueries({ queryKey: summaryQuery(id).queryKey })
                changeMode(null)
              }}
              onCancel={cancelEditing}
            />
          ) : (
            <>
              <ConsultationView consultation={consultation} />
              <div className="mt-5 flex justify-end">
                <Button variant="primary" disabled={isFetching} onClick={() => changeMode(consultation.version)}>
                  <Pencil className="size-4" />
                  수정
                </Button>
              </div>
            </>
          )}
        </section>
        <SummaryPanel consultationId={id} />
      </div>
    </>
  )
}
