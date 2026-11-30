// @vitest-environment jsdom
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { act, cleanup, render, screen, within } from '@testing-library/react'
import axe from 'axe-core'
import CourtCalendar from './CourtCalendar'
import { setSession } from './api'
import type { Calendar, Hearing } from './courtCalendar'

// Fictional data only.
const h = (over: Partial<Hearing> = {}): Hearing => ({
  event_id: 'e1', on_date: '2026-11-28', days_away: 0, kind: 'prosecution_evidence', court: 'Fictional Sessions Court', case_no: 'SC 12/2026',
  fir_id: 'f1', fir_no: 1, fir_year: 2026, station: 'Fictional North PS', io_id: 'u1', io_name: 'SI Fictional', io_rank: 'SI',
  summons_open: 1, summons_total: 3, duties: [{ kind: 'weekly_off', shift: null, post: null }], roster_used: true, ...over,
})
const calendar: Calendar = { days: 30, hearings: [
  h(),
  h({ event_id: 'e2', fir_id: 'f2', fir_no: 2, kind: 'arguments', court: null, case_no: null, io_name: 'SI Other', io_rank: null,
    summons_open: 0, summons_total: 2, duties: [{ kind: 'duty', shift: 'morning', post: 'court' }] }),
  h({ event_id: 'e3', fir_id: 'f3', fir_no: 3, on_date: '2026-12-08', days_away: 10, io_id: null, io_name: null, io_rank: null,
    summons_open: 0, summons_total: 0, duties: [] }),
  h({ event_id: 'e4', fir_id: 'f4', fir_no: 4, on_date: '2026-12-02', days_away: 4, court: 'Fictional Court', case_no: null, summons_open: 0, summons_total: 0,
    duties: [{ kind: 'duty', shift: 'evening', post: 'patrol' }] }),
] }
// the server sends them in date order
calendar.hearings = [calendar.hearings[0], calendar.hearings[1], calendar.hearings[3], calendar.hearings[2]]

function stub(answer: unknown = calendar, ok = true) {
  const calls: string[] = []
  vi.stubGlobal('fetch', vi.fn(async (url: string) => {
    calls.push(url)
    return { ok, status: ok ? 200 : 403, json: async () => answer }
  }))
  return calls
}

beforeEach(() => {
  vi.useFakeTimers({ toFake: ['Date', 'setInterval', 'clearInterval'] })
  vi.setSystemTime(Date.parse('2026-11-28T06:00:00Z'))
  setSession({ token: 't', user: { id: 'u1', username: 'si.fictional', full_name: 'SI Fictional', rank: 'SI', role: 'io', station_id: 's1' } })
})
afterEach(() => { cleanup(); vi.useRealTimers(); vi.unstubAllGlobals(); setSession(null) })

test('the court dates day by day with the officer, the summons and the roster of that day', async () => {
  stub()
  render(<CourtCalendar />)
  const today = await screen.findByRole('table', { name: 'Court dates on 2026-11-28: 2' })
  expect(screen.getAllByRole('heading', { level: 2 }).map((x) => x.textContent)).toEqual(['2026-11-28 today', '2026-12-02 in 4 day(s)', '2026-12-08 in 10 day(s)'])
  const [one, two] = within(today).getAllByRole('row').slice(1)
  expect(within(one).getByRole('link', { name: 'FIR 1/2026' }).getAttribute('href')).toBe('#/firs/f1')
  expect(one.textContent).toContain('Fictional North PS')
  expect(one.textContent).toContain('Critical')
  expect(one.textContent).toContain('Fictional Sessions Court · SC 12/2026')
  expect(one.textContent).toContain('SI Fictional (SI)')
  expect(one.textContent).toContain('1 of 3 witness(es) not yet served')
  expect(one.textContent).toContain('Off or on leave that day')
  expect(one.textContent).toContain('Weekly off')
  expect(within(one).getByRole('link', { name: 'Open the duty roster' }).getAttribute('href')).toBe('#/roster')
  expect(two.textContent).toContain('Upcoming')
  expect(two.textContent).toContain('SI Other')
  expect(two.textContent).not.toContain('SI Other (')
  expect(two.textContent).toContain('All 2 witness(es) served or done')
  expect(two.textContent).toContain('On court duty')
  expect(two.textContent).toContain('Morning (6 am to 2 pm), Court duty')
  expect(within(two).queryByRole('link', { name: 'Open the duty roster' })).toBeNull()
  const four = within(screen.getByRole('table', { name: 'Court dates on 2026-12-02: 1' })).getAllByRole('row')[1]
  expect(four.textContent).toContain('Critical')
  expect(four.textContent).toContain('Fictional Court')
  expect(four.textContent).not.toContain(' · ')
  expect(four.textContent).toContain('On another duty, not court')
  expect(four.textContent).toContain('No summons recorded')
  const three = within(screen.getByRole('table', { name: 'Court dates on 2026-12-08: 1' })).getAllByRole('row')[1]
  expect(three.textContent).toContain('No investigating officer')
  expect(three.textContent).toContain('No roster entry to compare yet')
  expect(three.textContent).toContain('Upcoming')
  expect(screen.getByRole('link', { name: 'Open the court and trial tracker' }).getAttribute('href')).toBe('#/court')
  const results = await axe.run(document.body, { rules: { region: { enabled: false } } })
  expect(results.violations).toEqual([])
})

test('nothing rostered within the week is amber with a link to the roster', async () => {
  stub({ days: 30, hearings: [h({ duties: [], summons_open: 0, days_away: 5, on_date: '2026-12-03' })] })
  render(<CourtCalendar />)
  const row = within(await screen.findByRole('table', { name: 'Court dates on 2026-12-03: 1' })).getAllByRole('row')[1]
  expect(row.textContent).toContain('Action')
  expect(row.textContent).toContain('Nothing rostered that day')
  expect(within(row).getByRole('link', { name: 'Open the duty roster' })).toBeTruthy()
})

test('read again every minute', async () => {
  const calls = stub()
  render(<CourtCalendar />)
  await screen.findByRole('table', { name: 'Court dates on 2026-11-28: 2' })
  expect(calls).toHaveLength(1)
  expect(calls[0]).toContain('/api/court-calendar')
  await act(async () => { vi.advanceTimersByTime(60_000) })
  expect(calls).toHaveLength(2)
})

test('an empty calendar says so, and a refusal is shown', async () => {
  stub({ days: 30, hearings: [] })
  render(<CourtCalendar />)
  expect(await screen.findByText('No court date in your cases in the next 30 days.')).toBeTruthy()
  cleanup()
  stub({ detail: 'Refused' }, false)
  render(<CourtCalendar />)
  expect(await screen.findByRole('alert')).toBeTruthy()
  expect(screen.queryByRole('table')).toBeNull()
})
