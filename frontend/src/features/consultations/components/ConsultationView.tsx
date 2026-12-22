import type { ReactNode } from 'react'
import { formatDateTime } from '@/lib/dateTime'
import { formatPhone } from '@/lib/phone'
import type { ConsultationDetail } from '../types'
import { StatusLabel } from './StatusLabel'
import { TypeLabel } from './TypeLabel'

export function ConsultationView({ consultation }: { consultation: ConsultationDetail }) {
  return (
    <>
      <dl className="grid grid-cols-2 gap-x-6 gap-y-5 tabular-nums sm:grid-cols-3">
        <Item label="연락처">{formatPhone(consultation.customerPhone)}</Item>
        <Item label="상담 유형">
          <TypeLabel type={consultation.type} />
        </Item>
        <Item label="처리 상태">
          <StatusLabel status={consultation.status} />
        </Item>
        <Item label="상담 일시">{formatDateTime(consultation.consultedAt)}</Item>
        <Item label="등록 일시">{formatDateTime(consultation.createdAt)}</Item>
        <Item label="수정 일시">{formatDateTime(consultation.updatedAt)}</Item>
      </dl>
      <h2 className="border-line mt-6 mb-3 border-t pt-6 text-base font-bold">상담 내용</h2>
      <p className="leading-6 wrap-anywhere whitespace-pre-wrap">{consultation.content}</p>
    </>
  )
}

function Item({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div>
      <dt className="text-ink-muted mb-1">{label}</dt>
      <dd>{children}</dd>
    </div>
  )
}
