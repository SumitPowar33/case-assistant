// The money hold tracker's rules (plan section 10, screen 3), kept apart from the screen so they are tested on their own.
// Everything comes from the case records (GET /api/money-holds); nothing here judges a person or a case.
import { istToday } from './formats'

export type Freeze = {
  notice_id: string; addressee: string; accounts: number; status: 'sent' | 'reply_incomplete' | 'complete'
  issued_at: string; reply_due_on: string | null; last_reply_at: string | null
  report_due_on: string; reported_on: string | null; released_on: string | null; held_paise: number
}
export type HoldCase = {
  fir_id: string; fir_no: number; fir_year: number; station: string; protected: boolean
  complaint_received_at: string | null; report_1930_asked: boolean; report_1930_due_at: string | null
  report_1930_at: string | null; report_1930_note: string | null
  transferred_paise: number; held_paise: number; freezes: Freeze[]
}

// What needs the officer, each with its colour (always shown with a word on the screen):
// r1930: the 1930/NCRP report not recorded (red once its golden hour has passed); report: a freeze not yet reported to the
// Magistrate (BNSS 106(3); red on or after its day); reply: the bank's reply not in or incomplete past its day (amber).
export type Need = { kind: 'r1930' | 'report' | 'reply'; chip: 'c-crit' | 'c-warn'; noticeId?: string }

export function needs(c: HoldCase, now: number): Need[] {
  const today = istToday(now)
  const out: Need[] = []
  if (c.report_1930_asked && !c.report_1930_at)
    out.push({ kind: 'r1930', chip: c.report_1930_due_at && Date.parse(c.report_1930_due_at) <= now ? 'c-crit' : 'c-warn' })
  for (const f of c.freezes) {
    if (f.released_on) continue
    if (!f.reported_on) out.push({ kind: 'report', chip: f.report_due_on <= today ? 'c-crit' : 'c-warn', noticeId: f.notice_id })
    if (f.status !== 'complete' && f.reply_due_on && f.reply_due_on < today) out.push({ kind: 'reply', chip: 'c-warn', noticeId: f.notice_id })
  }
  return out
}

/** The worst colour of a case: red, amber, or nothing waiting. */
export function worst(n: Need[]): 'c-crit' | 'c-warn' | 'c-ok' {
  return n.some((x) => x.chip === 'c-crit') ? 'c-crit' : n.length ? 'c-warn' : 'c-ok'
}

const RANK = { 'c-crit': 0, 'c-warn': 1, 'c-ok': 2 }

/** The cases, those with something red first, then amber, then the rest (the server's order, oldest FIR first, when equal). */
export function byUrgency(rows: HoldCase[], now: number): { row: HoldCase; needs: Need[]; chip: 'c-crit' | 'c-warn' | 'c-ok' }[] {
  return rows.map((row, i) => { const n = needs(row, now); return { row, needs: n, chip: worst(n), i } })
    .sort((a, b) => RANK[a.chip] - RANK[b.chip] || a.i - b.i)
    .map(({ row, needs, chip }) => ({ row, needs, chip }))
}

/** Minutes from the information to the 1930 report (never below zero), or null when either time is missing. */
export function minutesTo1930(c: HoldCase): number | null {
  if (!c.report_1930_at || !c.complaint_received_at) return null
  return Math.max(0, Math.round((Date.parse(c.report_1930_at) - Date.parse(c.complaint_received_at)) / 60_000))
}
