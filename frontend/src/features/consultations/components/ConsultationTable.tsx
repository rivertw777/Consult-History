import { Link, useLocation } from 'react-router'
import { formatDateTime } from '@/lib/dateTime'
import { formatPhone } from '@/lib/phone'
import { TYPE_LABELS, type ConsultationListItem } from '../types'
import { StatusLabel } from './StatusLabel'

const CELL = 'px-5 py-3 whitespace-nowrap'

export function ConsultationTable({ items }: { items: ConsultationListItem[] }) {
  const { search } = useLocation()

  return (
    <div className="overflow-x-auto">
      <table className="w-full min-w-2xl text-left">
        <thead className="border-line text-ink-muted border-b">
          <tr>
            {['고객명', '연락처', '상담 유형', '처리 상태', '상담 일시'].map((heading) => (
              <th key={heading} scope="col" className={`${CELL} font-medium`}>
                {heading}
              </th>
            ))}
          </tr>
        </thead>
        <tbody className="divide-line divide-y tabular-nums">
          {items.map((item) => (
            <tr key={item.id} className="hover:bg-canvas">
              <td className={`${CELL} max-w-64 truncate`}>
                <Link
                  to={`/consultations/${item.id}`}
                  state={{ listSearch: search }}
                  className="text-accent font-medium hover:underline"
                >
                  {item.customerName}
                </Link>
              </td>
              <td className={CELL}>{formatPhone(item.customerPhone)}</td>
              <td className={CELL}>{TYPE_LABELS[item.type]}</td>
              <td className={CELL}>
                <StatusLabel status={item.status} />
              </td>
              <td className={CELL}>{formatDateTime(item.consultedAt)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
