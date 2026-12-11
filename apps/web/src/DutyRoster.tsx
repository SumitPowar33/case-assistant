import { useState } from 'react'
import { currentSession, send } from './api'
import { useT } from './i18n'
import { useLoad } from './useLoad'

type Row = { id: string; officer_id: string; full_name: string; rank: string; on_date: string; kind: 'duty' | 'weekly_off' | 'leave'; shift: string | null; post: string | null; note: string | null }
type Clash = Pick<Row, 'full_name' | 'rank' | 'on_date' | 'shift' | 'post'> & { kind: Row['kind'] | null; officer_id: string; fir_id: string; fir_no: number; fir_year: number }
type Side<K extends string> = Record<`${K}_officer_id` | `${K}_name` | `${K}_rank` | `${K}_date` | `${K}_shift` | `${K}_post`, string>
type Swap = Side<'give'> & Side<'take'> & { id: string; state: 'waiting' | 'approved' | 'refused' | 'lapsed'; reason: string | null; note: string | null; decided_by: string | null }
type Roster = { rows: Row[]; now: { shift: string; on_duty: Row[] }; court_clashes?: Clash[]; swaps?: Swap[]; can_manage: boolean }
type Officer = { id: string; full_name: string; rank: string }

const SHIFTS = ['morning', 'evening', 'night']
const POSTS = ['station_house', 'front_desk', 'beat', 'patrol', 'court', 'lock_up', 'bandobast']
const KINDS = ['duty', 'weekly_off', 'leave']

/**
 * Station duty roster (item 16): the next 31 days of the officer's own police station, who is on duty now, and, for the
 * officer in charge, a form to write an entry and a way to take one back with a reason. The server decides who may
 * write and answers with its own reason; the screen only shows its answer.
 */
export default function DutyRoster() {
  const t = useT()
  const station = currentSession()?.user.station_id
  const [version, setVersion] = useState(0)
  const roster = useLoad<Roster>(`/duty-roster?stationId=${station}`, version)
  if (!station) return <p>{t('roster.noStation')}</p>
  if (roster.error) return <p role="alert">{roster.error}</p>
  if (!roster.data) return <p>{t('common.loading')}</p>
  const { rows, now, can_manage: manage } = roster.data
  const days = [...new Set(rows.map((r) => r.on_date))]
  const clashes = roster.data.court_clashes ?? []
  const entry = (r: Pick<Row, 'kind' | 'shift' | 'post'>) => r.kind === 'duty' ? `${t.code('roster.shift', r.shift ?? '')}, ${t.code('roster.post', r.post ?? '')}` : t.code('roster.kind', r.kind)
  const again = () => setVersion((n) => n + 1)
  return (
    <>
      <div className="page-head"><div>
        <h1>{t('roster.title')}</h1>
        <p className="lede">{t('roster.intro')}</p>
      </div></div>
      <div className="roster-top">
      <section aria-labelledby="roster-now" className="panel roster-now">
        <h2 id="roster-now">{t('roster.now', { shift: t.code('roster.shift', now.shift) })}</h2>
        {now.on_duty.length === 0 ? <p className="empty">{t('roster.nobody')}</p>
          : <ul className="plain">{now.on_duty.map((r) => <li key={r.id}>{r.full_name} ({r.rank}): {t.code('roster.post', r.post ?? '')}</li>)}</ul>}
      </section>
      {clashes.length > 0 && (
        <section aria-labelledby="roster-court" className="roster-court">
          <h2 id="roster-court">{t('roster.court', { count: clashes.length })}</h2>
          <p className="note">{t('roster.courtNote')}</p>
          <ul className="plain">{clashes.map((c) => (
            <li key={`${c.on_date} ${c.officer_id} ${c.fir_id}`}>
              <span className="chip c-warn">{c.on_date}</span> <a href="#/court">{t('roster.courtCase', { fir: `${c.fir_no}/${c.fir_year}` })}</a>
              <p>{c.kind ? t('roster.courtOfficer', { officer: `${c.full_name} (${c.rank})`, entry: entry({ ...c, kind: c.kind }) })
                : t('roster.courtNothing', { officer: `${c.full_name} (${c.rank})` })}</p>
            </li>
          ))}</ul>
        </section>
      )}
      </div>
      {manage && <Add station={station} onSaved={again} />}
      <Swaps rows={rows} swaps={roster.data.swaps ?? []} manage={manage} text={entry} onSaved={again} />
      <section aria-labelledby="roster-list" className="roster-list">
        <h2 id="roster-list">{t('roster.list')}</h2>
        {days.length === 0 ? <p className="empty">{t('roster.none')}</p> : days.map((d) => (
          <article key={d} className="roster-day">
            <h3>{d}</h3>
            <ul className="plain">{rows.filter((r) => r.on_date === d).map((r) => <Entry key={r.id} row={r} text={entry(r)} manage={manage} onSaved={again} />)}</ul>
          </article>
        ))}
      </section>
    </>
  )
}

