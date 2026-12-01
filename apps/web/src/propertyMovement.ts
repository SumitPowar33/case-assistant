// The rules of "Property out of the malkhana" (plan section 10, screen 6), kept apart from the screen so they are tested
// on their own. Everything comes from the custody log and the lab requests (GET /api/property/out); nothing here judges
// a person or a case, and the colour only says which item to ask about first.

export type Out = {
  id: string; label: string; fir_id: string; fir_no: number; fir_year: number; station: string
  sent_to: 'lab' | 'court'; out_since: string; days_out: number; moved_at: string; place: string | null; seal_broken: boolean
  report_on: string | null; report_days: number | null; withheld: boolean
  description: string | null; received_by: string | null; location: string | null; purpose: string | null
}
export type Movement = { items: Out[]; truncated: boolean }

/** At a lab with no report written down: amber after 15 days, red after 30 (the lab requests' reminder time). */
export const LAB_AMBER_DAYS = 15
export const LAB_RED_DAYS = 30
/** Days after its report came in from which an item still not back is red. */
export const REPORT_RED_DAYS = 7
/** Days in court after which the item is amber: a court may rightly keep it, so it is never red for that alone. */
export const COURT_AMBER_DAYS = 7

export type Reason = { key: 'seal' | 'report' | 'lab' | 'court'; days: number; red: boolean }

/** What to point out about an item, the seal first. A report that came in replaces the count of days at the lab. */
export function reasons(i: Out): Reason[] {
  const out: Reason[] = []
  if (i.seal_broken) out.push({ key: 'seal', days: 0, red: true })
  if (i.report_days !== null) out.push({ key: 'report', days: i.report_days, red: i.report_days >= REPORT_RED_DAYS })
  else if (i.sent_to === 'lab' && i.days_out > LAB_AMBER_DAYS) out.push({ key: 'lab', days: i.days_out, red: i.days_out > LAB_RED_DAYS })
  if (i.sent_to === 'court' && i.days_out > COURT_AMBER_DAYS) out.push({ key: 'court', days: i.days_out, red: false })
  return out
}

export function chip(i: Out): 'c-crit' | 'c-warn' | 'c-info' {
  const found = reasons(i)
  return found.some((r) => r.red) ? 'c-crit' : found.length > 0 ? 'c-warn' : 'c-info'
}

const RANK = { 'c-crit': 0, 'c-warn': 1, 'c-info': 2 }

/** Red first, then amber, then the rest; inside a colour the server's order (the longest out first). */
export const byUrgency = (rows: Out[]) => [...rows].sort((a, b) => RANK[chip(a)] - RANK[chip(b)])
