import { useId, type ReactNode } from 'react'

type ControlProps = {
  id: string
  className: string
  'aria-invalid': boolean
  'aria-describedby': string | undefined
}

type FieldProps = {
  label: string
  error?: string
  children: (control: ControlProps) => ReactNode
}

const CONTROL =
  'w-full rounded-lg border border-control bg-surface px-3 py-2 leading-5 aria-invalid:border-danger'

export function Field({ label, error, children }: FieldProps) {
  const id = useId()
  const errorId = `${id}-error`

  return (
    <div>
      <label htmlFor={id} className="mb-1.5 block font-medium">
        {label}
      </label>
      {children({
        id,
        className: CONTROL,
        'aria-invalid': error !== undefined,
        'aria-describedby': error === undefined ? undefined : errorId,
      })}
      {error && (
        <p id={errorId} className="text-danger mt-1.5">
          {error}
        </p>
      )}
    </div>
  )
}