function Add({ station, onSaved }: { station: string; onSaved: () => void }) {
  const t = useT()
  const officers = useLoad<Officer[]>(`/duty-roster/options?stationId=${station}`)
  const [kind, setKind] = useState('duty')
  const [error, setError] = useState('')
  async function submit(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault()
    setError('')
    const form = e.currentTarget, f = new FormData(form)
    const duty = kind === 'duty'
    try {
      await send('/duty-roster', 'POST', {
        stationId: station, officerId: String(f.get('officerId')), date: String(f.get('date')), kind,
        shift: duty ? String(f.get('shift')) : null, post: duty ? String(f.get('post')) : null, note: String(f.get('note')).trim() || null,
      })
      form.reset()
      onSaved()
    } catch (err) { setError((err as Error).message) }
  }
  if (!officers.data) return officers.error ? <p role="alert">{officers.error}</p> : <p>{t('common.loading')}</p>
  return (
    <form onSubmit={submit} aria-labelledby="roster-add" className="record-form roster-form">
      <h2 id="roster-add">{t('roster.add')}</h2>
      <label>{t('roster.officer')} <select name="officerId" required>
        {officers.data.map((o) => <option key={o.id} value={o.id}>{o.full_name} ({o.rank})</option>)}
      </select></label>
      <label>{t('roster.date')} <input type="date" name="date" required /></label>
      <label>{t('roster.kind')} <select value={kind} onChange={(e) => setKind(e.target.value)}>
        {KINDS.map((k) => <option key={k} value={k}>{t.code('roster.kind', k)}</option>)}
      </select></label>
      {kind === 'duty' && <>
        <label>{t('roster.shiftLabel')} <select name="shift">{SHIFTS.map((s) => <option key={s} value={s}>{t.code('roster.shift', s)}</option>)}</select></label>
        <label>{t('roster.post')} <select name="post">{POSTS.map((p) => <option key={p} value={p}>{t.code('roster.post', p)}</option>)}</select></label>
      </>}
      <label>{t('roster.note')} <input name="note" maxLength={300} /></label>
      {error && <p role="alert">{error}</p>}
      <button type="submit">{t('roster.send')}</button>
    </form>
  )
}

function Entry({ row: r, text, manage, onSaved }: { row: Row; text: string; manage: boolean; onSaved: () => void }) {
  const t = useT()
  const [error, setError] = useState('')
  async function takeBack(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault()
    setError('')
    try {
      await send(`/duty-roster/${r.id}/cancel`, 'POST', { reason: String(new FormData(e.currentTarget).get('reason')).trim() })
      onSaved()
    } catch (err) { setError((err as Error).message) }
  }
  return (
    <li className={`kind-${r.kind}`}>
      <span className="entry">{r.full_name} ({r.rank}): {text}{r.note && ` (${r.note})`}</span>
      {manage && (
        <form onSubmit={takeBack} className="take-back">
          <label><span className="take-back-label">{t('roster.cancelReason')}</span> <input name="reason" placeholder={t('roster.cancelReason')} required minLength={10} maxLength={500} /></label>
          {error && <p role="alert">{error}</p>}
          <button type="submit">{t('roster.takeBack')}</button>
        </form>
      )}
    </li>
  )
}

