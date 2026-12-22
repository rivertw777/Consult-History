import { z } from 'zod'
import { fromDateTimeInput } from '@/lib/dateTime'
import { STATUSES, TYPES } from './types'

const MIN_CONSULTED_AT = new Date('2000-01-01T00:00:00+09:00')

const noNul = (value: string) => !value.includes('\0')
const NO_NUL_MESSAGE = '사용할 수 없는 문자가 포함되어 있습니다.'

// 문구와 규칙은 백엔드 ConsultationCreateRequest와 같아야 한다
export const consultationSchema = z.object({
  customerName: z
    .string()
    .trim()
    .min(1, '고객명을 입력해 주세요.')
    .max(50, '고객명은 50자 이하로 입력해 주세요.')
    .refine(noNul, NO_NUL_MESSAGE),
  customerPhone: z
    .string()
    .transform((value) => value.replaceAll('-', ''))
    .pipe(
      z
        .string()
        .min(1, '연락처를 입력해 주세요.')
        .regex(/^[0-9]{8,15}$/, '연락처는 숫자 8~15자리로 입력해 주세요.'),
    ),
  type: z.enum(TYPES, '상담 유형을 선택해 주세요.'),
  content: z
    .string()
    .refine((value) => value.trim() !== '', '상담 내용을 입력해 주세요.')
    .max(10_000, '상담 내용은 10,000자 이하로 입력해 주세요.')
    .refine(noNul, NO_NUL_MESSAGE),
  consultedAt: z
    .string()
    .min(1, '상담 일시를 입력해 주세요.')
    .transform(fromDateTimeInput)
    .refine((value) => new Date(value) <= new Date(), '상담 일시는 현재보다 늦을 수 없습니다.')
    .refine(
      (value) => new Date(value) >= MIN_CONSULTED_AT,
      '상담 일시는 2000년 1월 1일 이후로 입력해 주세요.',
    ),
  status: z.enum(STATUSES, '처리 상태를 선택해 주세요.'),
})

export type ConsultationFormInput = z.input<typeof consultationSchema>
