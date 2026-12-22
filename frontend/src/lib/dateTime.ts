const KST_OFFSET_MS = 9 * 60 * 60 * 1000

function toKst(isoDateTime: string) {
  return new Date(new Date(isoDateTime).getTime() + KST_OFFSET_MS).toISOString()
}

export function formatDateTime(isoDateTime: string) {
  return toKst(isoDateTime).slice(0, 16).replaceAll('-', '.').replace('T', ' ')
}

export function toDateTimeInput(isoDateTime: string) {
  return toKst(isoDateTime).slice(0, 16)
}

export function fromDateTimeInput(value: string) {
  return `${value}:00+09:00`
}

export function today() {
  return toDateTimeInput(new Date().toISOString()).slice(0, 10)
}

export function addMonths(month: string, count: number) {
  const date = new Date(`${month}-01T00:00:00Z`)
  date.setUTCMonth(date.getUTCMonth() + count)
  return date.toISOString().slice(0, 7)
}

export function calendarOf(month: string) {
  const firstWeekday = new Date(`${month}-01T00:00:00Z`).getUTCDay()
  const [year, monthNumber] = month.split('-').map(Number)
  const dayCount = new Date(Date.UTC(year, monthNumber, 0)).getUTCDate()
  const dates = Array.from({ length: dayCount }, (_, index) => `${month}-${String(index + 1).padStart(2, '0')}`)
  return { firstWeekday, dates }
}
