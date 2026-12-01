import { expect, test } from 'vitest'
import { byUrgency, chip, COURT_AMBER_DAYS, LAB_AMBER_DAYS, LAB_RED_DAYS, REPORT_RED_DAYS, reasons, type Out } from './propertyMovement'

// Fictional data only.
const item = (over: Partial<Out> = {}): Out => ({
  id: 'i1', label: 'E-01', fir_id: 'f1', fir_no: 1, fir_year: 2026, station: 'Fictional North PS', sent_to: 'lab', out_since: '2026-11-25T06:30:00Z', days_out: 5,
  moved_at: '2026-11-25T06:30:00Z', place: 'lab', seal_broken: false, report_on: null, report_days: null, withheld: false,
  description: 'Fictional thing', received_by: 'Fictional clerk', location: 'Fictional lab', purpose: 'Fictional test', ...over,
})
const court = (days_out: number) => item({ sent_to: 'court', place: 'court', days_out })

test('the limits are the ones the screen text states', () => {
  expect([LAB_AMBER_DAYS, LAB_RED_DAYS, REPORT_RED_DAYS, COURT_AMBER_DAYS]).toEqual([15, 30, 7, 7])
})

test.each([
  ['a few days at a lab', item(), 'c-info', []],
  ['15 days at a lab', item({ days_out: 15 }), 'c-info', []],
  ['16 days at a lab', item({ days_out: 16 }), 'c-warn', [{ key: 'lab', days: 16, red: false }]],
  ['30 days at a lab', item({ days_out: 30 }), 'c-warn', [{ key: 'lab', days: 30, red: false }]],
  ['31 days at a lab', item({ days_out: 31 }), 'c-crit', [{ key: 'lab', days: 31, red: true }]],
  ['a report in today', item({ report_on: '2026-11-30', report_days: 0 }), 'c-warn', [{ key: 'report', days: 0, red: false }]],
  ['a report 6 days old', item({ report_days: 6 }), 'c-warn', [{ key: 'report', days: 6, red: false }]],
  ['a report 7 days old', item({ report_days: 7 }), 'c-crit', [{ key: 'report', days: 7, red: true }]],
  ['long at a lab but the report just came', item({ days_out: 90, report_days: 1 }), 'c-warn', [{ key: 'report', days: 1, red: false }]],
  ['7 days in court', court(7), 'c-info', []],
  ['8 days in court', court(8), 'c-warn', [{ key: 'court', days: 8, red: false }]],
  ['a year in court is never red for that alone', court(365), 'c-warn', [{ key: 'court', days: 365, red: false }]],
  ['a broken seal', item({ seal_broken: true }), 'c-crit', [{ key: 'seal', days: 0, red: true }]],
  ['a broken seal comes first', item({ seal_broken: true, days_out: 20 }), 'c-crit', [{ key: 'seal', days: 0, red: true }, { key: 'lab', days: 20, red: false }]],
] as const)('%s', (_, row, colour, found) => {
  expect(chip(row)).toBe(colour)
  expect(reasons(row)).toEqual(found)
})

test('red first, then amber, then the rest, each in the order sent; the list given is not changed', () => {
  const rows = [item({ id: 'blue' }), item({ id: 'amber1', days_out: 20 }), item({ id: 'red1', days_out: 40 }), item({ id: 'amber2', days_out: 18 }),
    item({ id: 'red2', seal_broken: true })]
  expect(byUrgency(rows).map((r) => r.id)).toEqual(['red1', 'red2', 'amber1', 'amber2', 'blue'])
  expect(rows[0].id).toBe('blue')
})
