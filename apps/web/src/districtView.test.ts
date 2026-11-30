import { expect, test } from 'vitest'
import { byRisk, caseChip, stationChip, WEEK, type AtRisk, type Station } from './districtView'

// Fictional data only.
const station = (over: Partial<Station> = {}): Station => ({
  station_id: 's1', station: 'Fictional A PS', open_cases: 4, overdue: 0, due_7: 0, due_later: 0, without_io: 0, cases_with_gaps: 0, open_gaps: 0, ...over,
})
const risk = (days_left: number, open_gaps = 0): AtRisk => ({
  fir_id: 'f1', fir_no: 1, fir_year: 2026, station: 'Fictional A PS', kind: 'notice_reply', due_on: '2026-12-01', days_left, open_gaps,
})

test.each([
  ['past its deadline', risk(-1), 'c-crit'],
  ['due today, no gap', risk(0), 'c-warn'],
  ['due in a week, no gap', risk(WEEK), 'c-warn'],
  ['due in a week with a gap open', risk(WEEK, 1), 'c-crit'],
  ['due after the week with gaps open', risk(WEEK + 1, 5), 'c-info'],
] as const)('a case %s', (_, c, colour) => expect(caseChip(c)).toBe(colour))

test('a station is red with a case past its deadline, amber with one due this week, blue otherwise', () => {
  expect(stationChip(station({ overdue: 1, due_7: 3 }))).toBe('c-crit')
  expect(stationChip(station({ due_7: 1 }))).toBe('c-warn')
  expect(stationChip(station({ due_later: 9, without_io: 2, open_gaps: 4 }))).toBe('c-info')
})

test('stations in the order to look at them: overdue, then this week, then later, then by name; the list given is not changed', () => {
  const rows = [station({ station: 'E' }), station({ station: 'D', due_later: 1 }), station({ station: 'C', due_7: 1 }), station({ station: 'B', overdue: 1 }),
    station({ station: 'A', overdue: 1, due_7: 2 }), station({ station: 'F', overdue: 2 }), station({ station: 'AA' })]
  expect(byRisk(rows).map((s) => s.station)).toEqual(['F', 'A', 'B', 'C', 'D', 'AA', 'E'])
  expect(rows[0].station).toBe('E')
})
