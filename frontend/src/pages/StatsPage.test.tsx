import { act, screen, waitFor, within } from '@testing-library/react'
import { http } from 'msw/http'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { store } from '@/mocks/consultationStore'
import { problem } from '@/mocks/handlers'
import { server } from '@/mocks/server'
import { renderApp } from '@/test/renderApp'

const DAY = 24 * 60 * 60 * 1000

const todayArea = () => screen.getByRole('region', { name: '오늘 등록 건수' })
const typeArea = () => screen.getByRole('region', { name: '유형별 건수' })
const periodSelect = () => screen.getByRole('combobox', { name: '기간' })
const fail = () => problem(500, '일시적인 오류가 발생했습니다.')

const rows = () =>
  within(typeArea())
    .getAllByRole('row')
    .slice(1)
    .map((row) => row.textContent)

// 문의, 불만, 요청, 기타 순서
async function expectTypeCounts(...counts: number[]) {
  await waitFor(() => {
    const cells = ['문의', '불만', '요청', '기타'].map(
      (name) => within(within(typeArea()).getByRole('row', { name: new RegExp(`^${name}`) })).getAllByRole('cell')[0],
    )
    expect(cells.map((cell) => cell.textContent)).toEqual(counts.map(String))
  })
}

describe('통계 화면', () => {
  // 오늘 문의 1건, 3일 전 불만 1건, 나머지는 1년보다 오래전에 등록
  beforeEach(() => {
    store.consultations.forEach((item) => (item.createdAt = '2020-01-01T00:00:00Z'))
    store.consultations[0].createdAt = new Date().toISOString()
    store.consultations[1].createdAt = new Date(Date.now() - 3 * DAY).toISOString()
  })

  afterEach(() => void vi.useRealTimers())

  it('메뉴로 들어오면 오늘 등록된 건수와 오늘의 유형별 건수를 표시한다', async () => {
    const { user } = renderApp('/')

    await user.click(screen.getByRole('link', { name: '통계' }))

    expect(await within(todayArea()).findByText('1')).toBeVisible()
    await expectTypeCounts(1, 0, 0, 0)
    expect(periodSelect()).toHaveDisplayValue('오늘')
    expect(screen.getByRole('link', { name: '통계' })).toHaveAttribute('aria-current', 'page')
  })

  it('기간을 바꾸면 유형별 건수만 바뀌고 오늘 등록 건수는 그대로다', async () => {
    const { user } = renderApp('/stats')
    await expectTypeCounts(1, 0, 0, 0)

    await user.selectOptions(periodSelect(), '최근 7일')
    await expectTypeCounts(1, 1, 0, 0)
    expect(rows()).toEqual(['문의150%', '불만150%', '요청00%', '기타00%', '합계2100%'])
    expect(within(todayArea()).getByText('1')).toBeVisible()

    await user.selectOptions(periodSelect(), '전체')
    await expectTypeCounts(12, 11, 11, 11)
    expect(within(todayArea()).getByText('1')).toBeVisible()
  })

  it('기간을 바꾸면 그사이 등록된 상담도 오늘 등록 건수에 더한다', async () => {
    const { user } = renderApp('/stats')
    await expectTypeCounts(1, 0, 0, 0)
    store.consultations[2].createdAt = new Date().toISOString()

    await user.selectOptions(periodSelect(), '최근 7일')

    expect(await within(todayArea()).findByText('2')).toBeVisible()
    await expectTypeCounts(1, 1, 1, 0)
  })

  it('자정이 지나도 다시 조회하기 전까지 건수를 조회한 날짜를 표시한다', async () => {
    vi.useFakeTimers({ toFake: ['Date'], now: new Date('2026-12-23T23:50:00+09:00') })
    store.consultations[0].createdAt = '2026-12-23T10:00:00+09:00'
    const { user } = renderApp('/stats')
    expect(await within(todayArea()).findByText('2026.12.23 기준')).toBeVisible()
    server.use(http.get('/api/consultations/stats', fail))

    vi.setSystemTime(new Date('2026-12-24T00:10:00+09:00'))
    await user.selectOptions(periodSelect(), '최근 7일')

    expect(await screen.findByRole('alert')).toBeVisible()
    expect(within(todayArea()).getByText('2026.12.23 기준')).toBeVisible()

    server.resetHandlers()
    await user.selectOptions(periodSelect(), '전체')
    expect(await within(todayArea()).findByText('2026.12.24 기준')).toBeVisible()
    expect(within(todayArea()).getByText('0')).toBeVisible()
  })

  it('상담이 등록된 뒤 다시 들어오면 늘어난 건수를 표시한다', async () => {
    const { router } = renderApp('/stats')
    await expectTypeCounts(1, 0, 0, 0)
    await act(() => router.navigate('/'))
    store.consultations[2].createdAt = new Date().toISOString()

    await act(() => router.navigate('/stats'))

    await expectTypeCounts(1, 0, 1, 0)
    expect(within(todayArea()).getByText('2')).toBeVisible()
  })

  it('상담이 없으면 0으로 표시한다', async () => {
    store.consultations = []
    renderApp('/stats')

    await expectTypeCounts(0, 0, 0, 0)
    expect(rows().at(-1)).toBe('합계00%')
    expect(within(todayArea()).getByText('0')).toBeVisible()
  })

  it('조회에 실패하면 오류를 표시하고 다시 시도할 수 있다', async () => {
    server.use(http.get('/api/consultations/stats', fail, { once: true }))
    const { user } = renderApp('/stats')

    expect(await screen.findByRole('alert')).toHaveTextContent('일시적인 오류가 발생했습니다.')
    await user.click(screen.getByRole('button', { name: '다시 시도' }))

    await expectTypeCounts(1, 0, 0, 0)
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })

  it('다시 불러오다 실패하면 오류를 표시하고 기존 건수를 유지한다', async () => {
    const { router } = renderApp('/stats')
    await expectTypeCounts(1, 0, 0, 0)
    await act(() => router.navigate('/'))
    server.use(http.get('/api/consultations/stats', fail))

    await act(() => router.navigate('/stats'))

    expect(await screen.findByRole('alert')).toBeVisible()
    await expectTypeCounts(1, 0, 0, 0)
    expect(within(todayArea()).getByText('1')).toBeVisible()
  })

  it('기간을 바꾸다 실패하면 이전 기간의 건수를 숨기고 다시 시도할 수 있다', async () => {
    const { user } = renderApp('/stats')
    await expectTypeCounts(1, 0, 0, 0)
    server.use(http.get('/api/consultations/stats', fail))

    await user.selectOptions(periodSelect(), '최근 7일')

    expect(await screen.findByRole('alert')).toBeVisible()
    expect(within(typeArea()).queryByRole('table')).not.toBeInTheDocument()
    expect(within(todayArea()).getByText('1')).toBeVisible()

    server.resetHandlers()
    await user.click(screen.getByRole('button', { name: '다시 시도' }))
    await expectTypeCounts(1, 1, 0, 0)
    await waitFor(() => expect(screen.queryByRole('alert')).not.toBeInTheDocument())
  })
})
