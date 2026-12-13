import { useContext, useState } from 'react'
import { ai } from './api'
import { ScreenLangContext, useT, type Key } from './i18n'
import { LANGUAGE_NAMES } from './statementTranslate'
import { readBrief, type Brief, type Fact } from './supervisorBrief'

type Request = { request_id: string; draft: string; provider: string; model: string }
type Asked = { request: Request; read: Brief; logged?: 'accepted' | 'rejected' }

export type BriefSpec = {
  feature: 'supervisor_brief' | 'prosecutor_brief'
  promptVersion: string
  /** who reads the briefing, in the logged note ("the supervisor found the briefing useful") */
  reader: string
  /** the texts of this briefing; the rest (language, panel, refusals, answers) are the shared `sb.*` texts */
  keys: { title: Key; ask: Key; sends: Key; notShown: Key; footnote?: Key }
  /** the numbered facts, read when the officer asks: nothing of the case is read before */
  facts: () => Promise<Fact[]>
  prompt: (facts: Fact[], language: string) => string
  /** a further test of a sentence that is an opinion of this feature's kind (counted, not shown) */
  opinion?: (sentence: string) => boolean
}

/**
 * An AI briefing on one case from numbered facts without any name or text of the file (AI features A9, the supervisor's
 * briefing, and the brief for the prosecutor on the court tracker). Each sentence shows the facts it rests on; the officer
 * says whether it was useful (logged in the gateway). Nothing is saved in the core, and the screen's records stay the record.
 */
export default function AiBrief({ caseRef, caseTitle, spec }: { caseRef: string; caseTitle: string; spec: BriefSpec }) {
  const t = useT()
  const screen = useContext(ScreenLangContext)
  const [language, setLanguage] = useState(screen in LANGUAGE_NAMES ? screen : 'en')
  const [asked, setAsked] = useState<Asked | null>(null)
  const [busy, setBusy] = useState(false)
  const [note, setNote] = useState('')
  const title = t(spec.keys.title, { case: caseTitle })
  const decide = (requestId: string, decision: 'accepted' | 'rejected', why: string) =>
    ai('/v1/decisions', { method: 'POST', body: { request_id: requestId, decision, feature: spec.feature, case_ref: caseRef, note: why } })

  async function brief() {
    setNote('')
    setBusy(true)
    try {
      const facts = await spec.facts()
      const request = await ai<Request>('/v1/generate', { method: 'POST', body: {
        feature: spec.feature, prompt_version: spec.promptVersion, prompt: spec.prompt(facts, language), case_ref: caseRef, max_tokens: 800 } })
      const read = readBrief(request.draft, facts, spec.opinion)
      const shown = read.kind === 'brief' && read.lines.length > 0
      if (!shown) await decide(request.request_id, 'rejected', 'the briefing was unreadable or had no sentence resting on the facts and was not shown')
      setAsked({ request, read, logged: shown ? undefined : 'rejected' })
    } catch (err) {
      setNote((err as Error).message)
    }
    setBusy(false)
  }

  async function finish(a: Asked, decision: 'accepted' | 'rejected') {
    setNote('')
    try {
      await decide(a.request.request_id, decision, `the ${spec.reader} found the briefing ${decision === 'accepted' ? 'useful' : 'not useful'}`)
      setAsked({ ...a, logged: decision })
    } catch (err) {
      setNote((err as Error).message)
    }
  }

  return (
    <section className="card" aria-label={title}>
      <h2>{title}</h2>
      <label>{t('sb.language')} <select value={language} onChange={(e) => setLanguage(e.target.value)}>
        {Object.entries(LANGUAGE_NAMES).map(([code, name]) => <option key={code} value={code}>{name}</option>)}</select></label>
      <p><button type="button" onClick={() => void brief()} disabled={busy}>{t(busy ? 'sb.writing' : spec.keys.ask)}</button> <small>{t(spec.keys.sends)}</small></p>
      {note && <p role="alert">{note}</p>}
      {asked && (
        <div className="card" aria-label={t('sb.aiPanel')}>
          <p><span className="chip c-ai">{t('sb.aiPanel')}</span> <small>{asked.request.provider} · {asked.request.model}</small></p>
          {asked.read.kind === 'unreadable' && <p>{t('sb.unreadable')}</p>}
          {asked.read.kind === 'brief' && <>
            {asked.read.lines.length === 0 && <p>{t('sb.empty')}</p>}
            {asked.read.lines.length > 0 && <ul lang={language}>{asked.read.lines.map((l) => (
              <li key={l.text}>{l.text}<div className="sub">{t('sb.from', { list: l.facts.map((f) => f.text).join('; ') })}</div></li>
            ))}</ul>}
            {(asked.read.dropped > 0 || asked.read.opinions > 0) && <p role="note">{t(spec.keys.notShown, { dropped: asked.read.dropped, opinions: asked.read.opinions })}</p>}
            {spec.keys.footnote && asked.read.lines.length > 0 && <p><small>{t(spec.keys.footnote)}</small></p>}
            {!asked.logged && <p><button type="button" onClick={() => void finish(asked, 'accepted')}>{t('sb.useful')}</button>{' '}
              <button type="button" onClick={() => void finish(asked, 'rejected')}>{t('sb.notUseful')}</button> <small>{t('sb.check')}</small></p>}
          </>}
          {asked.logged && <p role="status">{t('sb.logged', { decision: t.code('facts.decision', asked.logged) })}</p>}
        </div>
      )}
    </section>
  )
}
