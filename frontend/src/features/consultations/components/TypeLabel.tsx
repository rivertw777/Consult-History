import { TYPE_LABELS, type ConsultationType } from '../types'

const COLORS: Record<ConsultationType, string> = {
  INQUIRY: 'bg-info/10 text-info',
  COMPLAINT: 'bg-danger/10 text-danger',
  REQUEST: 'bg-accent-soft text-accent',
  ETC: 'bg-ink/5 text-ink-muted',
}

export function TypeLabel({ type }: { type: ConsultationType }) {
  return (
    <span className={`inline-block rounded-md px-2 py-0.5 text-xs leading-5 font-medium ${COLORS[type]}`}>
      {TYPE_LABELS[type]}
    </span>
  )
}
