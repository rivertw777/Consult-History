import { http, HttpResponse } from 'msw/http'
import { delay } from 'msw/utils/delay'
import type {
  ConsultationRequest,
  ConsultationType,
  ConsultationUpdateRequest,
  StatsPeriod,
} from '@/features/consultations/types'
import type { Summary } from '@/features/summary/types'
import { findConsultation, isDuplicate, store } from './consultationStore'

export function problem(status: number, detail: string, errors?: { field: string; message: string }[]) {
  return HttpResponse.json(
    { status, detail, errors },
    { status, headers: { 'Content-Type': 'application/problem+json' } },
  )
}

const notFound = () => problem(404, '상담을 찾을 수 없습니다.')

const HOUR = 3_600_000
const kstDay = (time: number) => Math.floor((time + 9 * HOUR) / (24 * HOUR))

const PERIOD_DAYS: Record<StatsPeriod, number> = {
  TODAY: 1,
  LAST_7_DAYS: 7,
  LAST_30_DAYS: 30,
  LAST_365_DAYS: 365,
  ALL: Infinity,
}

export const handlers = [
  http.get('/api/consultations', async ({ request }) => {
    await delay()
    const params = new URL(request.url).searchParams
    const cursor = params.get('cursor')
    const start = cursor === null ? 0 : Number(cursor)
    if (Number.isNaN(start)) return problem(400, '요청 형식이 올바르지 않습니다.')

    const sort = params.get('sort') ?? 'CONSULTED_AT_DESC'
    const sortKey = sort.startsWith('CREATED_AT') ? 'createdAt' : 'consultedAt'
    const direction = sort.endsWith('_ASC') ? -1 : 1
    const matched = store.consultations
      .filter((item) => !params.has('type') || item.type === params.get('type'))
      .filter((item) => !params.has('status') || item.status === params.get('status'))
      .filter((item) =>
        item.customerName.toLowerCase().includes((params.get('customerName') ?? '').toLowerCase()),
      )
      .toSorted((a, b) => direction * (Date.parse(b[sortKey]) - Date.parse(a[sortKey]) || b.id - a.id))
    const end = start + Number(params.get('size') ?? 20)
    return HttpResponse.json({
      items: matched.slice(start, end).map((item) => ({ ...item, content: undefined, version: undefined })),
      nextCursor: end < matched.length ? String(end) : null,
    })
  }),

  http.get('/api/consultations/stats', async ({ request }) => {
    await delay()
    const period = new URL(request.url).searchParams.get('period') || 'TODAY'
    if (!Object.hasOwn(PERIOD_DAYS, period)) {
      return problem(400, '입력값이 올바르지 않습니다.', [
        { field: 'period', message: '값의 형식이 올바르지 않습니다.' },
      ])
    }
    const createdWithin = (days: number) =>
      store.consultations.filter((item) => kstDay(Date.now()) - kstDay(Date.parse(item.createdAt)) < days)
    const matched = createdWithin(PERIOD_DAYS[period as StatsPeriod])
    const count = (type: ConsultationType) => matched.filter((item) => item.type === type).length
    return HttpResponse.json({
      todayCount: createdWithin(1).length,
      typeCounts: {
        INQUIRY: count('INQUIRY'),
        COMPLAINT: count('COMPLAINT'),
        REQUEST: count('REQUEST'),
        ETC: count('ETC'),
      },
    })
  }),

  http.post('/api/consultations', async ({ request }) => {
    await delay()
    const body = (await request.json()) as ConsultationRequest
    if (isDuplicate(body)) return problem(409, '이미 등록된 상담입니다. 목록에서 확인해 주세요.')
    const now = new Date().toISOString()
    const id = Math.max(0, ...store.consultations.map((item) => item.id)) + 1
    const created = { ...body, id, createdAt: now, updatedAt: now, version: 0 }
    store.consultations.push(created)
    return HttpResponse.json(created, { status: 201 })
  }),

  http.get('/api/consultations/:id', async ({ params }) => {
    await delay()
    const found = findConsultation(Number(params.id))
    return found ? HttpResponse.json(found) : notFound()
  }),

  http.put('/api/consultations/:id', async ({ params, request }) => {
    await delay()
    const found = findConsultation(Number(params.id))
    const body = (await request.json()) as ConsultationUpdateRequest
    if (!found) return notFound()
    if (body.version !== found.version) {
      return problem(409, '그사이 수정된 상담입니다. 최신 내용을 확인한 뒤 다시 수정해 주세요.')
    }
    if (isDuplicate(body, found.id)) {
      return problem(409, '고객명, 연락처, 상담 유형, 상담 일시가 모두 같은 상담이 이미 있습니다.')
    }
    Object.assign(found, body, { updatedAt: new Date().toISOString(), version: found.version + 1 })
    return HttpResponse.json(found)
  }),

  http.get('/api/consultations/:id/summary', async ({ params }) => {
    await delay()
    const summary = store.summaries.get(Number(params.id))
    return summary ? HttpResponse.json(summary) : problem(404, '아직 요약이 없습니다.')
  }),

  http.post('/api/consultations/:id/summary', async ({ params }) => {
    await delay()
    const found = findConsultation(Number(params.id))
    if (!found) return notFound()
    const summary: Summary = {
      consultationId: found.id,
      summary: found.content.split('\n').filter(Boolean).slice(0, 3).join('\n'),
      category: found.content.includes('요금') ? 'BILLING' : found.content.includes('해지') ? 'CANCELLATION' : 'ETC',
      sentiment: found.type === 'COMPLAINT' ? 'NEGATIVE' : 'NEUTRAL',
      model: 'mock',
      createdAt: new Date().toISOString(),
    }
    store.summaries.set(found.id, summary)
    return HttpResponse.json(summary)
  }),
]
