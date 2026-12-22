import type { ReactNode } from 'react'
import { Button } from './Button'

type ErrorMessageProps = {
  message: string
  onRetry?: () => void
  isRetrying?: boolean
  children?: ReactNode
}

export function ErrorMessage({ message, onRetry, isRetrying, children }: ErrorMessageProps) {
  return (
    <div role="alert" className="flex flex-wrap items-center gap-4">
      <p className="text-danger">{message}</p>
      {onRetry && (
        <Button disabled={isRetrying} onClick={onRetry}>
          다시 시도
        </Button>
      )}
      {children}
    </div>
  )
}
