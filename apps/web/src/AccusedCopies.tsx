import { useRef, useState } from 'react'
import TypingField from './TypingField'
import { Form } from './Forms'
import PaperPages from './PaperPages'
import { ReportBody, type Paper } from './CourtPaper'
import { FirCopyBody, type Copy } from './FirCopy'
import { usePaperName, type Enclosure } from './paperIndex'
import { useOnePaper } from './onePaper'
import CopiesGiven, { type Given } from './CopiesGiven'
import TranslationWords, { type Marked } from './TranslationWords'
import { get, send } from './api'
import { fmt, istMinute } from './formats'
import { useT } from './i18n'

type Exclusion = { id: string; statement_id: string; label: string; statement_recorded_at: string; passage: string; ground: string; reason: string
  recorded_at: string; recorded_by_name: string; withdrawn_reason: string | null; withdrawn_at: string | null; withdrawn_by_name: string | null; translation: string | null }
type Head = { fir_no: number; fir_year: number; station: string; io_name: string | null; io_rank: string | null; law: string; court: string | null }
type Requests = { exclusions: Exclusion[]; head: Head; accused: { id: string; label: string | null; name: string | null }[]; signed: boolean; namesWithheld: boolean
  signedOn: string | null; given: Given[]; translationWords: Marked[]; translated: boolean; translationsAsked?: boolean }
type Said = { statements: { id: string; label: string | null; recorded_at: string; language: string; original_text: string }[] }
type Statement = { label: string | null; name: string | null; recorded_at: string; recorded_by_name: string | null; language: string; text: string | null
  translation: string | null; translation_checked_at: string | null; translation_checked_by_name: string | null }
type LeftOut = { label: string; recorded_at: string; why: string }
type ForAccused = { accused: { label: string | null; name: string | null }; head: Pick<Head, 'fir_no' | 'fir_year' | 'station' | 'law'>; withheld: boolean
  report: Paper | null; fir: Copy | null; statements: Statement[]; enclosures: Enclosure[]; laterStatements: number; withheldParts: number; alsoWithheldIn: string[]
  translationUnmarked: string[]; translationsLeftOut: LeftOut[] }

/** The sections as they are cited, the same in every screen language. An FIR before 1 July 2024 stays under the CrPC. */
const CITE: Record<string, { leaveOut: string; supply: string; statements: string }> = {
  bnss: { leaveOut: 'BNSS 193(7)', supply: 'BNSS 193(8), 230', statements: 'BNSS 180(3)' },
  crpc: { leaveOut: 'CrPC 173(6)', supply: 'CrPC 173(7), 207', statements: 'CrPC 161(3)' },
}

/**
 * The copies of the final report for the accused (BNSS 193(8), 230) and the parts of statements the court is asked to
 * leave out of them (193(7)), on the Final report part. Nothing is read until the officer opens it, so opening a case
 * is not a read of its statements. The server takes the words out of every copy; this screen only prints what it sends.
 */
