export const TYPE_LABELS = {
  INQUIRY: '문의',
  COMPLAINT: '불만',
  REQUEST: '요청',
  ETC: '기타',
} as const

export const STATUS_LABELS = {
  RECEIVED: '접수',
  IN_PROGRESS: '처리중',
  COMPLETED: '완료',
} as const

export type ConsultationType = keyof typeof TYPE_LABELS
export type ConsultationStatus = keyof typeof STATUS_LABELS

export const TYPES = Object.keys(TYPE_LABELS) as ConsultationType[]
export const STATUSES = Object.keys(STATUS_LABELS) as ConsultationStatus[]

export type ConsultationRequest = {
  customerName: string
  customerPhone: string
  type: ConsultationType
  content: string
  consultedAt: string
  status: ConsultationStatus
}

export type ConsultationUpdateRequest = ConsultationRequest & { version: number }

export type ConsultationDetail = ConsultationRequest & {
  id: number
  createdAt: string
  updatedAt: string
  version: number
}

export type ConsultationListItem = Omit<ConsultationDetail, 'content' | 'version'>

export type ConsultationPage = {
  items: ConsultationListItem[]
  nextCursor: string | null
}

export const PAGE_SIZES = ['10', '20', '50'] as const

export const SORTS = ['CONSULTED_AT_DESC', 'CONSULTED_AT_ASC', 'CREATED_AT_DESC', 'CREATED_AT_ASC'] as const
export type ConsultationSort = (typeof SORTS)[number]

export type ConsultationFilter = {
  type?: ConsultationType
  status?: ConsultationStatus
  customerName?: string
  size?: (typeof PAGE_SIZES)[number]
  sort?: ConsultationSort
}

export const STATS_PERIOD_LABELS = {
  TODAY: '오늘',
  LAST_7_DAYS: '최근 7일',
  LAST_30_DAYS: '최근 30일',
  LAST_365_DAYS: '최근 1년',
  ALL: '전체',
} as const

export type StatsPeriod = keyof typeof STATS_PERIOD_LABELS

export const STATS_PERIODS = Object.keys(STATS_PERIOD_LABELS) as StatsPeriod[]

export type ConsultationStats = {
  todayCount: number
  typeCounts: Record<ConsultationType, number>
}
