// The court calendar's rules (plan section 10, screen 5), kept apart from the screen so they are tested on their own.
// Everything comes from the case records and the duty roster (GET /api/court-calendar); nothing here judges a person
// or a case, and who attends court is for people to decide.

export type Duty = { kind: 'duty' | 'weekly_off' | 'leave'; shift: string | null; post: string | null }
export type Hearing = {
  event_id: string; on_date: string; days_away: number; kind: string; court: string | null; case_no: string | null
  fir_id: string; fir_no: number; fir_year: number; station: string
  io_id: string | null; io_name: string | null; io_rank: string | null
  summons_open: number; summons_total: number; duties: Duty[]; roster_used: boolean
}
export type Calendar = { days: number; hearings: Hearing[] }

/** Days ahead within which a clash or nothing rostered is pointed out (the roster's own rule, decision 45). */
export const WEEK = 7
/** Days ahead within which a witness not yet served makes the date red. */
export const SUMMONS_RED_DAYS = 3

// court: the IO has court duty that day; off: weekly off or leave; elsewhere: on another duty only;
// none: nothing rostered that day at a station that writes its roster (within a week only); unknown: no roster to compare
export type Roster = 'court' | 'off' | 'elsewhere' | 'none' | 'unknown'

/** What the IO's roster of that day says about the court date (a court duty clears everything, as on the roster screen). */
export function roster(h: Hearing): Roster {
  if (h.duties.some((d) => d.kind === 'duty' && d.post === 'court')) return 'court'
  if (h.duties.some((d) => d.kind !== 'duty')) return 'off'
  if (h.duties.length > 0) return 'elsewhere'
  return h.roster_used && h.days_away < WEEK ? 'none' : 'unknown'
}

/**
 * Red: within a week the IO is off, on leave or on another duty; or within 3 days a witness is not yet served.
 * Amber: a clash further ahead, nothing rostered within the week, or a witness not yet served within the week.
 * Blue otherwise. The colour always comes with words on the screen.
 */
export function chip(h: Hearing): 'c-crit' | 'c-warn' | 'c-info' {
  const r = roster(h), clash = r === 'off' || r === 'elsewhere', open = h.summons_open > 0
  if ((clash && h.days_away <= WEEK) || (open && h.days_away <= SUMMONS_RED_DAYS)) return 'c-crit'
  if (clash || r === 'none' || (open && h.days_away <= WEEK)) return 'c-warn'
  return 'c-info'
}

export type Day = { date: string; days_away: number; rows: Hearing[]; red: number }

/** The hearings day by day, in the server's order (the date, then the FIR). */
export function byDay(rows: Hearing[]): Day[] {
  const days: Day[] = []
  for (const h of rows) {
    let d = days[days.length - 1]
    if (!d || d.date !== h.on_date) days.push(d = { date: h.on_date, days_away: h.days_away, rows: [], red: 0 })
    d.rows.push(h)
    if (chip(h) === 'c-crit') d.red++
  }
  return days
}
