import type { ReactNode } from 'react'
import { formatDateTime } from '@/lib/dateTime'
import { formatPhone } from '@/lib/phone'
import type { ConsultationDetail } from '../types'
import { StatusLabel } from './StatusLabel'
import { TypeLabel } from './TypeLabel'

export function ConsultationView({ consultation }: { consultation: ConsultationDetail }) {
  return (
    <>
      <div className="@container">
        <div className="grid gap-6 @md:grid-cols-2 @3xl:grid-cols-3">
          <Group title="고객 정보">
            <Item label="고객명">{consultation.customerName}</Item>
            <Item label="연락처">{formatPhone(consultation.customerPhone)}</Item>
          </Group>
          <Group title="상담 정보">
            <Item label="상담 유형">
              <TypeLabel type={consultation.type} />
            </Item>
            <Item label="처리 상태">
              <StatusLabel status={consultation.status} />
            </Item>
            <Item label="상담 일시">{formatDateTime(consultation.consultedAt)}</Item>
          </Group>
          <Group title="기록 정보">
            <Item label="등록 일시">{formatDateTime(consultation.createdAt)}</Item>
            <Item label="수정 일시">{formatDateTime(consultation.updatedAt)}</Item>
          </Group>
        </div>
      </div>
      <h2 className="border-line mt-6 mb-3 border-t pt-6 text-base font-bold">상담 내용</h2>
      {/* Safari는 스크롤 영역에 포커스를 주지 않아 키보드로 스크롤할 수 없다 */}
      {/* oxlint-disable-next-line jsx-a11y/no-noninteractive-tabindex */}
      <section aria-label="상담 내용" tabIndex={0} className="max-h-[60dvh] min-h-40 overflow-y-auto xl:max-h-none xl:min-h-0 xl:flex-1">
        <p className="leading-6 wrap-anywhere whitespace-pre-wrap">{consultation.content}</p>
      </section>
    </>
  )
}

function Group({ title, children }: { title: string; children: ReactNode }) {
  return (
    <div className="border-line @3xl:not-first:border-l @3xl:not-first:pl-6">
      <h2 className="mb-3 text-base font-bold">{title}</h2>
      <dl className="grid grid-cols-[auto_1fr] items-center gap-x-6 gap-y-2 leading-6 tabular-nums">{children}</dl>
    </div>
  )
}

function Item({ label, children }: { label: string; children: ReactNode }) {
  return (
    <>
      <dt className="text-ink-muted">{label}</dt>
      <dd className="wrap-anywhere">{children}</dd>
    </>
  )
}