/** Duty swaps: an officer asks to exchange one of their own coming duties for a colleague's; the officer in charge decides. */
function Swaps({ rows, swaps, manage, text, onSaved }: { rows: Row[]; swaps: Swap[]; manage: boolean; text: (r: Pick<Row, 'kind' | 'shift' | 'post'>) => string; onSaved: () => void }) {
  const t = useT()
  const [error, setError] = useState('')
  const me = currentSession()?.user.id
  const duties = rows.filter((r) => r.kind === 'duty')
  const mine = duties.filter((r) => r.officer_id === me), others = duties.filter((r) => r.officer_id !== me)
  const ask = mine.length > 0 && others.length > 0
  if (!ask && swaps.length === 0) return null
  async function submit(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault()
    setError('')
    const form = e.currentTarget, f = new FormData(form)
    try {
      await send('/duty-roster/swaps', 'POST', { giveId: String(f.get('giveId')), takeId: String(f.get('takeId')), reason: String(f.get('reason')).trim() })
      form.reset()
      onSaved()
    } catch (err) { setError((err as Error).message) }
  }
  const side = (name: string, rank: string, date: string, shift: string, post: string) => `${name} (${rank}), ${date}: ${text({ kind: 'duty', shift, post })}`
  return (
    <>
      {ask && (
        <form onSubmit={submit} aria-labelledby="roster-swap-ask" className="record-form roster-form">
          <h2 id="roster-swap-ask">{t('roster.swapAsk')}</h2>
          <p className="note">{t('roster.swapHelp')}</p>
          <label>{t('roster.swapMine')} <select name="giveId" required>
            {mine.map((r) => <option key={r.id} value={r.id}>{r.on_date}: {text(r)}</option>)}
          </select></label>
          <label>{t('roster.swapOther')} <select name="takeId" required>
            {others.map((r) => <option key={r.id} value={r.id}>{side(r.full_name, r.rank, r.on_date, r.shift ?? '', r.post ?? '')}</option>)}
          </select></label>
          <label>{t('roster.swapReason')} <input name="reason" required minLength={10} maxLength={500} /></label>
          {error && <p role="alert">{error}</p>}
          <button type="submit">{t('roster.swapSend')}</button>
        </form>
      )}
      {swaps.length > 0 && (
        <section aria-labelledby="roster-swaps" className="roster-swaps">
          <h2 id="roster-swaps">{t('roster.swaps')}</h2>
          <ul className="plain">{swaps.map((s) => (
            <SwapCard key={s.id} swap={s} manage={manage} onSaved={onSaved} line={t('roster.swapLine', {
              give: side(s.give_name, s.give_rank, s.give_date, s.give_shift, s.give_post),
              take: side(s.take_name, s.take_rank, s.take_date, s.take_shift, s.take_post),
            })} />
          ))}</ul>
        </section>
      )}
    </>
  )
}

const SWAP_CHIP = { waiting: 'c-warn', approved: 'c-ok', refused: 'c-neu', lapsed: 'c-neu' }

function SwapCard({ swap: s, line, manage, onSaved }: { swap: Swap; line: string; manage: boolean; onSaved: () => void }) {
  const t = useT()
  const [note, setNote] = useState('')
  const [error, setError] = useState('')
  async function decide(approve: boolean) {
    setError('')
    try {
      await send(`/duty-roster/swaps/${s.id}/decision`, 'POST', { approve, note: note.trim() || null })
      onSaved()
    } catch (err) { setError((err as Error).message) }
  }
  return (
    <li className={`card swap swap-${s.state}`}>
      <span className={`chip ${SWAP_CHIP[s.state]}`}>{t.code('roster.swapState', s.state)}</span>
      <p>{line}</p>
      {s.reason && <p>{t('roster.swapWhy', { reason: s.reason })}</p>}
      {s.note && <p>{t('roster.swapAnswer', { note: s.note })}</p>}
      {s.decided_by && <p className="note">{t('roster.swapDecided', { name: s.decided_by })}</p>}
      {manage && (s.state === 'waiting' || s.state === 'lapsed') && (
        <div className="swap-decide">
          <label>{t('roster.swapNote')} <input value={note} onChange={(e) => setNote(e.target.value)} maxLength={500} /></label>
          {error && <p role="alert">{error}</p>}
          <div className="chips">
            {s.state === 'waiting' && <button type="button" className="btn-p" onClick={() => void decide(true)}>{t('roster.swapApprove')}</button>}
            <button type="button" onClick={() => void decide(false)}>{t('roster.swapRefuse')}</button>
          </div>
        </div>
      )}
    </li>
  )
}
