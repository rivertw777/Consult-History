import { describe, expect, it } from 'vitest'
import { addMonths, calendarOf, formatDateTime, fromDateTimeInput, toDateTimeInput } from './dateTime'

describe('한국 시간 변환', () => {
  it.each(['2026-12-31T15:30:00Z', '2027-01-01T00:30:00+09:00'])('%s를 한국 시간으로 표시한다', (value) => {
    expect(formatDateTime(value)).toBe('2027.01.01 00:30')
    expect(toDateTimeInput(value)).toBe('2027-01-01T00:30')
  })

  it('입력값을 한국 시간 오프셋이 붙은 값으로 바꾼다', () => {
    expect(fromDateTimeInput('2026-12-22T10:30')).toBe('2026-12-22T10:30:00+09:00')
  })
})

describe('달력', () => {
  it('해를 넘겨 달을 옮긴다', () => {
    expect(addMonths('2026-12', 1)).toBe('2027-01')
    expect(addMonths('2026-01', -1)).toBe('2025-12')
  })

  it.each([
    ['2026-12', 2, 31],
    ['2028-02', 2, 29],
    ['2026-02', 0, 28],
  ])('%s의 1일 요일과 날짜 수를 구한다', (month, firstWeekday, dayCount) => {
    const calendar = calendarOf(month)
    expect(calendar.firstWeekday).toBe(firstWeekday)
    expect(calendar.dates).toHaveLength(dayCount)
    expect(calendar.dates.at(-1)).toBe(`${month}-${dayCount}`)
  })
})
