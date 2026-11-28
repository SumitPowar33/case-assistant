// @vitest-environment jsdom
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { act, cleanup, render, screen, within } from '@testing-library/react'
import Custody from './Custody'
import { setSession } from './api'
import type { CustodyRow } from './custodyClock'

// Fictional data only.
const NOW = Date.parse('2026-11-28T12:00:00Z')
const at = (hoursAgo: number) => new Date(NOW - hoursAgo * 3_600_000).toISOString()
const row = (over: Partial<CustodyRow>): CustodyRow => ({
  arrest_id: 'a', fir_id: 'f1', fir_no: 7, fir_year: 2026, station: 'Fictional PS', person_label: 'A1',
  arrested_at: at(10), produce_by: at(-14), first_remand_on: null, remand_after_24_hours: false,
  chargesheet_last_day: null, days_left: null, chargesheet_filed_on: null, from_old_records: false, ...over,
})
const rows = [
  row({ arrest_id: 'cs', person_label: 'A4', chargesheet_filed_on: '2026-11-27', first_remand_on: '2026-10-01', arrested_at: at(1400) }),
  row({ arrest_id: 'limit', person_label: 'A2', first_remand_on: '2026-11-25', remand_after_24_hours: true, chargesheet_last_day: '2027-01-23', days_left: 56, arrested_at: at(80), produce_by: at(56) }),
  row({ arrest_id: 'over', person_label: null, fir_id: 'f2', fir_no: 8, arrested_at: at(25.5), produce_by: at(1.5) }),
  row({ arrest_id: 'fresh', person_label: 'A1' }),
  row({ arrest_id: 'old', person_label: 'B1', from_old_records: true, arrested_at: at(2000) }),
  row({ arrest_id: 'due', person_label: 'A5', first_remand_on: '2026-10-01', chargesheet_last_day: '2026-11-29', days_left: 1, arrested_at: at(1500) }),
  row({ arrest_id: 'today', person_label: 'A6', first_remand_on: '2026-10-01', chargesheet_last_day: '2026-11-28', days_left: 0, arrested_at: at(1501) }),
  row({ arrest_id: 'late', person_label: 'A7', first_remand_on: '2026-09-01', chargesheet_last_day: '2026-11-26', days_left: -2, arrested_at: at(1600) }),
]

function stub(answer: unknown = rows) {
  const calls: string[] = []
  vi.stubGlobal('fetch', vi.fn(async (url: string) => {
    calls.push(url)
    return { ok: true, status: 200, json: async () => answer }
  }))
  return calls
}

beforeEach(() => {
  vi.useFakeTimers({ toFake: ['Date', 'setInterval', 'clearInterval'] })
  vi.setSystemTime(NOW)
  setSession({ token: 't', user: { id: 'u1', username: 'si.fictional', full_name: 'SI Fictional', rank: 'SI', role: 'io', station_id: 's1' } })
})
afterEach(() => { cleanup(); vi.useRealTimers(); vi.unstubAllGlobals(); setSession(null) })

test('every accused in custody, the most urgent first, with the time held, the remand status and what is due', async () => {
  stub()
  render(<Custody />)
  const table = await screen.findByRole('table', { name: 'Accused in custody: 8' })
  const body = within(table).getAllByRole('row').slice(1)
  expect(body.map((r) => within(r).getAllByRole('cell')[0].querySelector('strong')?.textContent))
    .toEqual(['A7', '—', 'A6', 'A1', 'A5', 'A2', 'B1', 'A4'])
  const over = body[1]
  expect(over.textContent).toContain('Critical')
  expect(over.textContent).toContain('Not yet produced before the Magistrate')
  expect(over.textContent).toContain('Past the 24 hours by 1 h 30 min')
  expect(over.textContent).toContain('25 hours since arrest')
  expect(within(over).getByRole('link', { name: 'FIR 8/2026' }).getAttribute('href')).toBe('#/firs/f2/arrests')
  const fresh = body[3]
  expect(fresh.textContent).toContain('Upcoming')
  expect(fresh.textContent).toContain('14 h 0 min left')
  expect(fresh.textContent).toContain('10 hours since arrest')
  const limit = body[5]
  expect(limit.textContent).toContain('First remand 2026-11-25')
  expect(limit.textContent).toContain('Chargesheet by 2027-01-23')
  expect(limit.textContent).toContain('56 days left')
  expect(limit.textContent).toContain('First remand recorded after the 24 hours')
  expect(limit.textContent).toContain('3 days since arrest')
  expect(body[0].textContent).toContain('2 days overdue')
  expect(body[2].textContent).toContain('Due today')
  expect(body[4].textContent).toContain('1 days left')
  expect(body[6].textContent).toContain('From old records: production not tracked')
  expect(body[6].textContent).toContain('No clock')
  expect(body[7].textContent).toContain('Chargesheet filed 2026-11-27; the custody limit no longer runs')
  expect(body[7].textContent).not.toContain('Chargesheet by')
})

test('the list is read again every minute and the clock moves on', async () => {
  const calls = stub([row({ arrest_id: 'fresh' })])
  render(<Custody />)
  expect(await screen.findByText('14 h 0 min left')).toBeTruthy()
  expect(calls).toEqual(['/api/custody'])
  await act(async () => { vi.advanceTimersByTime(61_000) })
  expect(await screen.findByText('13 h 58 min left')).toBeTruthy()
  expect(calls).toEqual(['/api/custody', '/api/custody'])
})

test('no one in custody says so, and a refusal is shown', async () => {
  stub([])
  render(<Custody />)
  expect(await screen.findByText('No accused of your cases is in custody.')).toBeTruthy()
  cleanup()
  vi.stubGlobal('fetch', vi.fn(async () => ({ ok: false, status: 500, json: async () => ({}) })))
  render(<Custody />)
  expect((await screen.findByRole('alert')).textContent).toContain('The server answered 500 for /custody')
})
