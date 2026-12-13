import AiBrief from './AiBrief'
import { get } from './api'
import { useT } from './i18n'
import { BRIEF_PROMPT_VERSION, briefFacts, briefPrompt, type CaseRow, type Gap } from './supervisorBrief'

/**
 * AI briefing on one case of the Supervisor review (AI feature A9, gateway feature supervisor_brief). Only what the table
 * and the readiness check already state goes to the gateway, as numbered facts without any name or text of the file, so
 * it is offered on every case of the supervisor's reach. Each sentence shows the facts it rests on; the supervisor says
 * whether it was useful (logged in the gateway). Nothing is saved in the core, and the table stays the record.
 */
export default function SupervisorBrief({ row, ioLeft }: { row: CaseRow & { id: string }; ioLeft: boolean }) {
  const t = useT()
  return <AiBrief caseRef={row.id} caseTitle={t('fir.title', { no: row.fir_no, year: row.fir_year })} spec={{
    feature: 'supervisor_brief', promptVersion: BRIEF_PROMPT_VERSION, reader: 'supervisor',
    keys: { title: 'sb.title', ask: 'sb.ask', sends: 'sb.sends', notShown: 'sb.notShown' },
    facts: async () => briefFacts(row, (await get<{ gaps: Gap[] }>(`/firs/${row.id}/readiness`)).gaps, ioLeft),
    prompt: briefPrompt,
  }} />
}
