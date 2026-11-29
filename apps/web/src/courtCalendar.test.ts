import { expect, test } from 'vitest'
import { SUMMONS_RED_DAYS, WEEK, byDay, chip, roster, type Hearing } from './courtCalendar'

// Fictional data only.
const h = (over: Partial<Hearing> = {}): Hearing => ({
  event_id: 'e1', on_date: '2026-12-02', days_away: 2, kind: 'prosecution_evidence', court: 'Fictional Sessions Court', case_no: 'SC 12/2026',
  fir_id: 'f1', fir_no: 1, fir_year: 2026, station: 'Fictional North PS', io_id: 'u1', io_name: 'SI Fictional', io_rank: 'SI',
  summons_open: 0, summons_total: 0, duties: [], roster_used: false, ...over,
})
const court = { kind: 'duty', shift: 'morning', post: 'court' } as const
const patrol = { kind: 'duty', shift: 'evening', post: 'patrol' } as const
const off = { kind: 'weekly_off', shift: null, post: null } as const
const leave = { kind: 'leave', shift: null, post: null } as const

test('the roster of the day: a court duty clears everything, then off or leave, then another duty', () => {
  expect(roster(h({ duties: [off, court] }))).toBe('court')
  expect(roster(h({ duties: [patrol, court] }))).toBe('court')
  expect(roster(h({ duties: [off] }))).toBe('off')
  expect(roster(h({ duties: [leave, patrol] }))).toBe('off')
  expect(roster(h({ duties: [patrol] }))).toBe('elsewhere')
  expect(roster(h({ duties: [{ kind: 'duty', shift: 'night', post: null }] }))).toBe('elsewhere')
})

test('nothing rostered is pointed out only within a week and only where the station writes its roster', () => {
  expect(WEEK).toBe(7)
  expect(roster(h({ roster_used: true, days_away: 6 }))).toBe('none')
  expect(roster(h({ roster_used: true, days_away: 7 }))).toBe('unknown')
  expect(roster(h({ roster_used: false, days_away: 0 }))).toBe('unknown')
})

test('red: a clash within a week or a witness not served within 3 days; amber further out; blue otherwise', () => {
  expect(SUMMONS_RED_DAYS).toBe(3)
  expect(chip(h({ duties: [off], days_away: 7 }))).toBe('c-crit')
  expect(chip(h({ duties: [patrol], days_away: 0 }))).toBe('c-crit')
  expect(chip(h({ duties: [off], days_away: 8 }))).toBe('c-warn')
  expect(chip(h({ duties: [court], days_away: 1, summons_open: 1, summons_total: 2 }))).toBe('c-crit')
  expect(chip(h({ summons_open: 1, days_away: 3 }))).toBe('c-crit')
  expect(chip(h({ summons_open: 1, days_away: 4 }))).toBe('c-warn')
  expect(chip(h({ summons_open: 1, days_away: 7 }))).toBe('c-warn')
  expect(chip(h({ summons_open: 1, days_away: 8 }))).toBe('c-info')
  expect(chip(h({ roster_used: true, days_away: 5 }))).toBe('c-warn')
  expect(chip(h({ duties: [court], days_away: 1, summons_total: 2 }))).toBe('c-info')
  expect(chip(h({ days_away: 1 }))).toBe('c-info')
})

test('the hearings day by day in the server order, with the red ones counted', () => {
  const days = byDay([
    h({ event_id: 'a', on_date: '2026-11-30', days_away: 0, duties: [off] }),
    h({ event_id: 'b', on_date: '2026-11-30', days_away: 0 }),
    h({ event_id: 'c', on_date: '2026-12-10', days_away: 10, summons_open: 2 }),
  ])
  expect(days.map((d) => [d.date, d.days_away, d.rows.map((r) => r.event_id), d.red])).toEqual([
    ['2026-11-30', 0, ['a', 'b'], 1], ['2026-12-10', 10, ['c'], 0]])
  expect(byDay([])).toEqual([])
})
