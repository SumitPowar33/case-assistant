// The custody clock's rules (plan section 10, screen 2), kept apart from the screen so they are tested on their own.
// The times come from the case records (GET /api/custody); nothing here judges a person.

export type CustodyRow = {
  arrest_id: string; fir_id: string; fir_no: number; fir_year: number; station: string; person_label: string | null
  arrested_at: string; produce_by: string; first_remand_on: string | null; remand_after_24_hours: boolean
  chargesheet_last_day: string | null; days_left: number | null; chargesheet_filed_on: string | null; from_old_records: boolean
}

// produce: BNSS 58, 24 hours to the Magistrate; limit: BNSS 187(3), 60 or 90 days from the first remand;
// chargesheet: filed, the limit no longer runs; old: an arrest loaded from old records without a remand (not tracked)
export type Stage = 'produce' | 'limit' | 'chargesheet' | 'old'
// left: minutes to the production time (produce), days to the last day (limit), 0 otherwise
export type Clock = { stage: Stage; chip: 'c-crit' | 'c-warn' | 'c-info' | 'c-neu'; left: number; rank: number }

/** Where an accused in custody stands now, and how urgent it is (the colour always comes with a word on the screen). */
export function custodyClock(r: CustodyRow, now: number): Clock {
  if (r.chargesheet_filed_on) return { stage: 'chargesheet', chip: 'c-neu', left: 0, rank: Number.MAX_SAFE_INTEGER }
  if (!r.first_remand_on) {
    if (r.from_old_records) return { stage: 'old', chip: 'c-neu', left: 0, rank: Number.MAX_SAFE_INTEGER - 1 }
    const minutesLeft = Math.floor((Date.parse(r.produce_by) - now) / 60_000)
    // red from 6 hours before the 24 hours run out (a journey and a court's hours take time), amber from 12
    const chip = minutesLeft <= 6 * 60 ? 'c-crit' : minutesLeft <= 12 * 60 ? 'c-warn' : 'c-info'
    return { stage: 'produce', chip, left: minutesLeft, rank: minutesLeft }
  }
  const daysLeft = r.days_left ?? 0
  // the Dashboard's deadline colours: red within 3 days, amber within 7
  const chip = daysLeft <= 3 ? 'c-crit' : daysLeft <= 7 ? 'c-warn' : 'c-info'
  return { stage: 'limit', chip, left: daysLeft, rank: daysLeft * 24 * 60 }
}

/** The rows, most urgent first (the oldest arrest first when equal). */
export function byUrgency(rows: CustodyRow[], now: number): { row: CustodyRow; clock: Clock }[] {
  return rows.map((row) => ({ row, clock: custodyClock(row, now) }))
    .sort((a, b) => a.clock.rank - b.clock.rank || Date.parse(a.row.arrested_at) - Date.parse(b.row.arrested_at))
}

/** Whole hours since the arrest (never below zero, for a clock a few seconds fast). */
export const hoursHeld = (r: CustodyRow, now: number) => Math.max(0, Math.floor((now - Date.parse(r.arrested_at)) / 3_600_000))
