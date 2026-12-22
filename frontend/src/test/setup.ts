import '@testing-library/jest-dom/vitest'
import { cleanup } from '@testing-library/react'
import { afterAll, afterEach, beforeAll, beforeEach } from 'vitest'
import { resetStore } from '@/mocks/consultationStore'
import { server } from '@/mocks/server'

// jsdom에는 구현이 없고 ScrollRestoration이 호출한다
window.scrollTo = () => {}

beforeAll(() => server.listen({ onUnhandledFrame: 'error' }))
beforeEach(resetStore)
afterEach(() => {
  cleanup()
  server.resetHandlers()
})
afterAll(() => server.close())
