import { useEffect, useState } from 'react'
import { can, currentSession } from './api'
import { fmt } from './formats'
import { useLoad } from './useLoad'
import { useT, type Key } from './i18n'
import DutyNow from './DutyNow'
import { byUrgency, type Clock, type CustodyRow } from './custodyClock'

type Call = { id: string; received_at: string; place: string; kind: string; vehicle: string | null; acknowledged_at: string | null; acknowledged_by_name: string | null; complaint_id: string | null; diary_no: number | null; sent: unknown[] }
type Waiting = { id: string; received_at: string; kind: string; signed_at: string | null; steps_overdue: number; enquiry_overdue?: boolean }
type Kind = { id: string; label: string }

const CHIP: Record<Clock['chip'], Key> = { 'c-crit': 'chip.critical', 'c-warn': 'chip.action', 'c-info': 'chip.upcoming', 'c-neu': 'custody.chipNone' }

/**
 * The station live board (plan section 10, screen 1): who is on duty now, the 112 events not yet opened, the accused in
 * custody in the reader's cases and the complaints waiting at the front desk, read again every minute. It only reads what
 * the other screens already give, by their rules, and shows no caller's, informant's or accused person's name: the
 * complaints are asked for without names, so nothing protected is read. It sends nobody anywhere.
 */
export default function LiveBoard() {
  const t = useT()
  const station = currentSession()?.user.station_id
  const [tick, setTick] = useState(0)
  useEffect(() => {
    const id = setInterval(() => setTick((n) => n + 1), 60_000)
    return () => clearInterval(id)
  }, [])
  const desk = can('fir.register')
  const calls = useLoad<{ rows: Call[] }>(station ? `/calls-112?stationId=${station}` : null, tick)
  const custody = useLoad<CustodyRow[]>(station ? '/custody' : null, tick)
  const waiting = useLoad<Waiting[]>(station && desk ? '/complaints?open=true&names=false' : null, tick)
  const kinds = useLoad<Kind[]>(station && desk ? '/complaint-kinds' : null)
  if (!station) return <p>{t('calls.noStation')}</p>
  const now = Date.now()
  const open = calls.data?.rows.filter((c) => !c.complaint_id && c.diary_no == null) ?? []
  const held = byUrgency(Array.isArray(custody.data) ? custody.data : [], now)
  const kind = (id: string) => kinds.data?.find((k) => k.id === id)?.label ?? id
  return (
    <>
      <div className="page-head"><div>
        <h1>{t('live.title')}</h1>
        <p className="lede">{t('live.intro')}</p>
        <p className="note">{t('live.read', { time: fmt(new Date(now).toISOString()) })}</p>
      </div></div>
      <div className="live-grid">
      <DutyNow station={station} />

      <section aria-labelledby="live-calls" className="panel">
        <h2 id="live-calls">{t('live.calls', { n: open.length })}</h2>
        {calls.error ? <p role="alert">{calls.error}</p> : !calls.data ? <p>{t('common.loading')}</p> : open.length === 0 ? <p className="empty">{t('live.callsNone')}</p> : (
          <ul className="plain">{open.map((c) => (
            <li key={c.id}>
              {!c.acknowledged_at && <span className="chip c-crit">{t('live.notAck')}</span>} <strong>{fmt(c.received_at)}</strong> · {t.code('calls.kind', c.kind)} · {c.place}
              <div className="sub">{c.acknowledged_at ? t('live.ack', { name: c.acknowledged_by_name ?? '' }) : ''}
                {c.vehicle ? ` · ${c.vehicle}` : ''}{c.sent.length ? ` · ${t('live.sent', { n: c.sent.length })}` : ''}</div>
            </li>
          ))}</ul>
        )}
        <p className="note"><a href="#/calls-112">{t('nav.calls')}</a></p>
      </section>

      <section aria-labelledby="live-custody" className="panel">
        <h2 id="live-custody">{t('live.custody', { n: held.length })}</h2>
        {custody.error ? <p role="alert">{custody.error}</p> : !custody.data ? <p>{t('common.loading')}</p> : held.length === 0 ? <p className="empty">{t('custody.empty')}</p> : (
          <ul className="plain">{held.map(({ row: r, clock: c }) => (
            <li key={r.arrest_id}>
              <span className={`chip ${c.chip}`}>{t(CHIP[c.chip])}</span> <strong>{r.person_label ?? '—'}</strong> · <a href={`#/firs/${r.fir_id}/arrests`}>{t('fir.title', { no: r.fir_no, year: r.fir_year })}</a>
              <div className="sub">{c.stage === 'produce' ? t('custody.produceBy', { time: fmt(r.produce_by) })
                : c.stage === 'limit' ? t('custody.lastDay', { date: String(r.chargesheet_last_day) })
                : c.stage === 'chargesheet' ? t('custody.chargesheet', { date: String(r.chargesheet_filed_on) }) : t('custody.old')}</div>
            </li>
          ))}</ul>
        )}
        <p className="note"><a href="#/custody">{t('nav.custody')}</a></p>
      </section>

      {desk && (
        <section aria-labelledby="live-desk" className="panel">
          <h2 id="live-desk">{t('live.desk', { n: waiting.data?.length ?? 0 })}</h2>
          {waiting.error ? <p role="alert">{waiting.error}</p> : !waiting.data ? <p>{t('common.loading')}</p> : waiting.data.length === 0 ? <p className="empty">{t('live.deskNone')}</p> : (
            <ul className="plain">{waiting.data.map((w) => (
              <li key={w.id}>
                {(w.steps_overdue > 0 || w.enquiry_overdue) && <span className="chip c-crit">{t('chip.critical')}</span>} <a href={`#/complaints/${w.id}`}><strong>{fmt(w.received_at)}</strong></a> · {kind(w.kind)}
                <div className="sub">{w.signed_at ? t('live.signed') : t('live.notSigned')}
                  {w.steps_overdue > 0 ? ` · ${t('live.stepsOverdue', { n: w.steps_overdue })}` : ''}{w.enquiry_overdue ? ` · ${t('live.enquiryOverdue')}` : ''}</div>
              </li>
            ))}</ul>
          )}
          <p className="note"><a href="#/front-desk">{t('nav.frontDesk')}</a></p>
        </section>
      )}
      </div>
    </>
  )
}
