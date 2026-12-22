import { zodResolver } from '@hookform/resolvers/zod'
import { useForm, type DefaultValues } from 'react-hook-form'
import { Link } from 'react-router'
import { Button } from '@/components/Button'
import { ErrorMessage } from '@/components/ErrorMessage'
import { Field } from '@/components/Field'
import { ApiError } from '@/lib/apiClient'
import { consultationSchema, type ConsultationFormInput } from '../consultationSchema'
import { STATUS_LABELS, STATUSES, TYPE_LABELS, TYPES, type ConsultationRequest } from '../types'

type ConsultationFormProps = {
  defaultValues: DefaultValues<ConsultationFormInput>
  onSubmit: (request: ConsultationRequest) => Promise<unknown>
  onCancel: () => void
}

const isFormField = (field: string): field is keyof ConsultationFormInput => field in consultationSchema.shape

export function ConsultationForm({ defaultValues, onSubmit, onCancel }: ConsultationFormProps) {
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<ConsultationFormInput, unknown, ConsultationRequest>({
    resolver: zodResolver(consultationSchema),
    defaultValues,
  })

  const submit = handleSubmit(async (request) => {
    try {
      await onSubmit(request)
    } catch (error) {
      if (!(error instanceof ApiError)) throw error
      const messages = new Map(error.errors.map(({ field, message }) => [field, message]))
      const fields = [...messages.keys()].filter(isFormField)
      fields.forEach((field, index) =>
        setError(field, { message: messages.get(field) }, { shouldFocus: index === 0 }),
      )
      if (fields.length === 0) {
        setError('root', { type: String(error.status), message: error.message })
      }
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
            // max가 없으면 Chrome에서 연도를 여섯 자리까지 입력받는다
            <input type="datetime-local" max="9999-12-31T23:59" {...control} {...register('consultedAt')} />
          )}
        </Field>
      </div>
      <Field label="상담 내용" error={errors.content?.message}>
        {(control) => <textarea rows={12} {...control} {...register('content')} />}
      </Field>

      {errors.root && (
        <ErrorMessage message={errors.root.message ?? ''}>
          {errors.root.type === '409' && (
            <Link to="/" className="text-danger font-medium underline">
              목록으로 가기
            </Link>
          )}
        </ErrorMessage>
      )}

      <div className="flex justify-end gap-2">
        <Button onClick={onCancel}>취소</Button>
        <Button type="submit" variant="primary" disabled={isSubmitting}>
          {isSubmitting ? '저장 중' : '저장'}
        </Button>
      </div>
    </form>
  )
}
