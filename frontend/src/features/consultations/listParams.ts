import { STATUSES, TYPES, type ConsultationFilter } from './types'

export const CUSTOMER_NAME_MAX = 50

export function parseFilter(params: URLSearchParams): ConsultationFilter {
  const type = TYPES.find((code) => code === params.get('type'))
  const status = STATUSES.find((code) => code === params.get('status'))
  const customerName = params.get('customerName')?.trim()
  return {
    ...(type && { type }),
    ...(status && { status }),
    ...(customerName &&
      customerName.length <= CUSTOMER_NAME_MAX &&
      !customerName.includes('\0') && { customerName }),
  }
}
