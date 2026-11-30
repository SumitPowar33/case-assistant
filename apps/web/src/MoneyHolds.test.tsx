// @vitest-environment jsdom
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { act, cleanup, render, screen, within } from '@testing-library/react'
import axe from 'axe-core'
import MoneyHolds from './MoneyHolds'
import { setSession } from './api'
import type { Freeze, HoldCase } from './moneyHolds'

// Fictional data only. 12:00 UTC is 17:30 IST on 28 Nov.
const NOW = Date.parse('2026-11-28T12:00:00Z')
const freeze = (over: Partial<Freeze> = {}): Freeze => ({
  notice_id: 'n1', addressee: 'Nodal Officer, Fictional Bank', accounts: 2, status: 'sent', issued_at: '2026-11-25T05:00:00Z',
  reply_due_on: '2026-12-02', last_reply_at: null, report_due_on: '2026-11-26', reported_on: '2026-11-25', released_on: null, held_paise: 620000, ...over,
})
const hold = (over: Partial<HoldCase> = {}): HoldCase => ({
  fir_id: 'f1', fir_no: 1, fir_year: 2026, station: 'Fictional North PS', protected: false,
  complaint_received_at: '2026-11-24T10:00:00Z', report_1930_asked: true, report_1930_due_at: '2026-11-24T11:00:00Z',
  report_1930_at: '2026-11-24T10:40:00Z', report_1930_note: 'Ack 31415 (fictional)', transferred_paise: 980000, held_paise: 630000, freezes: [], ...over,
})
const rows = [
  hold({ freezes: [freeze({ status: 'reply_incomplete', last_reply_at: '2026-11-27T06:00:00Z', reply_due_on: '2026-11-27' })] }),
  hold({ fir_id: 'f2', fir_no: 2, report_1930_at: null, report_1930_note: null, transferred_paise: 0, held_paise: 0 }),
  hold({ fir_id: 'f3', fir_no: 3, report_1930_asked: false, report_1930_due_at: null, report_1930_at: null, report_1930_note: null, complaint_received_at: null,
    freezes: [freeze({ notice_id: 'n3', reported_on: null, report_due_on: '2026-11-29', accounts: 1, held_paise: 0 }),
      freeze({ notice_id: 'n4', status: 'complete', reported_on: '2026-11-01', released_on: '2026-11-20', reply_due_on: '2026-11-05' })] }),
  hold({ fir_id: 'f4', fir_no: 4, report_1930_at: '2026-11-24T11:30:00Z', report_1930_note: null, protected: true }),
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

test('each online-fraud case, red first, with its 1930 report, the money and each freeze', async () => {
  stub()
  render(<MoneyHolds />)
  const table = await screen.findByRole('table', { name: 'Online-fraud cases: 4' })
  const body = within(table).getAllByRole('row').slice(1)
  expect(body.map((r) => r.querySelector('strong')?.textContent)).toEqual(['FIR 2/2026', 'FIR 1/2026', 'FIR 3/2026', 'FIR 4/2026'])

  const two = body[0]
  expect(within(two).getByRole('link', { name: 'FIR 2/2026' }).getAttribute('href')).toBe('#/firs/f2/money')
  expect(two.textContent).toContain('Critical')
  expect(two.textContent).toContain('1 waiting')
  expect(two.textContent).toContain('Not yet recorded as reported')
  expect(two.textContent).toMatch(/Due by 24 Nov 2026, 4:30\s?pm IST/i)
  expect(two.textContent).toContain('Moved out: Rs 0')
  expect(two.textContent).toContain('No freeze notice sent')

  const one = body[1]
  expect(one.textContent).toContain('Action')
  expect(one.textContent).toMatch(/Reported 24 Nov 2026, 4:10\s?pm IST/i)
  expect(one.textContent).toContain('40 minutes after the information')
  expect(one.querySelector('.late')).toBeNull()
  expect(one.textContent).toContain('Note: Ack 31415 (fictional)')
  expect(one.textContent).toContain('Moved out: Rs 9,800')
  expect(one.textContent).toContain('Held by banks: Rs 6,300')
  expect(one.textContent).toContain('Nodal Officer, Fictional Bank')
  expect(one.textContent).toContain('2 accounts')
  expect(one.textContent).toContain('Reply incomplete')
  expect(one.textContent).toMatch(/last reply 27 Nov 2026/)
  expect(one.textContent).toContain('reply due 2026-11-27')
  expect(one.textContent).toContain('Reply late')
  expect(one.textContent).toContain('Held on these accounts: Rs 6,200')
  expect(one.textContent).toContain('Reported to the Magistrate 2026-11-25')

  const three = body[2]
  expect(three.textContent).toContain('Not taken at the front desk here')
  expect(three.textContent).toContain('Report to the Magistrate due 2026-11-29')
  expect(three.textContent).toContain('1 accounts')
  expect(three.textContent).toContain('Released 2026-11-20')
  expect(three.textContent).toContain('Reply complete')
  expect(three.textContent).not.toContain('reply due 2026-11-05')   // a complete reply has no day left

  const four = body[3]
  expect(four.textContent).toContain('On track')
  expect(four.textContent).toContain('Nothing waiting')
  expect(four.textContent).toContain('90 minutes after the information')
  expect(four.querySelector('.late')).not.toBeNull()                 // after the golden hour
  expect(four.textContent).not.toContain('Note:')
})

test('a 1930 report not yet due is amber, and a freeze report due today is red', async () => {
  stub([hold({ report_1930_at: null, report_1930_note: null, complaint_received_at: '2026-11-28T11:30:00Z', report_1930_due_at: '2026-11-28T12:30:00Z',
    freezes: [freeze({ reported_on: null, report_due_on: '2026-11-28' })] })])
  render(<MoneyHolds />)
  const row = within(await screen.findByRole('table')).getAllByRole('row')[1]
  expect(row.querySelectorAll('.chip.c-warn').length).toBe(1)
  expect(row.querySelectorAll('.chip.c-crit').length).toBe(2)       // the case and the freeze report
  expect(row.textContent).toContain('2 waiting')
})

test('read again every minute; empty and refused answers', async () => {
  const calls = stub([])
  render(<MoneyHolds />)
  expect(await screen.findByText('No online-fraud case of yours is open.')).toBeTruthy()
  expect(calls).toHaveLength(1)
  expect(calls[0]).toContain('/api/money-holds')
  await act(async () => { vi.advanceTimersByTime(60_000) })
  expect(calls).toHaveLength(2)
  cleanup()
  vi.stubGlobal('fetch', vi.fn(async () => ({ ok: false, status: 500, json: async () => ({ message: 'Fictional failure' }) })))
  render(<MoneyHolds />)
  expect(await screen.findByRole('alert')).toBeTruthy()
})

test('the tracker has no accessibility faults axe can see', async () => {
  vi.useRealTimers()
  stub()
  render(<MoneyHolds />)
  await screen.findByRole('table', { name: 'Online-fraud cases: 4' })
  const result = await axe.run(document.body, { rules: { 'color-contrast': { enabled: false }, region: { enabled: false } } })
  expect(result.violations.map((v) => v.id)).toEqual([])
})
