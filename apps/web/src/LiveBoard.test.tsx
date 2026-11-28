// @vitest-environment jsdom
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { act, cleanup, render, screen, within } from '@testing-library/react'
import axe from 'axe-core'
import LiveBoard from './LiveBoard'
import { setSession } from './api'
import type { CustodyRow } from './custodyClock'

// Fictional data only.
const NOW = Date.parse('2026-11-28T12:00:00Z')
const at = (hoursAgo: number) => new Date(NOW - hoursAgo * 3_600_000).toISOString()
const custodyRow = (over: Partial<CustodyRow>): CustodyRow => ({
  arrest_id: 'a', fir_id: 'f1', fir_no: 7, fir_year: 2026, station: 'Fictional PS', person_label: 'A1',
  arrested_at: at(10), produce_by: at(-14), first_remand_on: null, remand_after_24_hours: false,
  chargesheet_last_day: null, days_left: null, chargesheet_filed_on: null, from_old_records: false, ...over,
})
const call = (over: object) => ({
  id: 'c', received_at: at(1), place: 'Fictional Market Road', kind: 'accident', vehicle: null, caller_name: 'Fictional Caller',
  caller_contact: '90000 00000', details: 'Fictional details', withheld: false, entered_by_name: 'HC Fictional Desk', acknowledged_at: null,
  acknowledged_by_name: null, complaint_id: null, diary_no: null, sent: [], ...over,
})
const ANSWERS: Record<string, unknown> = {
  '/api/duty-roster?stationId=s1': { now: { shift: 'morning', on_duty: [{ id: 'o1', full_name: 'PC Fictional Beat', rank: 'PC', post: 'beat' }] } },
  '/api/calls-112?stationId=s1': { can_handle: true, rows: [
    call({ id: 'new' }),
    call({ id: 'nameless', kind: 'other', acknowledged_at: at(0.2), acknowledged_by_name: null }),
    call({ id: 'acked', kind: 'dispute', acknowledged_at: at(0.5), acknowledged_by_name: 'SI Fictional Duty', vehicle: 'MH-00-FAKE', sent: [{}, {}] }),
    call({ id: 'opened', complaint_id: 'x' }),
    call({ id: 'diary', diary_no: 4 }),
  ] },
  '/api/custody': [
    custodyRow({ arrest_id: 'limit', person_label: 'A2', first_remand_on: '2026-11-25', chargesheet_last_day: '2027-01-23', days_left: 56 }),
    custodyRow({ arrest_id: 'over', person_label: null, fir_id: 'f2', fir_no: 8, arrested_at: at(25), produce_by: at(1) }),
    custodyRow({ arrest_id: 'cs', person_label: 'A4', chargesheet_filed_on: '2026-11-27', first_remand_on: '2026-10-01' }),
    custodyRow({ arrest_id: 'old', person_label: 'B1', from_old_records: true }),
  ],
  '/api/complaints?open=true&names=false': [
    { id: 'k1', received_at: at(3), kind: 'cheating', signed_at: null, steps_overdue: 2, enquiry_overdue: false },
    { id: 'k2', received_at: at(5), kind: 'unknown_kind', signed_at: at(4), steps_overdue: 0, enquiry_overdue: true },
    { id: 'k3', received_at: at(6), kind: 'cheating', signed_at: at(5), steps_overdue: 0 },
  ],
  '/api/complaint-kinds': [{ id: 'cheating', label: 'Cheating', steps: [] }],
}

function stub(answers: Record<string, unknown> = ANSWERS, fail: string[] = []) {
  const calls: string[] = []
  vi.stubGlobal('fetch', vi.fn(async (url: string) => {
    calls.push(url)
    if (fail.includes(url)) return { ok: false, status: 403, json: async () => ({ message: `Refused: ${url}` }) }
    return { ok: true, status: 200, json: async () => answers[url] }
  }))
  return calls
}

const signIn = (permissions: string[], station: string | null = 's1') =>
  setSession({ token: 't', user: { id: 'u1', username: 'sho.fictional', full_name: 'Insp Fictional', rank: 'PI', role: 'sho', station_id: station, permissions } as never })

beforeEach(() => {
  vi.useFakeTimers({ toFake: ['Date', 'setInterval', 'clearInterval'] })
  vi.setSystemTime(NOW)
  signIn(['fir.register'])
})
afterEach(() => { cleanup(); vi.useRealTimers(); vi.unstubAllGlobals(); setSession(null) })

