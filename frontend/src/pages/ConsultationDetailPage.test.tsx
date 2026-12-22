import { act, screen, waitFor, within } from '@testing-library/react'
import { http, HttpResponse } from 'msw/http'
import { delay } from 'msw/utils/delay'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import type { SummaryJob } from '@/features/summary/types'
import { findConsultation } from '@/mocks/consultationStore'
import { problem } from '@/mocks/handlers'
import { server } from '@/mocks/server'
import { renderApp } from '@/test/renderApp'

// 2초 간격 그대로면 요약 테스트마다 2초씩 기다린다
vi.mock('@/features/summary/pollInterval', () => ({ POLL_INTERVAL: 20 }))

const PATH = '/consultations/45'
const CONTENT = '첫 줄\n\n<script>alert(1)</script>'

const button = (name: string) => screen.getByRole('button', { name })
const detail = () => screen.findByRole('region', { name: '상담 상세' })

beforeEach(() => {
  Object.assign(findConsultation(45)!, { content: CONTENT, consultedAt: '2026-12-01T01:30:00Z' })
})

describe('상담 상세 화면', () => {
  it('상담 내용을 글자 그대로 표시한다', async () => {
    renderApp(PATH)

    expect(await detail()).toHaveTextContent('2026.12.01 10:30')
    expect(screen.getByText((_, element) => element?.tagName === 'P' && element.textContent === CONTENT)).toBeVisible()
  })

  it.each(['/consultations/999', '/consultations/abc'])('%s로 접속하면 안내와 목록 링크를 표시한다', async (path) => {
    renderApp(path)

    expect(await screen.findByText('상담을 찾을 수 없습니다')).toBeVisible()
    expect(screen.getByRole('link', { name: '목록으로' })).toHaveAttribute('href', '/')
  })

  it('ID가 서버의 숫자 범위를 벗어나도 안내와 목록 링크를 표시한다', async () => {
    server.use(http.get('/api/consultations/:id', () => problem(400, '요청 형식이 올바르지 않습니다.')))
    renderApp('/consultations/99999999999999999999')

    expect(await screen.findByText('상담을 찾을 수 없습니다')).toBeVisible()
    expect(screen.getByRole('link', { name: '목록으로' })).toHaveAttribute('href', '/')
  })

  it('사이드바에서 상담 목록 메뉴가 선택되어 있고, 누르면 목록으로 간다', async () => {
    const { router, user } = renderApp(PATH)
    const menu = within(screen.getByRole('navigation', { name: '메뉴' })).getByRole('link', { name: '상담 목록' })
    expect(menu).toHaveAttribute('aria-current', 'page')

    await user.click(menu)

    await waitFor(() => expect(router.state.location.pathname).toBe('/'))
  })

  it('주소로 직접 들어오면 목록으로 링크는 목록 첫 페이지로 간다', async () => {
    const { router, user } = renderApp(PATH)

    await user.click(await screen.findByRole('link', { name: '목록으로' }))

    await waitFor(() => expect(router.state.location.pathname + router.state.location.search).toBe('/'))
  })

  it('처리 상태만 바꿔 저장하면 나머지 항목은 그대로다', async () => {
    const before = { ...findConsultation(45)! }
    const { user } = renderApp(PATH)
    await detail()

    await user.click(button('수정'))
    expect(screen.getByLabelText('상담 일시')).toHaveValue('2026-12-01T10:30')
    await user.selectOptions(screen.getByLabelText('처리 상태'), '완료')
    await user.click(button('저장'))

    await waitFor(async () => expect(await detail()).toHaveTextContent('처리 상태완료'))
    expect(findConsultation(45)).toEqual({
      ...before,
      status: 'COMPLETED',
      consultedAt: '2026-12-01T10:30:00+09:00',
      updatedAt: expect.any(String),
      version: before.version + 1,
    })
  })

  it('취소하면 고친 내용을 버린다', async () => {
    const { user } = renderApp(PATH)
    await detail()

    await user.click(button('수정'))
    await user.type(screen.getByLabelText('고객명'), '아님')
    await user.click(button('취소'))
    expect(screen.getByText('김민수')).toBeVisible()

    await user.click(button('수정'))
    expect(screen.getByLabelText('고객명')).toHaveValue('김민수')
  })

  it('저장하는 동안에는 취소할 수 없다', async () => {
    const { user } = renderApp(PATH)
    await detail()

    await user.click(button('수정'))
    await user.type(screen.getByLabelText('고객명'), '님')
    await user.click(button('저장'))

    expect(button('취소')).toBeDisabled()
    expect(await screen.findByText('김민수님')).toBeVisible()
  })

  it('바꾼 값 없이 저장하면 요청을 보내지 않고 상세 보기로 돌아간다', async () => {
    const before = { ...findConsultation(45)! }
    const { user } = renderApp(PATH)
    await detail()

    await user.click(button('수정'))
    await user.click(button('저장'))

    await waitFor(() => expect(button('수정')).toBeVisible())
    expect(findConsultation(45)).toEqual(before)
  })

  it('수정을 시작하거나 끝내면 포커스를 제목으로 옮긴다', async () => {
    const { user } = renderApp(PATH)
    await detail()

    await user.click(button('수정'))
    expect(screen.getByRole('heading', { name: '상담 수정' })).toHaveFocus()
    await user.tab()
    expect(screen.getByLabelText('고객명')).toHaveFocus()

    await user.click(button('취소'))
    expect(screen.getByRole('heading', { name: '상담 상세' })).toHaveFocus()

    await user.click(button('수정'))
    await user.type(screen.getByLabelText('고객명'), '님')
    await user.click(button('저장'))
    await waitFor(() => expect(screen.getByRole('heading', { name: '상담 상세' })).toHaveFocus())
  })

  it('저장에 실패하면 메시지를 표시하고 수정하던 값을 유지한다', async () => {
    server.use(http.put('/api/consultations/45', () => problem(500, '일시적인 오류가 발생했습니다.')))
    const { user } = renderApp(PATH)
    await detail()

    await user.click(button('수정'))
    await user.type(screen.getByLabelText('고객명'), '님')
    await user.click(button('저장'))

    expect(await screen.findByRole('alert')).toHaveTextContent('일시적인 오류가 발생했습니다.')
    expect(screen.getByLabelText('고객명')).toHaveValue('김민수님')
  })

  it('다른 상담과 같아지면 메시지만 표시하고 목록 링크는 보여주지 않는다', async () => {
    const { customerName, customerPhone, type, consultedAt } = findConsultation(45)!
    Object.assign(findConsultation(44)!, { customerName: `${customerName}님`, customerPhone, type, consultedAt })
    const { user } = renderApp(PATH)
    await detail()

    await user.click(button('수정'))
    await user.type(screen.getByLabelText('고객명'), '님')
    await user.click(button('저장'))

    expect(await screen.findByRole('alert')).toHaveTextContent('모두 같은 상담이 이미 있습니다.')
    expect(screen.queryByRole('link', { name: '목록으로 가기' })).not.toBeInTheDocument()
    expect(screen.getByLabelText('고객명')).toHaveValue('김민수님')
  })

  it('다른 사람이 먼저 수정했으면 저장을 거부하고, 취소하면 최신 내용을 불러와 다시 수정할 수 있다', async () => {
    const { user } = renderApp(PATH)
    await detail()

    await user.click(button('수정'))
    Object.assign(findConsultation(45)!, { content: '다른 상담사가 고침', version: 1 })
    await user.type(screen.getByLabelText('고객명'), '님')
    await user.click(button('저장'))
    expect(await screen.findByRole('alert')).toHaveTextContent('그사이 수정된 상담입니다.')
    expect(screen.getByLabelText('고객명')).toHaveValue('김민수님')

    await user.click(button('취소'))
    expect(await screen.findByText('다른 상담사가 고침')).toBeVisible()
    await waitFor(() => expect(button('수정')).toBeEnabled())
    await user.click(button('수정'))
    await user.type(screen.getByLabelText('고객명'), '님')
    await user.click(button('저장'))

    expect(await screen.findByText('김민수님')).toBeVisible()
    expect(findConsultation(45)).toMatchObject({ content: '다른 상담사가 고침', version: 2 })
  })

  it('저장됐지만 응답이 끊기면 다시 저장할 때 알리고, 취소하면 저장된 내용을 표시한다', async () => {
    server.use(
      http.put(
        '/api/consultations/45',
        () => {
          Object.assign(findConsultation(45)!, { customerName: '김민수님', version: 1 })
          return HttpResponse.error()
        },
        { once: true },
      ),
    )
    const { user } = renderApp(PATH)
    await detail()

    await user.click(button('수정'))
    await user.type(screen.getByLabelText('고객명'), '님')
    await user.click(button('저장'))
    expect(await screen.findByRole('alert')).toHaveTextContent('서버에 연결할 수 없습니다.')
    await user.click(button('저장'))
    await waitFor(() => expect(screen.getByRole('alert')).toHaveTextContent('그사이 수정된 상담입니다.'))
    await user.click(button('취소'))

    expect(await screen.findByText('김민수님')).toBeVisible()
  })
})

