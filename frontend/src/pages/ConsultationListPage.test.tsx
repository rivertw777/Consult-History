import { act, screen, waitFor, within } from '@testing-library/react'
import { http, HttpResponse } from 'msw/http'
import { delay } from 'msw/utils/delay'
import { describe, expect, it } from 'vitest'
import { store } from '@/mocks/consultationStore'
import { problem } from '@/mocks/handlers'
import { server } from '@/mocks/server'
import { renderApp } from '@/test/renderApp'

const table = () => screen.findByRole('table')
const rows = async () => within(await table()).getAllByRole('row').slice(1)
const button = (name: string) => screen.getByRole('button', { name })

describe('상담 목록 화면', () => {
  it('최신 상담 20건을 한국어 이름으로 표시한다', async () => {
    renderApp('/')

    const items = await rows()
    expect(items).toHaveLength(20)
    expect(items[0]).toHaveTextContent('김민수010-1234-5678문의접수')
    expect(button('이전')).toBeDisabled()
  })

  it('필터와 검색어를 유지한 채 페이지를 이동하고, 필터를 바꾸면 첫 페이지로 간다', async () => {
    store.consultations.forEach((item) => (item.type = 'COMPLAINT'))
    const { router, user } = renderApp('/')
    await table()

    await user.selectOptions(screen.getByLabelText('상담 유형'), '불만')
    await waitFor(() => expect(button('다음')).toBeEnabled())
    await user.click(button('다음'))
    await waitFor(() => expect(router.state.location.search).toBe('?type=COMPLAINT&cursor=20'))

    await waitFor(() => expect(button('다음')).toBeEnabled())
    await user.click(button('다음'))
    await waitFor(async () => expect(await rows()).toHaveLength(5))
    expect(button('다음')).toBeDisabled()

    await user.click(button('이전'))
    await waitFor(() => expect(router.state.location.search).toBe('?type=COMPLAINT&cursor=20'))

    await user.selectOptions(screen.getByLabelText('처리 상태'), '완료')
    await waitFor(() => expect(router.state.location.search).toBe('?type=COMPLAINT&status=COMPLETED'))
  })

  it('Enter로 고객명을 검색하고, 전체를 고르면 필터를 해제한다', async () => {
    const { router, user } = renderApp('/?type=INQUIRY')
    await table()

    await user.type(screen.getByRole('searchbox', { name: '고객명 검색' }), ' 남궁 {Enter}')
    await user.selectOptions(screen.getByLabelText('상담 유형'), '전체')

    await waitFor(() => expect(new URLSearchParams(router.state.location.search).toString()).toBe(
      new URLSearchParams({ customerName: '남궁' }).toString(),
    ))
    await waitFor(async () => expect(await rows()).toHaveLength(6))
  })

  it('Enter로 검색해도 포커스가 남고, 뒤로 가면 검색란도 이전 검색어로 바뀐다', async () => {
    const { router, user } = renderApp('/?customerName=김민수')
    await table()
    const search = screen.getByRole('searchbox', { name: '고객명 검색' })

    await user.clear(search)
    await user.type(search, '남궁{Enter}')
    await waitFor(async () => expect((await rows())[0]).toHaveTextContent('남궁민'))
    expect(search).toHaveFocus()

    await act(() => router.navigate(-1))
    expect(search).toHaveValue('김민수')
  })

  it('상세에서 뒤로 가면 필터와 페이지를 유지한다', async () => {
    const { router, user } = renderApp('/?cursor=20')
    const [first] = await rows()

    await user.click(within(first).getByRole('link'))
    await screen.findByRole('heading', { name: '상담 내용' })
    await act(() => router.navigate(-1))

    expect(router.state.location.search).toBe('?cursor=20')
  })

  it('상세의 목록으로 링크로 돌아와도 이전은 앞 페이지로 간다', async () => {
    const { router, user } = renderApp('/')
    await table()
    for (const cursor of ['20', '40']) {
      await waitFor(() => expect(button('다음')).toBeEnabled())
      await user.click(button('다음'))
      await waitFor(() => expect(router.state.location.search).toBe(`?cursor=${cursor}`))
    }
    await waitFor(async () => expect(await rows()).toHaveLength(5))

    await user.click(within((await rows())[0]).getByRole('link'))
    await user.click(await screen.findByRole('link', { name: '목록으로' }))
    await waitFor(() => expect(router.state.location.search).toBe('?cursor=40'))
    await user.click(button('이전'))

    await waitFor(() => expect(router.state.location.search).toBe('?cursor=20'))
  })

  it('커서가 있는 URL을 직접 열면 이전은 첫 페이지로 간다', async () => {
    const { router, user } = renderApp('/?type=INQUIRY&cursor=5')
    await table()

    await user.click(button('이전'))

    await waitFor(() => expect(router.state.location.search).toBe('?type=INQUIRY'))
  })

  it('URL의 잘못된 조건과 커서는 무시한다', async () => {
    const { router } = renderApp('/?type=ABC&status=RECEIVED&cursor=abc')

    expect(await rows()).toHaveLength(15)
    expect(router.state.location.search).toBe('?status=RECEIVED')
    expect(screen.getByLabelText('상담 유형')).toHaveDisplayValue('전체')
  })

  it('필터를 연달아 바꾸면 늦게 온 앞 응답을 무시한다', async () => {
    const { user } = renderApp('/')
    await table()
    server.use(
      http.get('/api/consultations', async ({ request }) => {
        const type = new URL(request.url).searchParams.get('type')
        await delay(type === 'INQUIRY' ? 150 : 10)
        const item = { ...store.consultations[0], customerName: `${type} 결과` }
        return HttpResponse.json({ items: [item], nextCursor: null })
      }),
    )

    await user.selectOptions(screen.getByLabelText('상담 유형'), '문의')
    await user.selectOptions(screen.getByLabelText('상담 유형'), '불만')

    expect(await screen.findByText('COMPLAINT 결과')).toBeVisible()
    await act(() => delay(200))
    expect(screen.getByText('COMPLAINT 결과')).toBeVisible()
  })

  it('조건에 맞는 상담이 없으면 표 대신 안내를 표시한다', async () => {
    renderApp('/?customerName=없는이름')

    expect(await screen.findByText('조건에 맞는 상담이 없습니다')).toBeVisible()
    expect(screen.queryByRole('table')).not.toBeInTheDocument()
  })

  it('목록 조회에 실패하면 오류를 표시하고 다시 시도할 수 있다', async () => {
    server.use(
      http.get('/api/consultations', () => problem(500, '일시적인 오류가 발생했습니다.'), { once: true }),
    )
    const { user } = renderApp('/')

    expect(await screen.findByRole('alert')).toHaveTextContent('일시적인 오류가 발생했습니다.')
    await user.click(button('다시 시도'))

    expect(await rows()).toHaveLength(20)
  })

  it('다시 불러오다 실패하면 오류를 표시하고 기존 목록과 통계를 유지한다', async () => {
    const { router, user } = renderApp('/')
    await screen.findByText('12')
    await user.click(within((await rows())[0]).getByRole('link'))
    await screen.findByRole('heading', { name: '상담 내용' })
    const fail = () => problem(500, '일시적인 오류가 발생했습니다.')
    server.use(http.get('/api/consultations', fail), http.get('/api/consultations/stats', fail))

    await act(() => router.navigate(-1))

    await waitFor(() => expect(screen.getAllByRole('alert')).toHaveLength(2))
    expect(await rows()).toHaveLength(20)
    expect(screen.getByText('12')).toBeVisible()
  })
})

describe('통계 요약', () => {
  const stats = () => screen.getByRole('region', { name: '통계 요약' })

  it('유형별 건수를 표시하고 필터를 바꿔도 그대로다', async () => {
    const { user } = renderApp('/')
    await table()
    await within(stats()).findByText('12')
    const before = stats().textContent

    await user.selectOptions(screen.getByLabelText('상담 유형'), '불만')
    await waitFor(async () => expect(await rows()).toHaveLength(11))

    expect(stats().textContent).toBe(before)
    expect(stats()).toHaveTextContent('문의전체 기간12불만전체 기간11요청전체 기간11기타전체 기간11')
  })

  it('상담이 없으면 0으로 표시한다', async () => {
    store.consultations = []
    renderApp('/')

    await waitFor(() => expect(within(stats()).getAllByText('0')).toHaveLength(5))
  })

  it('통계 조회만 실패하면 목록은 정상 표시한다', async () => {
    server.use(http.get('/api/consultations/stats', () => problem(500, '일시적인 오류가 발생했습니다.')))
    renderApp('/')

    expect(await within(stats()).findByRole('alert')).toBeVisible()
    expect(await rows()).toHaveLength(20)
  })
})
