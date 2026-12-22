export type FieldViolation = { field: string; message: string }

type ProblemDetail = { detail?: string; errors?: FieldViolation[] }

const UNEXPECTED_MESSAGE = '일시적인 오류가 발생했습니다.'
const NETWORK_MESSAGE = '서버에 연결할 수 없습니다. 네트워크 상태를 확인해 주세요.'

export class ApiError extends Error {
  // 응답을 받지 못한 네트워크 오류면 undefined다
  readonly status: number | undefined
  readonly errors: FieldViolation[]

  constructor(message: string, status?: number, errors: FieldViolation[] = []) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.errors = errors
  }
}

type RequestOptions = {
  method?: 'GET' | 'POST' | 'PUT'
  body?: unknown
  signal?: AbortSignal
}

export async function request<T>(path: string, { method = 'GET', body, signal }: RequestOptions = {}): Promise<T> {
  let response: Response
  try {
    response = await fetch(`/api${path}`, {
      method,
      signal,
      headers: {
        Accept: 'application/json',
        ...(body !== undefined && { 'Content-Type': 'application/json' }),
      },
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch (error) {
    if (signal?.aborted) throw error
    throw new ApiError(NETWORK_MESSAGE)
  }

  // 프록시가 돌려주는 502는 JSON이 아니다
  const payload: unknown = await response.json().catch(() => null)
  if (!response.ok || payload === null) {
    const problem = payload as ProblemDetail | null
    throw new ApiError(problem?.detail ?? UNEXPECTED_MESSAGE, response.status, problem?.errors)
  }
  return payload as T
}
