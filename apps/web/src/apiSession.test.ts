// @vitest-environment jsdom
import { afterEach, expect, test, vi } from 'vitest'

// Fictional data only. The session kept in the browser, as the app finds it when it starts.
const KEY = 'case-assistant-session'
afterEach(() => { vi.restoreAllMocks(); sessionStorage.clear(); vi.resetModules() })

test('a kept session is read at start-up; a damaged one means signed out, not a blank page', async () => {
  sessionStorage.setItem(KEY, JSON.stringify({ token: 'fictional', user: { permissions: ['audit.read'] } }))
  const kept = await import('./api')
  expect(kept.can('audit.read')).toBe(true)
  vi.resetModules()
  sessionStorage.setItem(KEY, '{damaged')
  const damaged = await import('./api')
  expect(damaged.currentSession()).toBeNull()
  expect(damaged.can('audit.read')).toBe(false)
})

test('a browser that refuses to store the session still signs in and out', async () => {
  const api = await import('./api')
  vi.spyOn(Storage.prototype, 'setItem').mockImplementation(() => { throw new Error('private mode') })
  const seen = vi.fn()
  api.onSessionChange(seen)
  api.setSession({ token: 'fictional', user: { permissions: ['audit.read'] } } as unknown as NonNullable<ReturnType<typeof api.currentSession>>)
  expect(api.can('audit.read')).toBe(true)
  api.setSession(null)
  expect(api.currentSession()).toBeNull()
  expect(seen).toHaveBeenCalledTimes(2)
})
