// Plain helpers for the record forms (kept apart so Forms.tsx exports only components).

/** National acts the core app accepts in fir_section (V1 schema); a state module adds its own laws (GET /api/me `acts`, V57). */
export const ACTS = ['BNS', 'IPC', 'IT Act', 'NDPS Act', 'POCSO Act', 'Arms Act', 'SC/ST Act', 'Other'] as const

/**
 * "BNS 318(4), IT Act 66D" -> [{act:'BNS',section:'318(4)'}, {act:'IT Act',section:'66D'}].
 * Separated by commas or semicolons; the act must be one of `acts` (any letter case): the national ACTS, or those the
 * server gives for the officer's state. Throws with the bad part.
 */
export function parseSections(text: string, acts: readonly string[] = ACTS): { act: string; section: string }[] {
  return text.split(/[,;]/).map((s) => s.trim()).filter(Boolean).map((part) => {
    const act = [...acts].sort((a, b) => b.length - a.length).find((a) => part.toLowerCase().startsWith(a.toLowerCase() + ' '))
    const section = act ? part.slice(act.length).trim().replace(/^(section|sec\.?|s\.)\s*/i, '') : ''
    if (!act || !/^[0-9][0-9A-Za-z()/.-]*$/.test(section)) throw new Error(`Not understood: "${part}". Write it like "BNS 318(4)" or "IT Act 66D".`)
    return { act, section }
  })
}

/** A date and time typed in the browser's date-time field, read as India time. */
export function istIso(local: string): string {
  if (!/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}$/.test(local)) throw new Error('Give the date and time.')
  return `${local}:00+05:30`
}

/** Today's date in India (yyyy-mm-dd), whatever the computer's clock zone is: from 00:00 to 05:30 IST the UTC date is still yesterday. */
export const istToday = (now: number = Date.now()) => new Date(now + 330 * 60_000).toISOString().slice(0, 10)

/** A server time as India's day and minute, "2026-10-04 02:00" (the server writes times in UTC). */
export const istMinute = (iso: string) => new Date(Date.parse(iso) + 330 * 60_000).toISOString().slice(0, 16).replace('T', ' ')

/** Dates and times are shown in India time whatever the computer's clock zone is. */
export const fmt = (iso: string) => new Date(iso).toLocaleString('en-IN', { dateStyle: 'medium', timeStyle: 'short', timeZone: 'Asia/Kolkata' }) + ' IST'

/** A form field's trimmed text, or null when empty. */
export const text = (f: FormData, k: string) => String(f.get(k) ?? '').trim() || null

/** Money from the server in paise, shown in rupees with Indian digit grouping: 22400050 -> "Rs 2,24,000.50". */
export const rupees = (paise: number) => 'Rs ' + (paise / 100).toLocaleString('en-IN', { minimumFractionDigits: paise % 100 === 0 ? 0 : 2, maximumFractionDigits: 2 })

/** A recording's length typed as minutes:seconds (3:41) in seconds, or null when it is not written that way. */
export function lengthSeconds(text: string): number | null {
  const m = /^(\d{1,4}):([0-5]\d)$/.exec(text.trim())
  return m ? Number(m[1]) * 60 + Number(m[2]) : null
}
