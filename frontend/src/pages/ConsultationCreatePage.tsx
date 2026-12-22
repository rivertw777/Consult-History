import { Link, useNavigate } from 'react-router'
import { useCreateConsultation } from '@/features/consultations/api/consultationApi'
import { ConsultationForm } from '@/features/consultations/components/ConsultationForm'
import type { ConsultationRequest } from '@/features/consultations/types'

const EMPTY_FORM = {
  customerName: '',
  customerPhone: '',
  content: '',
  consultedAt: '',
  status: 'RECEIVED',
} as const

export function ConsultationCreatePage() {
  const navigate = useNavigate()
  const createConsultation = useCreateConsultation()

  function create(request: ConsultationRequest) {
    return createConsultation.mutateAsync(request, {
      // await 뒤에서 이동하면 저장 중에 다른 화면으로 떠난 사용자도 상세로 끌려온다
      onSuccess: (created) => {
        // 상세에서 뒤로 갔을 때 비어 있는 등록 화면이 다시 나오지 않게 한다
        void navigate(`/consultations/${created.id}`, { replace: true })
      },
    })
  }

  return (
    <div className="max-w-3xl">
      <title>상담 등록 | Consult History</title>
      <h1 className="mb-5 flex h-10 items-center text-2xl font-extrabold tracking-tight">상담 등록</h1>
      <div className="border-line bg-surface rounded-2xl border p-6">
        <ConsultationForm
          defaultValues={EMPTY_FORM}
          onSubmit={create}
          onCancel={() => void navigate('/')}
          conflictAction={
            <Link to="/" className="text-danger font-medium underline">
              목록으로 가기
            </Link>
          }
        />
      </div>
    </div>
  )
}
