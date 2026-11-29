import { expect, test } from 'vitest'
import { RED_AFTER_DAYS, addresseeKey, byAddressee, chip, type LateNotice } from './noticeTracker'

// Fictional data only.
const late = (over: Partial<LateNotice> = {}): LateNotice => ({
  notice_id: 'n1', fir_id: 'f1', fir_no: 1, fir_year: 2026, station: 'Fictional PS', kind: 'BNSS_94',
  addressee: 'Nodal Officer, Fictional Bank', status: 'sent', issued_at: '2026-11-10T05:00:00Z', reply_due_on: '2026-11-20', days_late: 3,
  replies: 0, last_reply_at: null, items_asked: 2, items_missing: 2, follow_up_id: null, follow_up_status: null, follow_up_sent_at: null, ...over,
})

test('a notice is red from a week past its reply date until a follow-up is sent; a draft follow-up does not count', () => {
  expect(RED_AFTER_DAYS).toBe(7)
  expect(chip(late({ days_late: 6 }))).toBe('c-warn')
  expect(chip(late({ days_late: 7 }))).toBe('c-crit')
  expect(chip(late({ days_late: 30, follow_up_id: 'n9', follow_up_status: 'draft' }))).toBe('c-crit')
  expect(chip(late({ days_late: 30, follow_up_id: 'n9', follow_up_status: 'sent', follow_up_sent_at: '2026-11-25T05:00:00Z' }))).toBe('c-warn')
  expect(chip(late({ days_late: 30, follow_up_id: 'n9', follow_up_status: 'complete' }))).toBe('c-warn')
})

test('the same addressee written with other capitals or spaces is one group', () => {
  expect(addresseeKey('  Nodal Officer,   Fictional BANK ')).toBe('nodal officer, fictional bank')
})

test('groups with a red notice come first, then the one waiting longest, then by name; rows keep the server order', () => {
  const rows = [
    late({ notice_id: 'a', addressee: 'Nodal Officer, Fictional Telecom', days_late: 5 }),
    late({ notice_id: 'b', addressee: ' nodal officer,  fictional bank', days_late: 2 }),
    late({ notice_id: 'c', addressee: 'Fictional Office', days_late: 6 }),
    late({ notice_id: 'd', addressee: 'Nodal Officer, Fictional Bank', days_late: 9 }),
    late({ notice_id: 'e', addressee: 'Another Fictional Office', days_late: 6 }),
  ]
  const g = byAddressee(rows)
  expect(g.map((x) => x.addressee)).toEqual(['nodal officer,  fictional bank', 'Another Fictional Office', 'Fictional Office', 'Nodal Officer, Fictional Telecom'])
  expect(g[0].rows.map((r) => r.notice_id)).toEqual(['b', 'd'])
  expect(g[0].red).toBe(1)
  expect(g[0].oldest).toBe(9)
  expect(g[3].red).toBe(0)
  expect(byAddressee([])).toEqual([])
})
