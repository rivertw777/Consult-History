import { expect, it } from 'vitest'
import { formatPhone } from './phone'

it.each([
  ['01012345678', '010-1234-5678'],
  ['0212345678', '02-1234-5678'],
  ['15881234', '1588-1234'],
  ['821012345678901', '821012345678901'],
])('연락처 %s를 %s로 표시한다', (phone, expected) => {
  expect(formatPhone(phone)).toBe(expected)
})
