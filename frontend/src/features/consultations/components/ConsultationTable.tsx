import { ArrowDown, ArrowUp } from 'lucide-react'
import { Link, useLocation } from 'react-router'
import { formatDateTime } from '@/lib/dateTime'
import type { ConsultationListItem, ConsultationSort } from '../types'
import { StatusLabel } from './StatusLabel'
import { TypeLabel } from './TypeLabel'

const CELL = 'px-4 py-3.5 whitespace-nowrap first:pl-6 last:pr-6'
const DATE_CELL = `${CELL} text-ink-muted text-xs`

type ConsultationTableProps = {
  items: ConsultationListItem[]
  sort: ConsultationSort
  onSortChange: (sort: ConsultationSort) => void
}

export function ConsultationTable({ items, sort, onSortChange }: ConsultationTableProps) {
  const { search } = useLocation()

  return (
    <div className="overflow-x-auto">
      <table className="w-full min-w-3xl table-fixed text-left">
        <colgroup>
          <col span={4} />
          <col className="w-36" />
        </colgroup>
        <thead className="border-line bg-canvas text-heading border-b text-sm">
          <tr>
            {['고객명', '상담 유형', '처리 상태'].map((heading) => (
              <th key={heading} scope="col" className={`${CELL} font-bold`}>
                {heading}
              </th>
            ))}
            <SortableHeading label="상담 일시" column="CONSULTED_AT" sort={sort} onSortChange={onSortChange} />
            <SortableHeading label="등록 일시" column="CREATED_AT" sort={sort} onSortChange={onSortChange} />
          </tr>
        </thead>
        <tbody className="divide-line divide-y tabular-nums">
          {items.map((item) => (
            <tr key={item.id} className="hover:bg-canvas relative">
              <td className={`${CELL} truncate`}>
                <Link
                  to={`/consultations/${item.id}`}
                  state={{ listSearch: search }}
                  className="font-medium after:absolute after:inset-0 focus-visible:outline-none focus-visible:after:outline-2 focus-visible:after:-outline-offset-2 focus-visible:after:outline-accent"
                >
                  {item.customerName}
                </Link>
              </td>
              <td className={CELL}>
                <TypeLabel type={item.type} />
              </td>
              <td className={CELL}>
                <StatusLabel status={item.status} />
              </td>
              <td className={DATE_CELL}>{formatDateTime(item.consultedAt)}</td>
              <td className={DATE_CELL}>{formatDateTime(item.createdAt)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}

type SortableHeadingProps = Omit<ConsultationTableProps, 'items'> & {
  label: string
  column: 'CONSULTED_AT' | 'CREATED_AT'
}

function SortableHeading({ label, column, sort, onSortChange }: SortableHeadingProps) {
  const isAscending = sort === `${column}_ASC`
  const isActive = isAscending || sort === `${column}_DESC`
  const next = sort === `${column}_DESC` ? 'ASC' : 'DESC'
  const action = `${label} ${next === 'ASC' ? '오래된 순' : '최신순'} 정렬`
  const Arrow = isAscending ? ArrowUp : ArrowDown

  return (
    <th
      scope="col"
      aria-sort={isActive ? (isAscending ? 'ascending' : 'descending') : undefined}
      className={`${CELL} font-bold ${isActive ? 'text-accent' : ''}`}
    >
      <span className="inline-flex items-center gap-1">
        {label}
        <button
          type="button"
          aria-label={action}
          title={action}
          onClick={() => onSortChange(`${column}_${next}`)}
          className={`-my-1 grid size-6 place-items-center rounded-full ${
            isActive ? 'bg-accent-soft text-accent' : 'hover:bg-accent-soft hover:text-accent'
          }`}
        >
          <Arrow className="size-3.5" />
        </button>
      </span>
    </th>
  )
}
