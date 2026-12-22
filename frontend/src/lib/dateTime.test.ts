import { describe, expect, it } from 'vitest'
import { formatDateTime, fromDateTimeInput, toDateTimeInput } from './dateTime'

describe('한국 시간 변환', () => {
  it.each(['2026-12-31T15:30:00Z', '2027-01-01T00:30:00+09:00'])('%s를 한국 시간으로 표시한다', (value) => {
    expect(formatDateTime(value)).toBe('2027.01.01 00:30')
    expect(toDateTimeInput(value)).toBe('2027-01-01T00:30')
  })

  it('입력값을 한국 시간 오프셋이 붙은 값으로 바꾼다', () => {
    expect(fromDateTimeInput('2026-12-22T10:30')).toBe('2026-12-22T10:30:00+09:00')
  })
})
