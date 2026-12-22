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
