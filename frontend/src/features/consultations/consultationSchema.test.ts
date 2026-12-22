import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { consultationSchema } from './consultationSchema'

const VALID = {
  customerName: '김민수',
  customerPhone: '01012345678',
  type: 'INQUIRY',
  content: '요금 문의',
  consultedAt: '2026-12-22T10:30',
  status: 'RECEIVED',
}

function firstMessage(field: string, value: unknown) {
  const result = consultationSchema.safeParse({ ...VALID, [field]: value })
  return result.error?.issues.find((issue) => issue.path[0] === field)?.message
}

describe('상담 입력값 검증', () => {
  beforeEach(() => {
    vi.useFakeTimers({ now: new Date('2026-12-22T10:30:30+09:00') })
  })
  afterEach(() => {
    vi.useRealTimers()
  })

  it('공백과 하이픈을 제거하고 상담 일시에 한국 시간 오프셋을 붙인다', () => {
    const parsed = consultationSchema.parse({ ...VALID, customerName: ' 김민수 ', customerPhone: '010-1234-5678' })

    expect(parsed).toEqual({ ...VALID, consultedAt: '2026-12-22T10:30:00+09:00' })
  })

  it.each([
    ['customerName', ' \t', '고객명을 입력해 주세요.'],
    ['customerName', '가'.repeat(51), '고객명은 50자 이하로 입력해 주세요.'],
    ['customerName', '김\0', '사용할 수 없는 문자가 포함되어 있습니다.'],
    ['customerPhone', '', '연락처를 입력해 주세요.'],
    ['customerPhone', '010 1234 5678', '연락처는 숫자 8~15자리로 입력해 주세요.'],
    ['customerPhone', '1234567', '연락처는 숫자 8~15자리로 입력해 주세요.'],
    ['type', '', '상담 유형을 선택해 주세요.'],
    ['content', '\n ', '상담 내용을 입력해 주세요.'],
    ['content', '가'.repeat(10_001), '상담 내용은 10,000자 이하로 입력해 주세요.'],
    ['consultedAt', '', '상담 일시를 입력해 주세요.'],
    ['consultedAt', '2026-12-22T10:31', '상담 일시는 현재보다 늦을 수 없습니다.'],
    ['consultedAt', '1999-12-31T23:59', '상담 일시는 2000년 1월 1일 이후로 입력해 주세요.'],
  ])('%s가 %j이면 거부한다', (field, value, message) => {
    expect(firstMessage(field, value)).toBe(message)
  })

  it.each([
    ['customerName', '가'.repeat(50)],
    ['content', '가'.repeat(10_000)],
    ['consultedAt', '2000-01-01T00:00'],
  ])('%s의 경계값을 허용한다', (field, value) => {
    expect(firstMessage(field, value)).toBeUndefined()
  })
})
