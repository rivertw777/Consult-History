import { act, screen, waitFor, within } from '@testing-library/react'
import { http, HttpResponse } from 'msw/http'
import { delay } from 'msw/utils/delay'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { findConsultation } from '@/mocks/consultationStore'
import { problem } from '@/mocks/handlers'
import { server } from '@/mocks/server'
import { renderApp } from '@/test/renderApp'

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
    server.use(
      http.put('/api/consultations/45', () => problem(409, '이미 등록된 상담입니다. 목록에서 확인해 주세요.')),
    )
    const { user } = renderApp(PATH)
    await detail()

    await user.click(button('수정'))
    await user.type(screen.getByLabelText('고객명'), '님')
    await user.click(button('저장'))

    expect(await screen.findByRole('alert')).toHaveTextContent('이미 등록된 상담입니다.')
    expect(screen.getByLabelText('고객명')).toHaveValue('김민수님')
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
    Object.assign(findConsultation(45)!, { status: 'COMPLETED', content: '다른 상담사가 고침' })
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
  }

  it('버튼을 누르면 요약하고 결과를 표시한다', async () => {
    Object.assign(findConsultation(45)!, { content: '요금 문의\n내역 안내', type: 'COMPLAINT' })
    const { user } = renderApp(PATH)

    await user.click(await within(await panel()).findByRole('button', { name: 'AI 요약' }))
    expect(button('AI 요약')).toBeDisabled()
    expect(await screen.findByRole('button', { name: '다시 요약' })).toBeEnabled()
    expect(await panel()).toHaveTextContent('카테고리요금고객 감정부정')
  })

  it('요약에 실패하면 메시지를 표시하고 기존 요약을 유지한다', async () => {
    const { user } = renderApp(PATH)
    await user.click(await within(await panel()).findByRole('button', { name: 'AI 요약' }))
    await screen.findByRole('button', { name: '다시 요약' })
    server.use(
      http.post('/api/consultations/45/summary', () =>
        problem(502, 'AI 요약에 실패했습니다. 잠시 후 다시 시도해 주세요.'),
      ),
    )

    await user.click(button('다시 요약'))

    expect(await screen.findByRole('alert')).toHaveTextContent('AI 요약에 실패했습니다.')
    expect(await panel()).toHaveTextContent('카테고리')
    expect(button('다시 요약')).toBeEnabled()
  })

  it('요약하는 중에 나갔다 돌아와도 다시 요청할 수 없고, 끝나면 결과를 표시한다', async () => {
    server.use(
      http.post('/api/consultations/45/summary', async () => {
        await delay(300)
        return HttpResponse.json(SUMMARY)
      }),
    )
    const { router, user } = renderApp(PATH)
    await user.click(await within(await panel()).findByRole('button', { name: 'AI 요약' }))

    await act(() => router.navigate('/'))
    await act(() => router.navigate(PATH))

    expect(await within(await panel()).findByRole('button', { name: 'AI 요약' })).toBeDisabled()
    expect(await panel()).toHaveTextContent('요약하는 중')
    expect(await screen.findByText('새 요약')).toBeVisible()
  })

  it('먼저 시작한 조회가 늦게 끝나도 새 요약을 유지한다', async () => {
    const { router, user } = renderApp(PATH)
    await within(await panel()).findByRole('button', { name: 'AI 요약' })
    await act(() => router.navigate('/'))
    server.use(
      http.get('/api/consultations/45/summary', async () => {
        await delay(200)
        return problem(404, '아직 요약이 없습니다.')
      }),
      http.post('/api/consultations/45/summary', () => HttpResponse.json(SUMMARY)),
    )
    await act(() => router.navigate(PATH))

    await user.click(await within(await panel()).findByRole('button', { name: 'AI 요약' }))
    expect(await screen.findByText('새 요약')).toBeVisible()
    await act(() => delay(300))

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
