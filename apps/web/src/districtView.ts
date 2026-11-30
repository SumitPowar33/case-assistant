// The district view's rules (plan section 10, screen 7), kept apart from the screen so they are tested on their own.
// Everything comes from the case records (GET /api/district); the colours say what to look at first and rate no one.

export type Station = {
  station_id: string; station: string; open_cases: number; overdue: number; due_7: number; due_later: number; without_io: number
  cases_with_gaps: number; open_gaps: number
}
export type AtRisk = { fir_id: string; fir_no: number; fir_year: number; station: string; kind: string; due_on: string; days_left: number; open_gaps: number }
export type District = { window_days: number; stations: Station[]; cases: AtRisk[]; truncated: boolean }

/** Days ahead within which a deadline is shown as coming soon. */
export const WEEK = 7

/** Red: a case of the station is past a deadline; amber: one is due within the week. */
export const stationChip = (s: Station): 'c-crit' | 'c-warn' | 'c-info' => (s.overdue > 0 ? 'c-crit' : s.due_7 > 0 ? 'c-warn' : 'c-info')

/** Red: past its deadline, or due within the week with a readiness gap still open; amber: due within the week. */
export function caseChip(c: AtRisk): 'c-crit' | 'c-warn' | 'c-info' {
  if (c.days_left < 0 || (c.days_left <= WEEK && c.open_gaps > 0)) return 'c-crit'
  return c.days_left <= WEEK ? 'c-warn' : 'c-info'
}

/** The stations to look at first: most cases past a deadline, then most due this week, then later; equal ones by name. */
export const byRisk = (rows: Station[]) =>
  [...rows].sort((a, b) => b.overdue - a.overdue || b.due_7 - a.due_7 || b.due_later - a.due_later || a.station.localeCompare(b.station))
