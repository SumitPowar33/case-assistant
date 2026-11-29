// The notice reply tracker's rules (plan section 10, screen 4), kept apart from the screen so they are tested on their own.
// Everything comes from the case records (GET /api/notice-replies); nothing here judges a person or a case.

export type LateNotice = {
  notice_id: string; fir_id: string; fir_no: number; fir_year: number; station: string
  kind: string; addressee: string; status: 'sent' | 'reply_incomplete'
  issued_at: string; reply_due_on: string; days_late: number
  replies: number; last_reply_at: string | null; items_asked: number; items_missing: number
  follow_up_id: string | null; follow_up_status: 'draft' | 'sent' | 'reply_incomplete' | 'complete' | null; follow_up_sent_at: string | null
}

/** Days past the reply date from which a notice nobody has followed up is red. */
export const RED_AFTER_DAYS = 7

/** Red: a week or more past its reply date with no follow-up sent; amber: late, or followed up and still waiting. */
export function chip(n: LateNotice): 'c-crit' | 'c-warn' {
  const chased = n.follow_up_id !== null && n.follow_up_status !== 'draft'
  return n.days_late >= RED_AFTER_DAYS && !chased ? 'c-crit' : 'c-warn'
}

/** The addressee as a grouping key: the same bank written with other capitals or spaces is the same group. */
export const addresseeKey = (a: string) => a.trim().replace(/\s+/g, ' ').toLowerCase()

export type Group = { key: string; addressee: string; rows: LateNotice[]; red: number; oldest: number }

/**
 * The late notices by the bank or telecom company they went to: groups with a red notice first, then the one waiting
 * longest; inside a group the server's order (the earliest reply date first). The first spelling of the addressee names it.
 */
export function byAddressee(rows: LateNotice[]): Group[] {
  const groups = new Map<string, Group>()
  for (const r of rows) {
    const key = addresseeKey(r.addressee)
    const g = groups.get(key) ?? { key, addressee: r.addressee.trim(), rows: [], red: 0, oldest: 0 }
    g.rows.push(r)
    if (chip(r) === 'c-crit') g.red++
    g.oldest = Math.max(g.oldest, r.days_late)
    groups.set(key, g)
  }
  return [...groups.values()].sort((a, b) => Number(b.red > 0) - Number(a.red > 0) || b.oldest - a.oldest || a.key.localeCompare(b.key))
}
