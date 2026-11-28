import { expect, test } from 'vitest'
import { byUrgency, custodyClock, hoursHeld, type CustodyRow } from './custodyClock'

// Fictional data only.
const NOW = Date.parse('2026-11-28T12:00:00Z')
const at = (hoursAgo: number) => new Date(NOW - hoursAgo * 3_600_000).toISOString()
const row = (over: Partial<CustodyRow> = {}): CustodyRow => ({
  arrest_id: 'a1', fir_id: 'f1', fir_no: 7, fir_year: 2026, station: 'Fictional PS', person_label: 'A1',
  arrested_at: at(10), produce_by: at(10 - 24), first_remand_on: null, remand_after_24_hours: false,
  chargesheet_last_day: null, days_left: null, chargesheet_filed_on: null, from_old_records: false, ...over,
})
const produce = (hoursAgo: number) => row({ arrested_at: at(hoursAgo), produce_by: at(hoursAgo - 24) })

test('before a first remand the clock counts down the 24 hours of BNSS 58, red from 6 hours left, amber from 12', () => {
  expect(custodyClock(produce(10), NOW)).toEqual({ stage: 'produce', chip: 'c-info', left: 14 * 60, rank: 14 * 60 })
  expect(custodyClock(produce(12), NOW).chip).toBe('c-warn')          // exactly 12 hours left
  expect(custodyClock(produce(11.9), NOW).chip).toBe('c-info')
  expect(custodyClock(produce(18), NOW).chip).toBe('c-crit')          // exactly 6 hours left
  expect(custodyClock(produce(17.9), NOW).chip).toBe('c-warn')
  expect(custodyClock(produce(30), NOW)).toMatchObject({ chip: 'c-crit', left: -6 * 60 })   // past the 24 hours
})

test('after the first remand it counts the days to the BNSS 187(3) last day with the Dashboard colours', () => {
  const limit = (days: number) => custodyClock(row({ first_remand_on: '2026-11-20', chargesheet_last_day: '2027-01-18', days_left: days }), NOW)
  expect(limit(40)).toEqual({ stage: 'limit', chip: 'c-info', left: 40, rank: 40 * 1440 })
  expect(limit(8).chip).toBe('c-info')
  expect(limit(7).chip).toBe('c-warn')
  expect(limit(4).chip).toBe('c-warn')
  expect(limit(3).chip).toBe('c-crit')
  expect(limit(-2)).toMatchObject({ chip: 'c-crit', left: -2 })
  expect(custodyClock(row({ first_remand_on: '2026-11-20', days_left: null }), NOW)).toMatchObject({ stage: 'limit', left: 0, chip: 'c-crit' })
})

test('a chargesheet filed ends the limit, and an old record without a remand is not tracked; both go last', () => {
  expect(custodyClock(row({ chargesheet_filed_on: '2026-11-27', first_remand_on: '2026-11-01', days_left: -5 }), NOW))
    .toEqual({ stage: 'chargesheet', chip: 'c-neu', left: 0, rank: Number.MAX_SAFE_INTEGER })
  expect(custodyClock(row({ from_old_records: true }), NOW)).toMatchObject({ stage: 'old', chip: 'c-neu' })
  // an old record with a remand counts its limit like any other
  expect(custodyClock(row({ from_old_records: true, first_remand_on: '2026-11-01', days_left: 2 }), NOW)).toMatchObject({ stage: 'limit', chip: 'c-crit' })
})

test('the rows go most urgent first, the oldest arrest first when equal', () => {
  const rows = [
    row({ arrest_id: 'cs', chargesheet_filed_on: '2026-11-27' }),
    row({ arrest_id: 'old', from_old_records: true }),
    row({ arrest_id: 'limit', first_remand_on: '2026-11-20', days_left: 1 }),
    row({ arrest_id: 'fresh', ...{ arrested_at: at(2), produce_by: at(-22) } }),
    row({ arrest_id: 'late', ...{ arrested_at: at(23), produce_by: at(-1) } }),
    row({ arrest_id: 'cs-older', chargesheet_filed_on: '2026-11-27', arrested_at: at(400) }),
  ]
  expect(byUrgency(rows, NOW).map((r) => r.row.arrest_id)).toEqual(['late', 'fresh', 'limit', 'old', 'cs-older', 'cs'])
})

test('hours held are whole hours since the arrest, never below zero', () => {
  expect(hoursHeld(produce(10.9), NOW)).toBe(10)
  expect(hoursHeld(row({ arrested_at: new Date(NOW + 30_000).toISOString() }), NOW)).toBe(0)
})
