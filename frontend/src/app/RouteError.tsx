import { ErrorMessage } from '@/components/ErrorMessage'

export function RouteError() {
  return (
    <main className="mx-auto max-w-6xl px-6 py-8">
      <ErrorMessage
        message="화면을 표시하는 중 오류가 발생했습니다."
        onRetry={() => window.location.reload()}
      />
    </main>
  )
}
