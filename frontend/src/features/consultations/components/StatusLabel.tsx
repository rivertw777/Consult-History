import { STATUS_LABELS, type ConsultationStatus } from '../types'

const COLORS: Record<ConsultationStatus, string> = {
  RECEIVED: 'bg-warning/10 text-warning',
  IN_PROGRESS: 'bg-info/10 text-info',
  COMPLETED: 'bg-ink/5 text-ink-muted',
}

export function StatusLabel({ status }: { status: ConsultationStatus }) {
  return (
    <span className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-xs leading-5 font-medium ${COLORS[status]}`}>
      <span aria-hidden className="size-1.5 rounded-full bg-current" />
      {STATUS_LABELS[status]}
    </span>
  )
}
