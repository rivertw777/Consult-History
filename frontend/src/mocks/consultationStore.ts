import type { ConsultationDetail, ConsultationRequest } from '@/features/consultations/types'
import type { Summary, SummaryJob } from '@/features/summary/types'

const NAMES = ['김민수', '이서연', '박지훈', '최유진', '정하늘', '남궁민', 'Alex Kim']
const TYPES = ['INQUIRY', 'COMPLAINT', 'REQUEST', 'ETC'] as const
const STATUSES = ['RECEIVED', 'IN_PROGRESS', 'COMPLETED'] as const
const CONTENTS = [
  '이번 달 요금이 평소보다 많이 청구되었다고 문의함.\n\n로밍 이용 내역을 확인해 상세 내역을 안내함.\n고객이 청구서를 다시 확인하기로 함.',
  '통화 중 끊김이 자주 발생한다고 불만을 제기함.\n기지국 점검 일정을 확인한 뒤 다시 연락하기로 함.',
  '약정 만료 전 해지를 요청함. 위약금과 해지 절차를 안내함.',
  '매장 위치와 영업시간을 문의함.',
]
const MINUTE = 60_000

export const SEED_COUNT = 45

export const store: {
  consultations: ConsultationDetail[]
  summaries: Map<number, { summary: Summary; content: string }>
  summaryJobs: Map<number, SummaryJob>
} = {
  consultations: [],
  summaries: new Map(),
  summaryJobs: new Map(),
}

export function resetStore() {
  const now = Math.floor(Date.now() / MINUTE) * MINUTE
  store.summaries.clear()
  store.summaryJobs.clear()
  store.consultations = Array.from({ length: SEED_COUNT }, (_, index) => {
    const consultedTime = now - (index + 1) * 197 * MINUTE
    const createdAt = new Date(consultedTime + (index % 4 === 3 ? 600 : 12) * MINUTE).toISOString()
    return {
      id: SEED_COUNT - index,
      customerName: NAMES[index % NAMES.length],
      customerPhone: `010${String(12345678 + index * 1111)}`,
      type: TYPES[index % TYPES.length],
      content: CONTENTS[index % CONTENTS.length],
      consultedAt: new Date(consultedTime).toISOString(),
      status: STATUSES[index % STATUSES.length],
      createdAt,
      updatedAt: createdAt,
      version: 0,
    }
  })
}

export function findConsultation(id: number) {
  return store.consultations.find((item) => item.id === id)
}

export function isDuplicate(request: ConsultationRequest, exceptId?: number) {
  return store.consultations.some(
    (item) =>
      item.id !== exceptId &&
      item.customerName === request.customerName &&
      item.customerPhone === request.customerPhone &&
      item.type === request.type &&
      new Date(item.consultedAt).getTime() === new Date(request.consultedAt).getTime(),
  )
}

resetStore()
