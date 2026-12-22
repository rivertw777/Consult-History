import { useNavigate } from 'react-router'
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

  async function create(request: ConsultationRequest) {
    const created = await createConsultation.mutateAsync(request)
    // 상세에서 뒤로 갔을 때 비어 있는 등록 화면이 다시 나오지 않게 한다
    await navigate(`/consultations/${created.id}`, { replace: true })
  }

  return (
    <div className="max-w-3xl">
      <title>상담 등록 | Consult History</title>
      <h1 className="mb-5 flex h-10 items-center text-2xl font-extrabold tracking-tight">상담 등록</h1>
      <div className="border-line bg-surface rounded-2xl border p-6">
        <ConsultationForm defaultValues={EMPTY_FORM} onSubmit={create} onCancel={() => void navigate('/')} />
      </div>
    </div>
  )
}
