import { expect, test } from 'vitest'
import { byUrgency, minutesTo1930, needs, worst, type Freeze, type HoldCase } from './moneyHolds'

// Fictional data only. 12:00 UTC is 17:30 IST, so "today" in India is 28 Nov.
const NOW = Date.parse('2026-11-28T12:00:00Z')
const freeze = (over: Partial<Freeze> = {}): Freeze => ({
  notice_id: 'n1', addressee: 'Nodal Officer, Fictional Bank', accounts: 2, status: 'sent', issued_at: '2026-11-25T05:00:00Z',
  reply_due_on: '2026-12-02', last_reply_at: null, report_due_on: '2026-11-29', reported_on: null, released_on: null, held_paise: 0, ...over,
})
const hold = (over: Partial<HoldCase> = {}): HoldCase => ({
  fir_id: 'f1', fir_no: 1, fir_year: 2026, station: 'Fictional PS', protected: false,
  complaint_received_at: '2026-11-28T10:00:00Z', report_1930_asked: true, report_1930_due_at: '2026-11-28T11:00:00Z',
  report_1930_at: '2026-11-28T10:40:00Z', report_1930_note: null, transferred_paise: 0, held_paise: 0, freezes: [], ...over,
})

test('the 1930 report is red once its golden hour has passed, amber before, and not asked when the complaint had no such step', () => {
  expect(needs(hold(), NOW)).toEqual([])
  expect(needs(hold({ report_1930_at: null }), NOW)).toEqual([{ kind: 'r1930', chip: 'c-crit' }])
  expect(needs(hold({ report_1930_at: null, report_1930_due_at: '2026-11-28T12:00:00Z' }), NOW)).toEqual([{ kind: 'r1930', chip: 'c-crit' }])   // at the minute
  expect(needs(hold({ report_1930_at: null, report_1930_due_at: '2026-11-28T12:01:00Z' }), NOW)).toEqual([{ kind: 'r1930', chip: 'c-warn' }])
  expect(needs(hold({ report_1930_at: null, report_1930_due_at: null }), NOW)).toEqual([{ kind: 'r1930', chip: 'c-warn' }])
  expect(needs(hold({ report_1930_at: null, report_1930_asked: false }), NOW)).toEqual([])
})

test('a freeze not reported to the Magistrate is red on its day (India time) and after, amber before; a late or incomplete reply is amber', () => {
  expect(needs(hold({ freezes: [freeze()] }), NOW)).toEqual([{ kind: 'report', chip: 'c-warn', noticeId: 'n1' }])
  expect(needs(hold({ freezes: [freeze({ report_due_on: '2026-11-28' })] }), NOW)).toEqual([{ kind: 'report', chip: 'c-crit', noticeId: 'n1' }])
  // 19:00 UTC on 28 Nov is already 29 Nov in India
  expect(needs(hold({ freezes: [freeze()] }), Date.parse('2026-11-28T19:00:00Z'))).toEqual([{ kind: 'report', chip: 'c-crit', noticeId: 'n1' }])
  const reported = { reported_on: '2026-11-26' }
  expect(needs(hold({ freezes: [freeze({ ...reported, reply_due_on: '2026-11-28' })] }), NOW)).toEqual([])        // due today: not late yet
  expect(needs(hold({ freezes: [freeze({ ...reported, reply_due_on: '2026-11-27' })] }), NOW)).toEqual([{ kind: 'reply', chip: 'c-warn', noticeId: 'n1' }])
  expect(needs(hold({ freezes: [freeze({ ...reported, reply_due_on: '2026-11-27', status: 'reply_incomplete' })] }), NOW)).toHaveLength(1)
  expect(needs(hold({ freezes: [freeze({ ...reported, reply_due_on: '2026-11-27', status: 'complete' })] }), NOW)).toEqual([])
  expect(needs(hold({ freezes: [freeze({ ...reported, reply_due_on: null })] }), NOW)).toEqual([])
  expect(needs(hold({ freezes: [freeze({ reply_due_on: '2026-11-01', released_on: '2026-11-27' })] }), NOW)).toEqual([])  // released: nothing waits
})

test('the worst colour of a case, and the cases red first, then amber, then the rest in the server order', () => {
  expect(worst([])).toBe('c-ok')
  expect(worst([{ kind: 'reply', chip: 'c-warn' }])).toBe('c-warn')
  expect(worst([{ kind: 'reply', chip: 'c-warn' }, { kind: 'r1930', chip: 'c-crit' }])).toBe('c-crit')
  const ok1 = hold({ fir_id: 'ok1' }), amber = hold({ fir_id: 'amber', freezes: [freeze()] }), ok2 = hold({ fir_id: 'ok2' })
  const red = hold({ fir_id: 'red', report_1930_at: null }), amber2 = hold({ fir_id: 'amber2', freezes: [freeze()] })
  expect(byUrgency([ok1, amber, ok2, red, amber2], NOW).map((x) => [x.row.fir_id, x.chip]))
    .toEqual([['red', 'c-crit'], ['amber', 'c-warn'], ['amber2', 'c-warn'], ['ok1', 'c-ok'], ['ok2', 'c-ok']])
})

test('minutes from the information to the 1930 report', () => {
  expect(minutesTo1930(hold())).toBe(40)
  expect(minutesTo1930(hold({ report_1930_at: '2026-11-28T10:00:29Z' }))).toBe(0)
  expect(minutesTo1930(hold({ report_1930_at: '2026-11-28T09:58:00Z' }))).toBe(0)    // a clock a little off never goes below zero
  expect(minutesTo1930(hold({ report_1930_at: null }))).toBeNull()
  expect(minutesTo1930(hold({ complaint_received_at: null }))).toBeNull()
})
