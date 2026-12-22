export const CATEGORY_LABELS = {
  BILLING: '요금',
  QUALITY: '품질',
  CANCELLATION: '해지',
  ETC: '기타',
} as const

export const SENTIMENT_LABELS = {
  POSITIVE: '긍정',
  NEUTRAL: '중립',
  NEGATIVE: '부정',
} as const

export type SummaryCategory = keyof typeof CATEGORY_LABELS
export type SummarySentiment = keyof typeof SENTIMENT_LABELS

export type SummaryJob = {
  id: number
  consultationId: number
  status: 'PENDING' | 'RUNNING' | 'SUCCEEDED' | 'FAILED'
  createdAt: string
}

export type Summary = {
  consultationId: number
  summary: string
  category: SummaryCategory
  sentiment: SummarySentiment
  model: string
  createdAt: string
  contentChanged: boolean
}
