import type { Key } from './i18n'
import { useT } from './i18n'

/** One paper that goes with the final report (GET /firs/{id}/final-report and .../print, `enclosures`). */
export type Enclosure = { kind: string; ref: string | null; detail: string | null; on_date: string | null; state: 'ok' | 'wait' | 'missing'; note: string | null }

/** The sections two lines of the index cite: an FIR registered before 1 July 2024 (`law` 'crpc') stays under the CrPC. */
const CITE: Record<string, [bnss: string, crpc: string]> = {
  statement: ['BNSS 180', 'CrPC 161'], medical_report: ['BNSS 193(3)(i)(h)', 'CrPC 173(2)(i)(h)'],
}

/** The line of one paper in the index: what it is, of whom or which item (a label), and to or from whom when the server sends it. */
export function usePaperName() {
  const t = useT()
  return (e: Pick<Enclosure, 'kind' | 'ref' | 'detail'>, law?: string) => {
    const ref = e.kind === 'notice' ? t.code('notice.kind', e.ref ?? '') : e.ref
    const key = ref || e.kind === 'statement' ? `encl.row.${e.kind}` : `encl.row.${e.kind}.plain`   // a person may have no label
    return t(key as Key, { ref: ref ?? '', cite: CITE[e.kind]?.[law === 'crpc' ? 1 : 0] ?? '' }) + (e.detail ? `: ${e.detail}` : '')
  }
}