test('who is on duty, the 112 events not yet opened, the accused in custody and the complaints waiting, without a name', async () => {
  const calls = stub()
  const { container } = render(<LiveBoard />)
  expect(await screen.findByText('PC Fictional Beat (PC): Beat')).toBeTruthy()

  const ev = within(screen.getByRole('region', { name: 'Open 112 events: 3' })).getAllByRole('listitem').filter((li) => !li.textContent?.includes('Other'))
  expect(ev).toHaveLength(2)                                    // the one opened as a complaint and the diary entry are gone
  expect(ev[0].textContent).toContain('Not acknowledged')
  expect(ev[0].textContent).toContain('Accident · Fictional Market Road')
  expect(ev[1].textContent).not.toContain('Not acknowledged')
  expect(ev[1].textContent).toContain('Acknowledged by SI Fictional Duty · MH-00-FAKE · sent to 2 officer(s)')

  const held = within(await screen.findByRole('region', { name: 'In custody in your cases: 4' })).getAllByRole('listitem')
  expect(held.map((li) => li.querySelector('strong')?.textContent)).toEqual(['—', 'A2', 'B1', 'A4'])
  expect(held[0].textContent).toContain('Critical')
  expect(held[0].textContent).toContain('Produce by')
  expect(within(held[0]).getByRole('link', { name: 'FIR 8/2026' }).getAttribute('href')).toBe('#/firs/f2/arrests')
  expect(held[1].textContent).toContain('Chargesheet by 2027-01-23')
  expect(held[2].textContent).toContain('From old records')
  expect(held[3].textContent).toContain('Chargesheet filed 2026-11-27')

  const desk = within(await screen.findByRole('region', { name: 'Complaints waiting at the front desk: 3' })).getAllByRole('listitem')
  expect(desk[0].textContent).toContain('Critical')
  expect(desk[0].textContent).toContain('Cheating')
  expect(desk[0].textContent).toContain('Not yet signed · 2 step(s) overdue')
  expect(within(desk[0]).getByRole('link').getAttribute('href')).toBe('#/complaints/k1')
  expect(desk[1].textContent).toContain('unknown_kind')        // a kind the catalogue lacks is shown by its code
  expect(desk[1].textContent).toContain('Signed · preliminary enquiry overdue')
  expect(desk[2].textContent).not.toContain('Critical')

  // names are asked for nowhere and shown nowhere, even where the server would send them
  expect(calls).toContain('/api/complaints?open=true&names=false')
  expect(container.textContent).not.toContain('Fictional Caller')
  expect(container.textContent).not.toContain('90000')
  expect(container.textContent).not.toContain('Fictional details')
  expect(screen.getByRole('link', { name: '112 events' }).getAttribute('href')).toBe('#/calls-112')
  expect(screen.getByRole('link', { name: 'Custody clock' }).getAttribute('href')).toBe('#/custody')
})

test('everything is read again every minute', async () => {
  const calls = stub()
  render(<LiveBoard />)
  await screen.findByRole('region', { name: 'Complaints waiting at the front desk: 3' })
  const before = calls.filter((u) => u === '/api/custody').length
  await act(async () => { vi.advanceTimersByTime(60_000) })
  expect(calls.filter((u) => u === '/api/custody').length).toBe(before + 1)
  expect(calls.filter((u) => u.startsWith('/api/calls-112')).length).toBe(2)
  expect(calls.filter((u) => u.startsWith('/api/complaints?')).length).toBe(2)
  expect(calls.filter((u) => u === '/api/complaint-kinds').length).toBe(1)
})

test('an officer who does not register FIRs gets no complaints part and asks for none', async () => {
  signIn(['case.read'])
  const calls = stub({ ...ANSWERS, '/api/custody': [], '/api/calls-112?stationId=s1': { can_handle: false, rows: [] } })
  render(<LiveBoard />)
  expect(await screen.findByText('No accused of your cases is in custody.')).toBeTruthy()
  expect(await screen.findByText('No 112 event is waiting.')).toBeTruthy()
  expect(screen.queryByRole('region', { name: /Complaints waiting/ })).toBeNull()
  expect(calls.some((u) => u.startsWith('/api/complaint'))).toBe(false)
})

test('a part the server refuses says so and the other parts still show', async () => {
  stub(ANSWERS, ['/api/calls-112?stationId=s1', '/api/custody', '/api/complaints?open=true&names=false'])
  render(<LiveBoard />)
  expect(await screen.findByText('PC Fictional Beat (PC): Beat')).toBeTruthy()
  await vi.waitFor(() => expect(screen.getAllByRole('alert')).toHaveLength(3))
  expect(screen.getAllByRole('alert').map((a) => a.textContent)).toEqual(['The server answered 403 for /calls-112?stationId=s1',
    'The server answered 403 for /custody', 'The server answered 403 for /complaints?open=true&names=false'])
})

test('an account with no station is told so and nothing is read', async () => {
  signIn(['fir.register'], null)
  const calls = stub()
  render(<LiveBoard />)
  expect(screen.getByText(/not posted at a police station|no police station/i)).toBeTruthy()
  expect(calls).toEqual([])
})

test('the live board has no accessibility faults axe can see', async () => {
  stub()
  render(<LiveBoard />)
  await screen.findByRole('region', { name: 'Complaints waiting at the front desk: 3' })
  await screen.findByRole('region', { name: 'In custody in your cases: 4' })
  const result = await axe.run(document.body, { rules: { 'color-contrast': { enabled: false }, region: { enabled: false } } })
  expect(result.violations.map((v) => v.id)).toEqual([])
})
