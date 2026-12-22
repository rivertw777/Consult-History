import { STATUS_LABELS, type ConsultationStatus } from '../types'

const COLORS: Record<ConsultationStatus, string> = {
  RECEIVED: 'text-warning',
  IN_PROGRESS: 'text-accent',
  COMPLETED: 'text-success',
}

export function StatusLabel({ status }: { status: ConsultationStatus }) {
  return (
    <span className={`inline-flex items-center gap-1.5 font-medium ${COLORS[status]}`}>
      <span aria-hidden className="size-1.5 rounded-full bg-current" />
      {STATUS_LABELS[status]}
    </span>
  )
}
