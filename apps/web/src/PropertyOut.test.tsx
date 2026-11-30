// @vitest-environment jsdom
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { act, cleanup, render, screen, within } from '@testing-library/react'
import axe from 'axe-core'
import PropertyOut from './PropertyOut'
import { setSession } from './api'
import { screensFor } from './screens'
import type { Movement, Out } from './propertyMovement'

// Fictional data only.
const item = (over: Partial<Out> = {}): Out => ({
  id: 'i1', label: 'E-01', fir_id: 'f1', fir_no: 1, fir_year: 2026, station: 'Fictional North PS', sent_to: 'lab', out_since: '2026-11-25T06:30:00Z', days_out: 5,
  moved_at: '2026-11-25T06:30:00Z', place: 'lab', seal_broken: false, report_on: null, report_days: null, withheld: false,
  description: 'Fictional iron rod', received_by: 'Fictional clerk', location: 'Fictional lab', purpose: 'Fictional test', ...over,
})
const answer: Movement = { truncated: false, items: [
  item(),
  item({ id: 'i2', label: 'E-02', fir_id: 'f2', fir_no: 2, sent_to: 'court', place: 'other', days_out: 12, out_since: '2026-11-18T06:30:00Z',
    moved_at: '2026-11-28T06:30:00Z', location: 'Fictional court store', purpose: null, received_by: null }),
  item({ id: 'i3', label: 'E-03', fir_id: 'f3', fir_no: 3, withheld: true, description: null, received_by: null, location: null, purpose: null,
    place: null, seal_broken: true, report_on: '2026-11-20', report_days: 10 }),
] }

function stub(body: unknown = answer, ok = true) {
  const calls: string[] = []
  vi.stubGlobal('fetch', vi.fn(async (url: string) => {
    calls.push(url)
    return { ok, status: ok ? 200 : 403, json: async () => body }
  }))
  return calls
}
const user = { id: 'u1', username: 'hc.fictional', full_name: 'HC Fictional', rank: 'HC', role: 'malkhana', station_id: 's1' as string | null }

beforeEach(() => {
  vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval'] })
  setSession({ token: 't', user })
})
afterEach(() => { cleanup(); vi.useRealTimers(); vi.unstubAllGlobals(); setSession(null) })

test('the items out, the ones to ask about first, with where, since when, the last hand-over and why', async () => {
  const calls = stub()
  render(<PropertyOut />)
  const table = await screen.findByRole('table', { name: 'Items out and not yet back' })
  expect(calls[0]).toContain('/api/property/out')
  expect(screen.getByText('At a lab: 2')).toBeTruthy()
  expect(screen.getByText('In court: 1')).toBeTruthy()
  const rows = within(table).getAllByRole('row').slice(1)
  expect(rows.map((r) => within(r).getAllByRole('cell')[0].querySelector('strong')!.textContent)).toEqual(['E-03', 'E-02', 'E-01'])
  const [red, amber, blue] = rows
  expect(red.textContent).toContain('Critical')
  expect(red.textContent).toContain('Seal recorded as not intact')
  expect(red.textContent).toContain('Report in 10 day(s) ago, item not back')
  expect(red.textContent).toContain('Details are not shown here on this case')
  expect(red.textContent).toContain('Last written place: Place not stated')
  expect(red.textContent).not.toContain('Received by')
  expect(amber.textContent).toContain('Action')
  expect(amber.textContent).toContain('In court')
  expect(amber.textContent).toContain('Since 2026-11-18 · 12 day(s)')
  expect(amber.textContent).toContain('12 days in court')
  expect(amber.textContent).toContain('Fictional court store')
  expect(amber.textContent).not.toContain('court store ·')
  expect(amber.textContent).toContain('Last written place: Elsewhere')
  expect(blue.textContent).toContain('Out')
  expect(blue.textContent).toContain('Fictional iron rod')
  expect(blue.textContent).toContain('Received by Fictional clerk')
  expect(blue.textContent).toContain('Fictional lab · Fictional test')
  expect(blue.textContent).not.toContain('Last written place')
  expect(within(blue).getByRole('link', { name: 'FIR 1/2026' }).getAttribute('href')).toBe('#/firs/f1')
  expect(screen.getByRole('link', { name: 'Open the case property register to write a hand-over' }).getAttribute('href')).toBe('#/property')
  expect(screen.queryByText(/500 items/)).toBeNull()
  vi.useRealTimers()
  const results = await axe.run(document.body, { rules: { region: { enabled: false } } })
  expect(results.violations).toEqual([])
})

test('the days are India days: a hand-over after midnight there is not shown as the day before', async () => {
  stub({ truncated: false, items: [item({ out_since: '2026-11-24T20:30:00.000+00:00', moved_at: '2026-11-24T20:30:00.000+00:00' })] })
  render(<PropertyOut />)
  const row = within(await screen.findByRole('table', { name: 'Items out and not yet back' })).getAllByRole('row')[1]
  expect(row.textContent).toContain('Since 2026-11-25')
  expect(row.textContent).not.toContain('2026-11-24')
})

test('read again every minute, and a cut list says so', async () => {
  const calls = stub({ ...answer, truncated: true })
  render(<PropertyOut />)
  expect(await screen.findByText('Only the 500 items longest out are shown.')).toBeTruthy()
  await act(async () => { vi.advanceTimersByTime(60_000) })
  expect(calls).toHaveLength(2)
})

test('nothing out says so, and a refusal is shown', async () => {
  stub({ items: [], truncated: false })
  render(<PropertyOut />)
  expect(await screen.findByText('No item of yours is out at a lab or a court.')).toBeTruthy()
  expect(screen.queryByRole('table')).toBeNull()
  cleanup()
  stub({ detail: 'Refused' }, false)
  render(<PropertyOut />)
  expect(await screen.findByRole('alert')).toBeTruthy()
  expect(screen.queryByRole('table')).toBeNull()
})

test('the screen is in the menu of whoever is posted at a station, and of nobody else', () => {
  expect(screensFor(user).map((s) => s.href)).toContain('#/property-out')
  expect(screensFor({ ...user, station_id: null }).map((s) => s.href)).not.toContain('#/property-out')
})
