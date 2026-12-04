import { useState } from 'react'
import { send } from './api'
import { Form } from './Forms'
import { fmt, istToday } from './formats'
import { useT } from './i18n'

export type Given = { id: string; person_id: string; label: string | null; given_to: string; given_on: string; recorded_at: string; recorded_by_name: string
  withdrawn_reason: string | null; withdrawn_at: string | null; withdrawn_by_name: string | null; parts_asked_after: number
  /** Whether the checked translations were in it (V81); null where that was not asked. */
  with_translations?: boolean | null }
type Accused = { id: string; label: string | null; name: string | null }

const WHY = ['wrong_accused', 'wrong_day', 'wrong_receiver', 'not_given']

/**
 * Which accused's copy of the signed report was submitted to the court or handed to the accused, and on which day (V79).
 * Kept as written and taken back with a listed reason: nothing is typed, and no time limit is counted here.
 */
export default function CopiesGiven({ firId, accused, given, signedOn, supply, askTranslations, reload }:
  { firId: string; accused: Accused[]; given: Given[]; signedOn: string; supply: string; askTranslations?: boolean; reload: () => Promise<void> }) {
  const t = useT()
  const [person, setPerson] = useState('')
  const [to, setTo] = useState('court')
  const [on, setOn] = useState('')
  const [translations, setTranslations] = useState('')   // nothing is chosen for the officer
  const [why, setWhy] = useState<Record<string, string>>({})
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const run = async (work: () => Promise<unknown>) => {
    setError(''); setBusy(true)
    try { await work(); await reload() } catch (e) { setError((e as Error).message) } finally { setBusy(false) }
  }
  const keep = () => run(async () => {
    await send(`/firs/${firId}/final-report/given`, 'POST', { personId: person, to, on, ...(askTranslations && { translations: translations === 'yes' }) })
    setPerson(''); setOn(''); setTranslations('')
  })
  // a refusal is shown inside the open form (Forms.tsx), which covers the part's own error line
  const takeBack = (id: string) => send(`/firs/${firId}/final-report/given/${id}/withdraw`, 'POST', { reason: why[id] })

  const who = (a: Accused) => [a.label, a.name].filter(Boolean).join(' ')
  const none = accused.filter((a) => !given.some((g) => g.person_id === a.id && !g.withdrawn_at))

  return (
    <section aria-labelledby="given-title">
      <h3 id="given-title">{t('copies.givenTitle')}</h3>
      <p className="note">{t('copies.givenLede', { supply })}</p>
      {none.length > 0 && <p>{t('copies.noRecord', { who: none.map(who).join(', ') })}</p>}
      <ul className="plain">{given.map((g) => (
        <li key={g.id} className="card">
          <strong>{t('copies.record', { label: g.label ?? '', to: t.code('copies.to', g.given_to), date: g.given_on })}</strong>{' '}
          {g.withdrawn_at && <span className="chip c-neu">{t('copies.withdrawn')}</span>}
          <p className="note">{t('copies.recordedBy', { name: g.recorded_by_name, date: fmt(g.recorded_at) })}</p>
          {g.with_translations != null && <p className="note">{t(g.with_translations ? 'copies.hadTr' : 'copies.noTr')}</p>}
          {!g.withdrawn_at && g.parts_asked_after > 0 && <p><span className="chip c-warn">{t('copies.askedAfter', { n: g.parts_asked_after })}</span></p>}
          {g.withdrawn_at
            ? <p className="note">{t('copies.takenBack', { name: g.withdrawn_by_name ?? '', date: fmt(g.withdrawn_at), reason: t.code('copies.why', g.withdrawn_reason ?? '') })}</p>
            : <Form title={t('copies.undo')} button={t('copies.undo')} submit={() => takeBack(g.id)} onSaved={() => void run(async () => {})}>
              <label>{t('copies.undoWhy')}
                <select required value={why[g.id] ?? ''} onChange={(e) => setWhy((w) => ({ ...w, [g.id]: e.target.value }))}>
                  <option value="">—</option>
                  {(g.with_translations == null ? WHY : [...WHY, 'wrong_translation']).map((r) => <option key={r} value={r}>{t.code('copies.why', r)}</option>)}
                </select>
              </label>
            </Form>}
        </li>
      ))}</ul>
      {accused.length > 0 && <form className="record-form" onSubmit={(e) => { e.preventDefault(); void keep() }}>
        <label>{t('copies.recordAccused')}
          <select required value={person} onChange={(e) => setPerson(e.target.value)}>
            <option value="">—</option>
            {accused.map((a) => <option key={a.id} value={a.id}>{who(a)}</option>)}
          </select>
        </label>
        <label>{t('copies.recordTo')}
          <select value={to} onChange={(e) => setTo(e.target.value)}>
            {['court', 'accused'].map((v) => <option key={v} value={v}>{t.code('copies.to', v)}</option>)}
          </select>
        </label>
        <label>{t('copies.recordOn')}<input type="date" required min={signedOn} max={istToday()} value={on} onChange={(e) => setOn(e.target.value)} /></label>
        {askTranslations && <label>{t('copies.recordTr')}
          <select required value={translations} onChange={(e) => setTranslations(e.target.value)}>
            <option value="">—</option>
            <option value="yes">{t('copies.hadTr')}</option>
            <option value="no">{t('copies.noTr')}</option>
          </select>
        </label>}
        <button type="submit" disabled={busy}>{t('copies.recordSave')}</button>
      </form>}
      {error && <p role="alert">{error}</p>}
    </section>
  )
}
