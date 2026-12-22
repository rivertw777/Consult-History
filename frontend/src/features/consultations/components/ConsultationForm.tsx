import { zodResolver } from '@hookform/resolvers/zod'
import type { ReactNode } from 'react'
import { useForm, useWatch, type DefaultValues } from 'react-hook-form'
import { Button } from '@/components/Button'
import { DateTimeInput } from '@/components/DateTimeInput'
import { ErrorMessage } from '@/components/ErrorMessage'
import { Field } from '@/components/Field'
import { ApiError } from '@/lib/apiClient'
import { today } from '@/lib/dateTime'
import { consultationSchema, type ConsultationFormInput } from '../consultationSchema'
import { STATUS_LABELS, STATUSES, TYPE_LABELS, TYPES, type ConsultationRequest } from '../types'

type ConsultationFormProps = {
  defaultValues: DefaultValues<ConsultationFormInput>
  onSubmit: (request: ConsultationRequest) => Promise<unknown>
  onCancel: () => void
  conflictAction?: ReactNode
}

export function ConsultationForm({ defaultValues, onSubmit, onCancel, conflictAction }: ConsultationFormProps) {
  const {
    register,
    handleSubmit,
    setError,
    setValue,
    control: formControl,
    formState: { errors, isDirty, isSubmitting },
  } = useForm<ConsultationFormInput, unknown, ConsultationRequest>({
    resolver: zodResolver(consultationSchema),
    defaultValues,
  })

  const consultedAt = useWatch({ control: formControl, name: 'consultedAt' })

  const submit = handleSubmit(async (request) => {
    // 수정 버튼을 더블클릭하면 두 번째 클릭이 저장 버튼에 떨어질 수 있다
    if (!isDirty) return onCancel()
    try {
      await onSubmit(request)
    } catch (error) {
      if (!(error instanceof ApiError)) throw error
      if (error.errors.length === 0) {
        setError('root', { type: String(error.status), message: error.message })
      }
      error.errors.forEach(({ field, message }, index) =>
        setError(field as keyof ConsultationFormInput, { message }, { shouldFocus: index === 0 }),
      )
    }
  })

  return (
    <form noValidate onSubmit={submit} className="space-y-5">
      <div className="grid gap-5 sm:grid-cols-2">
        <Field label="고객명" error={errors.customerName?.message}>
          {(control) => <input type="text" autoComplete="off" {...control} {...register('customerName')} />}
        </Field>
        <Field label="연락처" error={errors.customerPhone?.message}>
          {(control) => (
            <input
              type="tel"
              autoComplete="off"
              placeholder="010-1234-5678"
              {...control}
              {...register('customerPhone')}
            />
          )}
        </Field>
        <Field label="상담 유형" error={errors.type?.message}>
          {(control) => (
            <select {...control} {...register('type')}>
              <option value="">선택</option>
              {TYPES.map((type) => (
                <option key={type} value={type}>
                  {TYPE_LABELS[type]}
                </option>
              ))}
            </select>
          )}
        </Field>
        <Field label="처리 상태" error={errors.status?.message}>
          {(control) => (
            <select {...control} {...register('status')}>
              {STATUSES.map((status) => (
                <option key={status} value={status}>
                  {STATUS_LABELS[status]}
                </option>
              ))}
            </select>
          )}
        </Field>
        <Field label="상담 일시" error={errors.consultedAt?.message}>
          {(control) => (
            <DateTimeInput
              {...control}
              {...register('consultedAt')}
              pickedValue={consultedAt}
              minDate="2000-01-01"
              getMaxDate={today}
              onPick={(value) => setValue('consultedAt', value, { shouldDirty: true, shouldValidate: true })}
            />
          )}
        </Field>
      </div>
      <Field label="상담 내용" error={errors.content?.message}>
        {(control) => <textarea rows={12} {...control} {...register('content')} />}
      </Field>

      {errors.root && (
        <ErrorMessage message={errors.root.message ?? ''}>
          {errors.root.type === '409' && conflictAction}
        </ErrorMessage>
      )}

      <div className="flex justify-end gap-2">
        <Button disabled={isSubmitting} onClick={onCancel}>취소</Button>
        <Button type="submit" variant="primary" disabled={isSubmitting}>
          {isSubmitting ? '저장 중' : '저장'}
        </Button>
      </div>
    </form>
  )
}