describe('이미 본 상담을 다시 열 때', () => {
  afterEach(() => {
    vi.useRealTimers()
  })

  async function leaveForOneMinute() {
    const app = renderApp(PATH)
    await detail()
    await screen.findByRole('button', { name: 'AI 요약' })
    await act(() => app.router.navigate('/'))
    await screen.findByRole('table')
    vi.useFakeTimers({ toFake: ['Date'], now: Date.now() + 60_000 })
    return app
  }

  it('최신 값을 불러온 뒤에만 수정할 수 있어 다른 사람의 수정을 덮어쓰지 않는다', async () => {
    const { router, user } = await leaveForOneMinute()
    Object.assign(findConsultation(45)!, { status: 'COMPLETED', content: '다른 상담사가 고침', version: 1 })
    server.use(
      http.get('/api/consultations/45', async () => {
        await delay(100)
        return HttpResponse.json(findConsultation(45))
      }),
    )

    await act(() => router.navigate(PATH))
    await detail()
    expect(button('수정')).toBeDisabled()
    await waitFor(() => expect(button('수정')).toBeEnabled())
    await user.click(button('수정'))
    await user.type(screen.getByLabelText('고객명'), '님')
    await user.click(button('저장'))

    expect(await screen.findByText('김민수님')).toBeVisible()
    expect(findConsultation(45)).toMatchObject({ status: 'COMPLETED', content: '다른 상담사가 고침' })
  })

  it('폼을 연 동안 상담을 다시 불러와도 다른 사람의 수정을 덮어쓰지 않는다', async () => {
    const { router, user } = await leaveForOneMinute()
    server.use(http.get('/api/consultations/45', () => problem(500, '일시적인 오류가 발생했습니다.')))
    await act(() => router.navigate(PATH))
    const retry = await screen.findByRole('button', { name: '다시 시도' })
    await user.click(button('수정'))
    server.resetHandlers()
    Object.assign(findConsultation(45)!, { content: '다른 상담사가 고침', version: 1 })
    await user.click(retry)
    await waitFor(() => expect(retry).not.toBeInTheDocument())

    await user.type(screen.getByLabelText('고객명'), '님')
    await user.click(button('저장'))

    expect(await screen.findByRole('alert')).toHaveTextContent('그사이 수정된 상담입니다.')
    expect(findConsultation(45)).toMatchObject({ customerName: '김민수', content: '다른 상담사가 고침' })
  })

  it('다시 불러오다 실패하면 오류를 표시하고 기존 상담과 요약을 유지한다', async () => {
    const { router } = await leaveForOneMinute()
    const fail = () => problem(500, '일시적인 오류가 발생했습니다.')
    server.use(http.get('/api/consultations/45', fail), http.get('/api/consultations/45/summary', fail))

    await act(() => router.navigate(PATH))

    await waitFor(() => expect(screen.getAllByRole('alert')).toHaveLength(2))
    expect(await detail()).toHaveTextContent('첫 줄')
    expect(button('AI 요약')).toBeVisible()
  })
})

