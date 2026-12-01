// @vitest-environment jsdom
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { act, cleanup, render, screen, within } from '@testing-library/react'
import axe from 'axe-core'
import DistrictView from './DistrictView'
import { setSession } from './api'
import { screensFor } from './screens'
import type { District } from './districtView'

// Fictional data only.
const answer: District = {
  window_days: 21, truncated: false,
  stations: [
    { station_id: 's1', station: 'Fictional A PS', open_cases: 4, overdue: 0, due_7: 1, due_later: 2, without_io: 0, cases_with_gaps: 0, open_gaps: 0 },
    { station_id: 's2', station: 'Fictional B PS', open_cases: 9, overdue: 1, due_7: 0, due_later: 0, without_io: 3, cases_with_gaps: 1, open_gaps: 5 },
  ],
  cases: [
    { fir_id: 'f1', fir_no: 1, fir_year: 2026, station: 'Fictional B PS', kind: 'notice_reply', due_on: '2026-11-27', days_left: -3, open_gaps: 5 },
    { fir_id: 'f2', fir_no: 2, fir_year: 2026, station: 'Fictional A PS', kind: 'victim_progress_update', due_on: '2026-11-30', days_left: 0, open_gaps: 0 },
    { fir_id: 'f3', fir_no: 3, fir_year: 2026, station: 'Fictional A PS', kind: 'chargesheet_custody', due_on: '2026-12-19', days_left: 19, open_gaps: 0 },
  ],
}

function stub(body: unknown = answer, ok = true) {
  const calls: string[] = []
  vi.stubGlobal('fetch', vi.fn(async (url: string) => {
    calls.push(url)
    return { ok, status: ok ? 200 : 403, json: async () => body }
  }))
  return calls
}
const user = { id: 'u1', username: 'sp.fictional', full_name: 'SP Fictional', rank: 'SP', role: 'sp', station_id: 's1', permissions: ['district.view'] }

beforeEach(() => {
  vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval'] })
  setSession({ token: 't', user })
})
afterEach(() => { cleanup(); vi.useRealTimers(); vi.unstubAllGlobals(); setSession(null) })

test('the stations, the one with a deadline past first, and the cases at risk with their gaps', async () => {
  const calls = stub()
  render(<DistrictView />)
  const stations = await screen.findByRole('table', { name: 'Stations' })
  expect(calls[0]).toContain('/api/district')
  const [b, a] = within(stations).getAllByRole('row').slice(1)
  expect(within(b).getAllByRole('cell').map((c) => c.textContent)).toEqual(['Fictional B PSCritical', '9', '1', '0', '0', '3', '5 gap(s) in 1 case(s)'])
  expect(within(a).getAllByRole('cell').map((c) => c.textContent)).toEqual(['Fictional A PSAction', '4', '0', '1', '2', '0', 'None'])
  const [one, two, three] = within(screen.getByRole('table', { name: 'Cases overdue or due within 21 days' })).getAllByRole('row').slice(1)
  expect(one.textContent).toContain('Critical')
  expect(one.textContent).toContain('Reply to a notice')
  expect(one.textContent).toContain('2026-11-27 · 3 days overdue')
  expect(within(one).getByRole('link', { name: 'FIR 1/2026' }).getAttribute('href')).toBe('#/firs/f1/readiness')
  expect(within(one).getAllByRole('cell')[3].textContent).toBe('5')
  expect(two.textContent).toContain('Action')
  expect(two.textContent).toContain('Progress update to the victim')
  expect(two.textContent).toContain('Due today')
  expect(within(two).getAllByRole('cell')[3].textContent).toBe('None')
  expect(three.textContent).toContain('Upcoming')
  expect(three.textContent).toContain('19 days left')
  expect(screen.queryByText(/Only the 100 cases/)).toBeNull()
  vi.useRealTimers()
  const results = await axe.run(document.body, { rules: { region: { enabled: false } } })
  expect(results.violations).toEqual([])
})

test('read again every five minutes, not every minute, and a cut list says so', async () => {
  const calls = stub({ ...answer, truncated: true })
  render(<DistrictView />)
  expect(await screen.findByText(/Only the 100 cases with the earliest deadlines/)).toBeTruthy()
  await act(async () => { vi.advanceTimersByTime(299_000) })
  expect(calls).toHaveLength(1)
  await act(async () => { vi.advanceTimersByTime(1_000) })
  expect(calls).toHaveLength(2)
})

test('no case at risk, no open case at all, and a refusal each say so', async () => {
  stub({ ...answer, cases: [] })
  render(<DistrictView />)
  expect(await screen.findByText('No open case is overdue or due within 21 days.')).toBeTruthy()
  expect(screen.getAllByRole('table')).toHaveLength(1)
  cleanup()
  stub({ window_days: 21, stations: [], cases: [], truncated: false })
  render(<DistrictView />)
  expect(await screen.findByText('No open case in your reach.')).toBeTruthy()
  cleanup()
  stub({ detail: 'Refused' }, false)
  render(<DistrictView />)
  expect(await screen.findByRole('alert')).toBeTruthy()
  expect(screen.queryByRole('table')).toBeNull()
})

test('the screen is in the menu only with the permission district.view', () => {
  expect(screensFor(user).map((s) => s.href)).toContain('#/district')
  expect(screensFor({ ...user, permissions: ['chargesheet.approve'] }).map((s) => s.href)).not.toContain('#/district')
})