export default function AccusedCopies({ firId, onChanged }: { firId: string; onChanged?: () => void }) {
  const t = useT()
  const paperName = usePaperName()
  const [data, setData] = useState<Requests | null>(null)
  const [error, setError] = useState('')
  const [statements, setStatements] = useState<Said['statements'] | null>(null)
  const [chosen, setChosen] = useState('')
  const [passage, setPassage] = useState('')
  const [ground, setGround] = useState('not_relevant')
  const [reason, setReason] = useState('')
  const [back, setBack] = useState<Record<string, string>>({})
  const [paper, setPaper] = useState<{ kind: 'note' } | { kind: 'copy'; person: string; copy: ForAccused } | null>(null)
  const said = useRef<HTMLTextAreaElement>(null)
  const [withTranslations, setWithTranslations] = useState(false)
  const announce = useOnePaper(() => setPaper(null))

  const run = async (work: () => Promise<void>) => {
    setError('')
    try { await work() } catch (e) { setError((e as Error).message) }
  }
  const load = async () => setData(await get<Requests>(`/firs/${firId}/final-report/exclusions`))
  // after a change no paper made before it may be printed
  const changed = async () => { setPaper(null); await load(); onChanged?.() }
  const ask = () => run(async () => {
    await send(`/firs/${firId}/final-report/exclusions`, 'POST', { statementId: chosen, passage, ground, reason })
    setStatements(null); setChosen(''); setPassage(''); setReason('')
    await changed()
  })
  // a refusal is shown inside the open form (Forms.tsx), which covers the part's own error line
  const takeBack = (id: string) => send(`/firs/${firId}/final-report/exclusions/${id}/withdraw`, 'POST', { reason: back[id] ?? '' })
  // why the words were not kept goes back to the form, since its open side panel covers the part's own error line
  const mark = async (id: string, words: string) => {
    setError('')
    try { await send(`/firs/${firId}/final-report/exclusions/${id}/translation`, 'POST', { passage: words }) } catch (e) { return (e as Error).message }
    await run(changed)
    return ''
  }
  const prepare = (person: string, print = false) => run(async () => {
    setPaper(null)
    const copy = await get<ForAccused>(`/firs/${firId}/final-report/copies/${person}${withTranslations ? '?translations=true' : ''}`)
    announce()
    setPaper({ kind: 'copy', person, copy })
    if (print) setTimeout(() => window.print(), 0)
  })
  // a paper on the screen may be older than the requests (another window, another officer): it is read again before it prints
  const printNote = () => run(async () => {
    setPaper(null)
    const fresh = await get<Requests>(`/firs/${firId}/final-report/exclusions`)
    setData(fresh)
    if (fresh.exclusions.every((x) => x.withdrawn_at) || fresh.namesWithheld) return
    announce()
    setPaper({ kind: 'note' })
    setTimeout(() => window.print(), 0)
  })

  const head = data?.head, cite = CITE[head?.law ?? 'bnss'] ?? CITE.bnss
  const standing = data?.exclusions.filter((x) => !x.withdrawn_at) ?? []
  const statement = statements?.find((s) => s.id === chosen)
  const wordsOf = (id: string) => data?.translationWords.filter((m) => m.exclusion_id === id) ?? []
  const useSelected = () => {
    const box = said.current!
    setPassage(box.value.slice(box.selectionStart, box.selectionEnd))
  }
  const copy = paper?.kind === 'copy' ? paper.copy : null
  const place = (p: string) => (p === 'report' ? t('copies.inReport') : p === 'fir' ? t('copies.inFir') : p)
  const copyCite = CITE[copy?.head.law ?? 'bnss'] ?? CITE.bnss

  return (
    <section className="encl" aria-labelledby="copies-title">
      <h2 id="copies-title">{t('copies.title')}</h2>
      <p className="note">{t('copies.lede')}</p>
      {!data && <button type="button" onClick={() => void run(load)}>{t('copies.open')}</button>}
      {error && <p role="alert">{error}</p>}
      {data && head && <>
        <p>{t('copies.cites', { supply: cite.supply, leaveOut: cite.leaveOut })}</p>
        <h3>{t('copies.parts')}</h3>
        {!data.exclusions.length && <p>{t('common.noneYet')}</p>}
        <ul className="plain">{data.exclusions.map((x) => (
          <li key={x.id} className="card">
            <strong>{t('copies.of', { label: x.label, date: fmt(x.statement_recorded_at) })}</strong>{' '}
            <span className={`chip ${x.withdrawn_at ? 'c-neu' : 'c-warn'}`}>{t(x.withdrawn_at ? 'copies.withdrawn' : 'copies.standing')}</span>
            <blockquote>{x.passage}</blockquote>
            <p>{t.code('copies.ground', x.ground)}. {x.reason}</p>
            <p className="note">{t('copies.askedBy', { name: x.recorded_by_name, date: fmt(x.recorded_at) })}</p>
            {x.translation && !x.withdrawn_at && <TranslationWords translation={x.translation} marked={wordsOf(x.id)} onMark={(words) => mark(x.id, words)} />}
            {x.withdrawn_at
              ? <p className="note">{t('copies.takenBack', { name: x.withdrawn_by_name ?? '', date: fmt(x.withdrawn_at), reason: x.withdrawn_reason ?? '' })}</p>
              : <Form title={t('copies.takeBack')} button={t('copies.takeBack')} submit={() => takeBack(x.id)} onSaved={() => void run(changed)}>
                <TypingField label={t('copies.takeBackReason')} value={back[x.id] ?? ''} onChange={(v) => setBack((b) => ({ ...b, [x.id]: v }))} multiline />
              </Form>}
          </li>
        ))}</ul>
        {!statements
          ? <button type="button" onClick={() => void run(async () => setStatements((await get<Said>(`/firs/${firId}/statements`)).statements))}>{t('copies.add')}</button>
          : !statements.length ? <p>{t('copies.noStatement')}</p>
            : <form className="record-form" onSubmit={(e) => { e.preventDefault(); void ask() }}>
              <label>{t('copies.statement')}
                <select required value={chosen} onChange={(e) => { setChosen(e.target.value); setPassage('') }}>
                  <option value="">—</option>
                  {statements.map((s) => <option key={s.id} value={s.id}>{t('copies.of', { label: s.label ?? '', date: fmt(s.recorded_at) })}</option>)}
                </select>
              </label>
              {statement && <>
                <label>{t('copies.asKept')}<textarea ref={said} readOnly rows={6} lang={statement.language} value={statement.original_text} /></label>
                <button type="button" onClick={useSelected}>{t('copies.useSelected')}</button>
              </>}
              <label>{t('copies.passage')}<textarea required rows={3} lang={statement?.language} value={passage} onChange={(e) => setPassage(e.target.value)} /></label>
              <label>{t('copies.ground')}
                <select value={ground} onChange={(e) => setGround(e.target.value)}>
                  {['not_relevant', 'not_essential'].map((g) => <option key={g} value={g}>{t.code('copies.ground', g)}</option>)}
                </select>
              </label>
              <TypingField label={t('copies.reason')} value={reason} onChange={setReason} multiline />
              <button type="submit" disabled={!chosen}>{t('copies.save')}</button>
            </form>}

        {standing.length > 0 && (data.namesWithheld
          ? <p className="note">{t('copies.noteWithheld')}</p>
          : <p><button type="button" onClick={() => { announce(); setPaper({ kind: 'note' }) }}>{t('copies.noteShow')}</button></p>)}

        <h3>{t('copies.make')}</h3>
        <p className="note">{t('copies.signedOnly')}</p>
        {!data.accused.length && <p>{t('common.noneYet')}</p>}
        {data.signed && data.translated && !data.namesWithheld && <label>
          <input type="checkbox" checked={withTranslations} onChange={(e) => { setWithTranslations(e.target.checked); setPaper(null) }} />
          {t('copies.trAdd')}
        </label>}
        {data.signed && <p className="chips">{data.accused.map((a) => (
          <button key={a.id} type="button" onClick={() => void prepare(a.id)}>{t('copies.prepare', { who: [a.label, a.name].filter(Boolean).join(' ') })}</button>
        ))}</p>}

        {data.signedOn && <CopiesGiven firId={firId} accused={data.accused} given={data.given} signedOn={data.signedOn} supply={cite.supply}
          askTranslations={data.translationsAsked} reload={load} />}

        {paper?.kind === 'note' && <article className="print-copy court-paper" aria-label={t('copies.noteLabel')}>
          <PaperPages head={t('paper.running', { no: head.fir_no, year: head.fir_year, station: head.station })}>
            <h2>{t('copies.noteHeading')}</h2>
            <p className="paper-sub">{t('copies.under', { cite: cite.leaveOut })}</p>
            <p className="paper-court">{t('paper.court', { court: head.court ?? '—' })}</p>
            <p>{t('copies.noteAsk')}</p>
            <table>
              <thead><tr><th>{t('paper.colNo')}</th><th>{t('copies.statement')}</th><th>{t('copies.colWords')}</th><th>{t('copies.ground')}</th><th>{t('copies.reason')}</th></tr></thead>
              <tbody>{standing.map((x, i) => <tr key={x.id}><td>{i + 1}</td><td>{t('copies.of', { label: x.label, date: fmt(x.statement_recorded_at) })}</td>
                <td style={{ whiteSpace: 'pre-wrap' }}>{x.passage}
                  {wordsOf(x.id).map((m) => <p key={m.passage} lang="en">{t('copies.trInNote', { words: m.passage })}</p>)}</td><td>{t.code('copies.ground', x.ground)}</td><td>{x.reason}</td></tr>)}</tbody>
            </table>
            <div className="paper-signs">
              <p>{t('paper.signedIo')}<br />{head.io_name ? `${head.io_name} (${head.io_rank ?? '—'})` : '—'}</p>
            </div>
          </PaperPages>
          <button type="button" className="no-print" onClick={() => void printNote()}>{t('copies.print')}</button>
        </article>}

        {paper?.kind === 'copy' && copy && <>
          {/* for the officer only: these lines stand outside the paper and are never printed */}
          <p className="note">{t('copies.check')}</p>
          {copy.alsoWithheldIn.length > 0 && <p role="alert">{t('copies.alsoIn', { places: copy.alsoWithheldIn.map(place).join(', ') })}</p>}
          {copy.translationUnmarked.length > 0 && <p role="alert">{t('copies.trNotSearched', { who: [...new Set(copy.translationUnmarked)].join(', ') })}</p>}
          {copy.translationsLeftOut.map((x, i) => <p key={i} className="note">{t('copies.trLeftOut', { who: x.label, date: fmt(x.recorded_at), why: t.code('copies.trWhy', x.why) })}</p>)}
          {copy.laterStatements > 0 && <p className="note">{t('copies.later', { n: copy.laterStatements })}</p>}
          <article className="print-copy court-paper" aria-label={t('copies.paperLabel')}>
            <PaperPages head={t('copies.running', { label: copy.accused.label ?? '', no: copy.head.fir_no, year: copy.head.fir_year, station: copy.head.station })}>
              <h2>{t('copies.heading')}</h2>
              <p className="paper-sub">{t('copies.under', { cite: copyCite.supply })}</p>
              <p className="paper-court">{t('copies.accused', { who: [copy.accused.label, copy.accused.name].filter(Boolean).join(' ') })}</p>
              {copy.withheld && <p className="paper-court" role="note">{t('copies.withheldCase')}</p>}
              {!copy.withheld && copy.withheldParts > 0 && <p role="note">{t('copies.markNote', { cite: copyCite.leaveOut })}</p>}
              <table>
                <thead><tr><th>{t('paper.colNo')}</th><th>{t('paper.colPaper')}</th><th>{t('paper.colDated')}</th><th>{t('copies.colInCopy')}</th></tr></thead>
                <tbody>{index(copy).map((row, i) => <tr key={i}><td>{i + 1}</td><td>{row.name}</td><td style={{ whiteSpace: 'nowrap' }}>{row.dated ?? '—'}</td><td>{row.where}</td></tr>)}</tbody>
              </table>
              <div className="paper-signs">
                <p>{t('copies.received')}</p>
                <p>{t('paper.signedIo')}</p>
              </div>
              {copy.report && <div className="paper-next"><ReportBody paper={copy.report} /></div>}
              {copy.fir && <div className="paper-next"><FirCopyBody paper={copy.fir} /></div>}
              {!copy.withheld && copy.statements.length > 0 && <div className="paper-next">
                <h2>{t('copies.statements', { cite: copyCite.statements })}</h2>
                {copy.statements.map((s, i) => <section key={i}>
                  <p>{t('copies.statementOf', { who: [s.label, s.name].filter(Boolean).join(' '), date: fmt(s.recorded_at), officer: s.recorded_by_name ?? '', language: s.language.toUpperCase() })}</p>
                  <blockquote lang={s.language} style={{ whiteSpace: 'pre-wrap' }}>{s.text}</blockquote>
                  {s.translation && <>
                    <p>{t('copies.trHeading', { officer: s.translation_checked_by_name ?? '', date: fmt(s.translation_checked_at!) })}</p>
                    <blockquote lang="en" style={{ whiteSpace: 'pre-wrap' }}>{s.translation}</blockquote>
                  </>}
                </section>)}
              </div>}
            </PaperPages>
            <button type="button" className="no-print" onClick={() => void prepare(paper.person, true)}>{t('copies.print')}</button>
          </article>
        </>}
      </>}
    </section>
  )

  /** The index of one copy (BNSS 193(8): "duly indexed"): what is in it, then the other papers of the report's index. */
  function index(c: ForAccused): { name: string; dated: string | null; where: string }[] {
    const inCopy = t(c.withheld ? 'copies.byCourt' : 'copies.included')
    const fir = c.enclosures.find((e) => e.kind === 'fir')
    return [
      { name: t('paper.heading'), dated: c.report?.head.signed_at ? istMinute(c.report.head.signed_at) : null, where: inCopy },
      ...(fir ? [{ name: paperName(fir, c.head.law), dated: fir.on_date, where: inCopy }] : []),
      ...c.statements.flatMap((s) => [
        { name: paperName({ kind: 'statement', ref: s.label ?? '', detail: null }, c.head.law), dated: istMinute(s.recorded_at), where: inCopy },
        ...(s.translation ? [{ name: t('copies.trIndex', { who: s.label ?? '' }), dated: istMinute(s.translation_checked_at!), where: inCopy }] : []),
      ]),
      ...c.enclosures.filter((e) => e.kind !== 'fir' && e.kind !== 'statement').map((e) => ({
        name: paperName(e, c.head.law), dated: e.on_date,
        where: e.state !== 'ok' ? t.code('encl.note', e.note ?? 'ok') : t(c.withheld ? 'copies.byCourt' : 'copies.attach'),
      })),
    ]
  }
}