describe('AI 요약', () => {
  const panel = () => screen.findByRole('region', { name: 'AI 요약' })
  const SUMMARY = {
    consultationId: 45,
    summary: '새 요약',
    category: 'BILLING',
    sentiment: 'NEUTRAL',
    model: 'mock',
    createdAt: '2026-12-01T01:30:00Z',
    contentChanged: false,
  }
  const job = (status: SummaryJob['status'], createdAt = new Date().toISOString()): SummaryJob => ({
    id: 1,
    consultationId: 45,
    status,
    createdAt,
  })
  const respondJob = (value: SummaryJob) =>
    server.use(http.get('/api/consultations/45/summary-job', () => HttpResponse.json(value)))

  it('버튼을 누르면 요약하고 결과를 표시한다', async () => {
    Object.assign(findConsultation(45)!, { content: '요금 문의\n내역 안내', type: 'COMPLAINT' })
    const { user } = renderApp(PATH)

    await user.click(await within(await panel()).findByRole('button', { name: 'AI 요약' }))
    expect(button('AI 요약')).toBeDisabled()
    expect(await screen.findByRole('button', { name: '다시 요약' })).toBeEnabled()
    expect(await panel()).toHaveTextContent('카테고리요금고객 감정부정')
  })

  it('요약한 뒤 상담 내용을 고치면 바뀌었다고 알리고, 다시 요약하면 사라진다', async () => {
    const NOTICE = /상담 내용이 바뀌었습니다/
    const { user } = renderApp(PATH)
    await user.click(await within(await panel()).findByRole('button', { name: 'AI 요약' }))
    await screen.findByRole('button', { name: '다시 요약' })
    expect(screen.queryByText(NOTICE)).not.toBeInTheDocument()

    await user.click(button('수정'))
    await user.type(screen.getByLabelText('상담 내용'), ' 추가 안내함')
    await user.click(button('저장'))
    expect(await screen.findByText(NOTICE)).toBeVisible()

    await user.click(button('다시 요약'))
    await waitFor(() => expect(screen.queryByText(NOTICE)).not.toBeInTheDocument())
  })

  it('다른 사람이 상담 내용을 고쳐 저장이 거부되면, 취소할 때 내용이 바뀌었다고 알린다', async () => {
    const { user } = renderApp(PATH)
    await user.click(await within(await panel()).findByRole('button', { name: 'AI 요약' }))
    await screen.findByRole('button', { name: '다시 요약' })

    await user.click(button('수정'))
    Object.assign(findConsultation(45)!, { content: '다른 상담사가 고침', version: 1 })
    await user.type(screen.getByLabelText('고객명'), '님')
    await user.click(button('저장'))
    await screen.findByRole('alert')
    await user.click(button('취소'))

    expect(await screen.findByText(/상담 내용이 바뀌었습니다/)).toBeVisible()
  })

  it('요약한 뒤 처리 상태만 고치면 상담 내용이 바뀌었다고 알리지 않는다', async () => {
    const { user } = renderApp(PATH)
    await user.click(await within(await panel()).findByRole('button', { name: 'AI 요약' }))
    await screen.findByRole('button', { name: '다시 요약' })
    let refetched = false
    server.events.on('request:start', ({ request }) => {
      if (request.method === 'GET' && request.url.endsWith('/summary')) refetched = true
    })

    await user.click(button('수정'))
    await user.selectOptions(screen.getByLabelText('처리 상태'), '완료')
    await user.click(button('저장'))

    await waitFor(() => expect(refetched).toBe(true))
    await act(() => delay(100))
    expect(screen.queryByText(/상담 내용이 바뀌었습니다/)).not.toBeInTheDocument()
    server.events.removeAllListeners()
  })

  it('요약에 실패하면 메시지를 표시하고 기존 요약을 유지한다', async () => {
    const { user } = renderApp(PATH)
    await user.click(await within(await panel()).findByRole('button', { name: 'AI 요약' }))
    await screen.findByRole('button', { name: '다시 요약' })
    respondJob({ ...job('FAILED'), id: 2 })

    await user.click(button('다시 요약'))

    expect(await screen.findByRole('alert')).toHaveTextContent('AI 요약에 실패했습니다.')
    expect(await panel()).toHaveTextContent('카테고리')
    expect(button('다시 요약')).toBeEnabled()
  })

  it.each([
    ['SUCCEEDED', '새 요약'],
    ['FAILED', 'AI 요약에 실패했습니다. 잠시 후 다시 시도해 주세요.'],
  ] as const)('요청하는 사이에 다른 작업이 %s로 끝났으면 그 결과를 표시한다', async (status, text) => {
    const { user } = renderApp(PATH)
    const target = await within(await panel()).findByRole('button', { name: 'AI 요약' })
    server.use(
      http.post('/api/consultations/45/summary-job', () => HttpResponse.json(job(status), { status: 202 })),
      http.get('/api/consultations/45/summary', () => HttpResponse.json(SUMMARY)),
    )

    await user.click(target)

    expect(await screen.findByText(text)).toBeVisible()
  })

  it('요청 자체가 실패하면 메시지를 표시하고 다시 누를 수 있다', async () => {
    server.use(
      http.post('/api/consultations/45/summary-job', () => problem(500, '일시적인 오류가 발생했습니다.')),
    )
    const { user } = renderApp(PATH)

    await user.click(await within(await panel()).findByRole('button', { name: 'AI 요약' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('일시적인 오류가 발생했습니다.')
    expect(button('AI 요약')).toBeEnabled()
  })

  it('빠르게 두 번 눌러도 한 번만 요청한다', async () => {
    let requests = 0
    server.events.on('request:start', ({ request }) => {
      if (request.method === 'POST') requests += 1
    })
    renderApp(PATH)
    const target = await within(await panel()).findByRole('button', { name: 'AI 요약' })

    // userEvent는 클릭 사이에 화면을 다시 그려 버튼이 이미 비활성화된다
    act(() => {
      target.click()
      target.click()
    })

    await screen.findByRole('button', { name: '다시 요약' })
    expect(requests).toBe(1)
    server.events.removeAllListeners()
  })

  it('이미 요약 중인 상담을 열면 버튼을 누를 수 없고, 끝나면 새 요약을 표시한다', async () => {
    respondJob(job('RUNNING'))
    renderApp(PATH)

    expect(await within(await panel()).findByText('요약하는 중')).toBeVisible()
    expect(await screen.findByRole('button', { name: 'AI 요약' })).toBeDisabled()
    expect(await panel()).not.toHaveTextContent('평소보다 오래')

    server.use(http.get('/api/consultations/45/summary', () => HttpResponse.json(SUMMARY)))
    respondJob(job('SUCCEEDED'))
    expect(await screen.findByText('새 요약')).toBeVisible()
    await waitFor(() => expect(button('다시 요약')).toBeEnabled())
  })

  it('2분이 넘도록 끝나지 않으면 오래 걸린다고 알린다', async () => {
    respondJob(job('PENDING', new Date(Date.now() - 121_000).toISOString()))
    renderApp(PATH)

    expect(await within(await panel()).findByText(/평소보다 오래 걸리고 있습니다/)).toBeVisible()
    expect(await panel()).toHaveTextContent('요약하는 중')
  })

  it('상태 조회가 실패하면 오류를 표시하고, 다시 시도할 수 있다', async () => {
    server.use(
      http.get('/api/consultations/45/summary-job', () => problem(500, '일시적인 오류가 발생했습니다.')),
    )
    const { user } = renderApp(PATH)
    const retry = await within(await panel()).findByRole('button', { name: '다시 시도' })

    server.resetHandlers()
    await user.click(retry)

    await waitFor(() => expect(retry).not.toBeInTheDocument())
  })

  it('화면을 여는 사이에 작업이 끝나 이전 요약을 받았으면 새 요약을 다시 조회한다', async () => {
    let calls = 0
    server.use(
      http.get('/api/consultations/45/summary', () => {
        calls += 1
        return calls > 1 ? HttpResponse.json(SUMMARY) : problem(404, '아직 요약이 없습니다.')
      }),
    )
    respondJob(job('SUCCEEDED'))
    renderApp(PATH)

    expect(await screen.findByText('새 요약')).toBeVisible()
  })

  it('이미 끝난 작업의 요약을 받았으면 다시 조회하지 않는다', async () => {
    let calls = 0
    server.use(
      http.get('/api/consultations/45/summary', () => {
        calls += 1
        return HttpResponse.json(SUMMARY)
      }),
    )
    respondJob(job('SUCCEEDED', '2026-12-01T01:29:00Z'))
    renderApp(PATH)

    expect(await screen.findByText('새 요약')).toBeVisible()
    await act(() => delay(100))
    expect(calls).toBe(1)
  })

  it('먼저 시작한 요약 조회가 늦게 끝나도 새 요약을 유지한다', async () => {
    const { router, user } = renderApp(PATH)
    await within(await panel()).findByRole('button', { name: 'AI 요약' })
    await act(() => router.navigate('/'))
    let calls = 0
    server.use(
      http.get('/api/consultations/45/summary', async () => {
        calls += 1
        if (calls > 1) return HttpResponse.json(SUMMARY)
        await delay(300)
        return problem(404, '아직 요약이 없습니다.')
      }),
    )
    await act(() => router.navigate(PATH))

    await user.click(await within(await panel()).findByRole('button', { name: 'AI 요약' }))
    expect(await screen.findByText('새 요약')).toBeVisible()
    await act(() => delay(400))

    expect(screen.getByText('새 요약')).toBeVisible()
  })

  it('요약 조회만 실패하면 상담 상세는 정상 표시한다', async () => {
    server.use(
      http.get('/api/consultations/45/summary', () => problem(500, '일시적인 오류가 발생했습니다.')),
    )
    renderApp(PATH)

    expect(await within(await panel()).findByRole('alert')).toBeVisible()
    expect(await detail()).toHaveTextContent('김민수')
  })
})
