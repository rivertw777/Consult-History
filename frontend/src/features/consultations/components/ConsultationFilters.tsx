import { Search } from 'lucide-react'
import { useState, type ReactNode } from 'react'
import { Button } from '@/components/Button'
import { CUSTOMER_NAME_MAX } from '../listParams'
import { STATUS_LABELS, STATUSES, TYPE_LABELS, TYPES, type ConsultationFilter } from '../types'

type ConsultationFiltersProps = {
  filter: ConsultationFilter
  onChange: (name: keyof ConsultationFilter, value: string) => void
}

const CONTROL = 'h-10 rounded-full border border-control bg-surface px-4'

export function ConsultationFilters({ filter, onChange }: ConsultationFiltersProps) {
  const { customerName = '' } = filter
  const [appliedName, setAppliedName] = useState(customerName)
  const [nameInput, setNameInput] = useState(customerName)
  // key로 입력란을 다시 만들면 검색할 때마다 포커스를 잃는다
  if (appliedName !== customerName) {
    setAppliedName(customerName)
    setNameInput(customerName)
  }

  return (
    <div className="bg-canvas flex flex-wrap items-center justify-between gap-x-6 gap-y-3 rounded-2xl p-4">
      <div className="flex flex-wrap gap-4">
        <FilterSelect label="상담 유형" value={filter.type} onChange={(value) => onChange('type', value)}>
          {TYPES.map((type) => (
            <option key={type} value={type}>
              {TYPE_LABELS[type]}
            </option>
          ))}
        </FilterSelect>
        <FilterSelect label="처리 상태" value={filter.status} onChange={(value) => onChange('status', value)}>
          {STATUSES.map((status) => (
            <option key={status} value={status}>
              {STATUS_LABELS[status]}
            </option>
          ))}
        </FilterSelect>
      </div>
      <search className="w-full max-w-md">
        <form
          className="flex gap-2"
          onSubmit={(event) => {
            event.preventDefault()
            onChange('customerName', nameInput.trim())
          }}
        >
          <div className="relative flex-1">
            <Search className="text-ink-muted pointer-events-none absolute top-3 left-4 size-4" />
            <input
              type="search"
              aria-label="고객명 검색"
              placeholder="고객명으로 검색"
              maxLength={CUSTOMER_NAME_MAX}
              value={nameInput}
              onChange={(event) => setNameInput(event.target.value)}
              className={`${CONTROL} placeholder:text-ink-muted w-full pl-10`}
            />
          </div>
          <Button type="submit" variant="soft">검색</Button>
        </form>
      </search>
    </div>
  )
}

type FilterSelectProps = {
  label: string
  value: string | undefined
  onChange: (value: string) => void
  children: ReactNode
}

function FilterSelect({ label, value = '', onChange, children }: FilterSelectProps) {
  return (
    <label className="flex items-center gap-2">
      <span className="text-ink-muted">{label}</span>
      <select value={value} onChange={(event) => onChange(event.target.value)} className={`${CONTROL} sm:w-28`}>
        <option value="">전체</option>
        {children}
      </select>
    </label>
  )
}
