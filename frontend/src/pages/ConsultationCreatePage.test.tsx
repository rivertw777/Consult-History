import { act, screen, waitFor } from '@testing-library/react'
import type { UserEvent } from '@testing-library/user-event'
import { http, HttpResponse } from 'msw/http'
import { delay } from 'msw/utils/delay'
import { describe, expect, it } from 'vitest'
import { SEED_COUNT, store } from '@/mocks/consultationStore'
import { problem } from '@/mocks/handlers'
import { server } from '@/mocks/server'
import { renderApp } from '@/test/renderApp'

async function fillForm(user: UserEvent) {
  await user.type(screen.getByLabelText('고객명'), ' 홍길동 ')
  await user.type(screen.getByLabelText('연락처'), '010-9999-8888')
  await user.selectOptions(screen.getByLabelText('상담 유형'), '문의')
  await user.type(screen.getByLabelText('상담 일시'), '2026-12-01T10:30')
  await user.type(screen.getByLabelText('상담 내용'), '요금 문의')
}

const save = () => screen.getByRole('button', { name: '저장' })

describe('상담 등록 화면', () => {
  it('처리 상태만 접수로 선택되어 있고 나머지는 비어 있다', () => {
    renderApp('/consultations/new')

    expect(screen.getByLabelText('처리 상태')).toHaveDisplayValue('접수')
    expect(screen.getByLabelText('상담 유형')).toHaveValue('')
    for (const label of ['고객명', '연락처', '상담 일시', '상담 내용']) {
      expect(screen.getByLabelText(label)).toHaveValue('')
    }
  })

  it('달력에서 날짜와 시각을 모두 고르면 상담 일시에 적용한다', async () => {
    const { user } = renderApp('/consultations/new')
    // jsdom은 popover를 열지 못해 달력이 숨은 상태로 남는다
    const pickerButton = (name: string | RegExp) => screen.getByRole('button', { name, hidden: true })

    await user.click(pickerButton('이전 달'))
    await user.click(pickerButton(/\d+년 \d+월 15일/))
    const picked = pickerButton(/\d+년 \d+월 15일/)
    expect(picked).toHaveAttribute('aria-pressed', 'true')
    await user.selectOptions(screen.getByLabelText('시'), '09')
    expect(pickerButton('적용')).toBeDisabled()
    await user.selectOptions(screen.getByLabelText('분'), '05')
    await user.click(pickerButton('적용'))

    const [year, month] = picked.getAttribute('aria-label')!.match(/\d+/g)!
    expect(screen.getByLabelText('상담 일시')).toHaveValue(`${year}-${month.padStart(2, '0')}-15T09:05`)
  })

  it('두 번 눌러도 한 건만 등록하고 상세 화면으로 이동한다', async () => {
    const { router, user } = renderApp('/consultations/new')
    await fillForm(user)

    await user.dblClick(save())

    expect(await screen.findByText('홍길동')).toBeVisible()
    expect(router.state.location.pathname).toBe(`/consultations/${SEED_COUNT + 1}`)
    expect(store.consultations).toHaveLength(SEED_COUNT + 1)
    expect(store.consultations.at(-1)).toMatchObject({
      customerName: '홍길동',
      customerPhone: '01099998888',
      consultedAt: '2026-12-01T10:30:00+09:00',
      status: 'RECEIVED',
    })
  })

  it('등록한 상담을 다시 조회하지 않고 상세 화면에 표시한다', async () => {
    let detailRequests = 0
    server.use(
      http.get(`/api/consultations/${SEED_COUNT + 1}`, () => {
        detailRequests += 1
        return problem(500, '일시적인 오류가 발생했습니다.')
      }),
    )
    const { user } = renderApp('/consultations/new')
    await fillForm(user)

    await user.click(save())

    expect(await screen.findByText('홍길동')).toBeVisible()
    expect(await screen.findByRole('button', { name: 'AI 요약' })).toBeVisible()
    expect(detailRequests).toBe(0)
  })

  it('필수 항목이 비면 요청하지 않고 항목 아래에 문구를 표시한다', async () => {
    const { user } = renderApp('/consultations/new')

    await user.click(save())

    await waitFor(() =>
      expect(screen.getByLabelText('고객명')).toHaveAccessibleDescription('고객명을 입력해 주세요.'),
    )
    expect(screen.getByLabelText('연락처')).toHaveAccessibleDescription('연락처를 입력해 주세요.')
    expect(screen.getByLabelText('상담 유형')).toHaveAccessibleDescription('상담 유형을 선택해 주세요.')
    expect(screen.getByLabelText('상담 일시')).toHaveAccessibleDescription('상담 일시를 입력해 주세요.')
    expect(screen.getByLabelText('상담 내용')).toHaveAccessibleDescription('상담 내용을 입력해 주세요.')
    expect(store.consultations).toHaveLength(SEED_COUNT)
  })

  it('서버의 항목별 오류를 해당 항목 아래에 하나씩 표시하고 입력을 유지한다', async () => {
    server.use(
      http.post('/api/consultations', () =>
        problem(400, '입력값이 올바르지 않습니다.', [
          { field: 'customerPhone', message: '연락처는 숫자 8~15자리로 입력해 주세요.' },
        ]),
      ),
    )
    const { user } = renderApp('/consultations/new')
    await fillForm(user)

    await user.click(save())

    await waitFor(() =>
      expect(screen.getByLabelText('연락처')).toHaveAccessibleDescription(
        '연락처는 숫자 8~15자리로 입력해 주세요.',
      ),
    )
    expect(screen.getByLabelText('상담 내용')).toHaveValue('요금 문의')
  })

  it('이미 등록된 상담이면 메시지와 목록 링크를 표시한다', async () => {
    server.use(
      http.post('/api/consultations', () => problem(409, '이미 등록된 상담입니다. 목록에서 확인해 주세요.')),
    )
    const { user } = renderApp('/consultations/new')
    await fillForm(user)

    await user.click(save())

    expect(await screen.findByRole('alert')).toHaveTextContent('이미 등록된 상담입니다.')
    expect(screen.getByRole('link', { name: '목록으로 가기' })).toHaveAttribute('href', '/')
  })

  it.each([
    ['네트워크 오류', () => HttpResponse.error(), '서버에 연결할 수 없습니다.'],
    ['JSON이 아닌 502', () => new HttpResponse('<html>', { status: 502 }), '일시적인 오류가 발생했습니다.'],
  ])('%s면 메시지를 표시하고 입력을 유지한다', async (_, resolver, message) => {
    server.use(http.post('/api/consultations', resolver))
    const { user } = renderApp('/consultations/new')
    await fillForm(user)

    await user.click(save())

    expect(await screen.findByRole('alert')).toHaveTextContent(message)
    expect(screen.getByLabelText('연락처')).toHaveValue('010-9999-8888')
    expect(save()).toBeEnabled()
  })

  it('저장하는 동안 취소할 수 없고, 메뉴로 떠나면 저장이 끝나도 그 화면에 머문다', async () => {
    server.use(
      http.post('/api/consultations', async () => {
        await delay(150)
        return HttpResponse.json({ ...store.consultations[0], id: 99 }, { status: 201 })
      }),
    )
    const { router, user } = renderApp('/consultations/new')
    await fillForm(user)

    await user.click(save())
    expect(screen.getByRole('button', { name: '취소' })).toBeDisabled()
    await user.click(screen.getByRole('link', { name: '통계' }))
    await act(() => delay(300))

    expect(router.state.location.pathname).toBe('/stats')
  })

  it('취소하면 목록으로 돌아간다', async () => {
    const { router, user } = renderApp('/consultations/new')

    await user.click(screen.getByRole('button', { name: '취소' }))

    await waitFor(() => expect(router.state.location.pathname).toBe('/'))
  })
})
