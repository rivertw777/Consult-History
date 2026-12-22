import { act, screen, within } from '@testing-library/react'
import { http } from 'msw/http'
import { expect, describe, it } from 'vitest'
import { store } from '@/mocks/consultationStore'
import { problem } from '@/mocks/handlers'
import { server } from '@/mocks/server'
import { renderApp } from '@/test/renderApp'

const stats = () => screen.getByRole('region', { name: '통계 요약' })
const fail = () => problem(500, '일시적인 오류가 발생했습니다.')

describe('통계 화면', () => {
  it('메뉴로 들어오면 오늘 등록된 건수와 유형별 건수를 표시한다', async () => {
    store.consultations.forEach((item) => (item.createdAt = '2026-01-01T00:00:00Z'))
    store.consultations[0].createdAt = new Date().toISOString()
    const { user } = renderApp('/')

    await user.click(screen.getByRole('link', { name: '통계' }))

    await within(stats()).findByText('12')
    expect(stats()).toHaveTextContent('오늘 등록1문의전체 기간12불만전체 기간11요청전체 기간11기타전체 기간11')
    expect(screen.getByRole('link', { name: '통계' })).toHaveAttribute('aria-current', 'page')
  })

  it('상담이 없으면 0으로 표시한다', async () => {
    store.consultations = []
    renderApp('/stats')

    expect(await within(stats()).findAllByText('0')).toHaveLength(5)
  })

  it('조회에 실패하면 오류를 표시하고 다시 시도할 수 있다', async () => {
    server.use(http.get('/api/consultations/stats', fail, { once: true }))
    const { user } = renderApp('/stats')

    expect(await screen.findByRole('alert')).toHaveTextContent('일시적인 오류가 발생했습니다.')
    await user.click(screen.getByRole('button', { name: '다시 시도' }))

    expect(await within(stats()).findByText('12')).toBeVisible()
  })

  it('다시 불러오다 실패하면 오류를 표시하고 기존 건수를 유지한다', async () => {
    const { router } = renderApp('/stats')
    await within(stats()).findByText('12')
    await act(() => router.navigate('/'))
    server.use(http.get('/api/consultations/stats', fail))

    await act(() => router.navigate('/stats'))

    expect(await within(stats()).findByRole('alert')).toBeVisible()
    expect(within(stats()).getByText('12')).toBeVisible()
  })
})
