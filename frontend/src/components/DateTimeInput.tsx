import { CalendarDays, ChevronLeft, ChevronRight } from 'lucide-react'
import { useId, useState, type ComponentProps } from 'react'
import { addMonths, calendarOf } from '@/lib/dateTime'
import { Button } from './Button'

type DateTimeInputProps = Omit<ComponentProps<'input'>, 'type' | 'max'> & {
  pickedValue: string | undefined
  minDate: string
  // 값으로 받으면 자정을 넘긴 폼에서 새 날짜를 고를 수 없다
  getMaxDate: () => string
  onPick: (value: string) => void
}

const WEEKDAYS = ['일', '월', '화', '수', '목', '금', '토']
const HOURS = Array.from({ length: 24 }, (_, hour) => String(hour).padStart(2, '0'))
const MINUTES = Array.from({ length: 60 }, (_, minute) => String(minute).padStart(2, '0'))

const ICON_BUTTON =
  'text-ink-muted enabled:hover:bg-accent-soft enabled:hover:text-accent grid size-8 place-items-center rounded-full transition disabled:opacity-30'
const TIME_SELECT = 'border-control bg-surface w-full rounded-lg border px-3 py-2 leading-5 tabular-nums'

function toDraft(value: string | undefined, minDate: string, maxDate: string) {
  const [date = '', time = ''] = (value ?? '').split('T')
  const [hour = '', minute = ''] = time.split(':')
  const isInRange = date >= minDate && date <= maxDate
  return { maxDate, date: isInRange ? date : '', hour, minute, month: (isInRange ? date : maxDate).slice(0, 7) }
}

export function DateTimeInput({ pickedValue, minDate, getMaxDate, onPick, className = '', ...input }: DateTimeInputProps) {
  const pickerId = useId()
  const [draft, setDraft] = useState(() => toDraft(pickedValue, minDate, getMaxDate()))
  const update = (change: Partial<typeof draft>) => setDraft((current) => ({ ...current, ...change }))

  const { firstWeekday, dates } = calendarOf(draft.month)
  const [year, month] = draft.month.split('-').map(Number)
  const isComplete = draft.date !== '' && draft.hour !== '' && draft.minute !== ''

  return (
    <div className="relative">
      {/* max가 없으면 Chrome에서 연도를 여섯 자리까지 입력받는다 */}
      <input
        type="datetime-local"
        max="9999-12-31T23:59"
        className={`${className} pr-11 tabular-nums [&::-webkit-calendar-picker-indicator]:hidden`}
        {...input}
      />
      <button
        type="button"
        aria-label="달력에서 선택"
        popoverTarget={pickerId}
        className={`${ICON_BUTTON} absolute inset-y-0 right-1.5 my-auto`}
      >
        <CalendarDays className="size-4.5" />
      </button>

      <section
        id={pickerId}
        popover="auto"
        aria-label="날짜와 시각 선택"
        onBeforeToggle={(event) => {
          if (event.target === event.currentTarget && event.newState === 'open') {
            setDraft(toDraft(pickedValue, minDate, getMaxDate()))
          }
        }}
        className="border-line bg-surface text-ink shadow-ink/10 m-auto w-76 rounded-2xl border p-4 shadow-xl supports-[position-area:bottom]:mx-0 supports-[position-area:bottom]:my-1.5 [position-area:bottom_span-left] [position-try-fallbacks:flip-block]"
      >
        <div className="mb-3 flex items-center justify-between">
          <button
            type="button"
            aria-label="이전 달"
            disabled={draft.month <= minDate.slice(0, 7)}
            onClick={() => update({ month: addMonths(draft.month, -1) })}
            className={ICON_BUTTON}
          >
            <ChevronLeft className="size-4.5" />
          </button>
          <p aria-live="polite" className="text-heading font-bold tabular-nums">
            {year}년 {month}월
          </p>
          <button
            type="button"
            aria-label="다음 달"
            disabled={draft.month >= draft.maxDate.slice(0, 7)}
            onClick={() => update({ month: addMonths(draft.month, 1) })}
            className={ICON_BUTTON}
          >
            <ChevronRight className="size-4.5" />
          </button>
        </div>

        <div className="grid min-h-63 grid-cols-7 content-start justify-items-center gap-y-1 tabular-nums">
          {WEEKDAYS.map((weekday) => (
            <span key={weekday} aria-hidden className="text-ink-muted grid h-7 place-items-center text-xs">
              {weekday}
            </span>
          ))}
          {dates.map((date, index) => (
            <button
              key={date}
              type="button"
              aria-label={`${year}년 ${month}월 ${index + 1}일`}
              aria-pressed={date === draft.date}
              disabled={date < minDate || date > draft.maxDate}
              onClick={() => update({ date })}
              style={index === 0 ? { gridColumnStart: firstWeekday + 1 } : undefined}
              className="enabled:hover:bg-accent-soft enabled:hover:text-accent aria-pressed:bg-accent! aria-pressed:text-surface! grid size-8 place-items-center rounded-full transition aria-pressed:font-semibold disabled:opacity-30"
            >
              {index + 1}
            </button>
          ))}
        </div>

        <div className="border-line mt-3 flex items-center gap-2 border-t pt-4">
          <select
            aria-label="시"
            value={draft.hour}
            onChange={(event) => update({ hour: event.target.value })}
            className={TIME_SELECT}
          >
            <option value="" disabled>시</option>
            {HOURS.map((hour) => (
              <option key={hour} value={hour}>{hour}시</option>
            ))}
          </select>
          <select
            aria-label="분"
            value={draft.minute}
            onChange={(event) => update({ minute: event.target.value })}
            className={TIME_SELECT}
          >
            <option value="" disabled>분</option>
            {MINUTES.map((minute) => (
              <option key={minute} value={minute}>{minute}분</option>
            ))}
          </select>
          <Button
            variant="soft"
            disabled={!isComplete}
            popoverTarget={pickerId}
            popoverTargetAction="hide"
            onClick={() => onPick(`${draft.date}T${draft.hour}:${draft.minute}`)}
          >
            적용
          </Button>
        </div>
      </section>
    </div>
  )
}
