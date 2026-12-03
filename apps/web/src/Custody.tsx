import { useEffect, useState } from 'react'
import { fmt } from './formats'
import { useLoad } from './useLoad'
import { useT, type Key } from './i18n'
import { byUrgency, hoursHeld, type Clock, type CustodyRow } from './custodyClock'

const CHIP: Record<Clock['chip'], Key> = { 'c-crit': 'chip.critical', 'c-warn': 'chip.action', 'c-info': 'chip.upcoming', 'c-neu': 'custody.chipNone' }

/**
 * The custody clock (plan section 10, screen 2): every accused still in custody in the officer's cases, the most urgent
 * first, read again every minute. Labels only (A1, A2), never names; nothing here judges a person.
 */
export default function Custody() {
  const t = useT()
  const [tick, setTick] = useState(0)
  useEffect(() => {
    const id = setInterval(() => setTick((n) => n + 1), 60_000)
    return () => clearInterval(id)
  }, [])
  const { data, error } = useLoad<CustodyRow[]>('/custody', tick)
  const now = Date.now()
  const rows = byUrgency(Array.isArray(data) ? data : [], now)
  const held = (r: CustodyRow) => {
    const h = hoursHeld(r, now)
    return h < 48 ? t('custody.heldHours', { n: h }) : t('custody.heldDays', { n: Math.floor(h / 24) })
  }
  const status = (r: CustodyRow, c: Clock) => {
    if (c.stage === 'chargesheet') return t('custody.chargesheet', { date: String(r.chargesheet_filed_on) })
    if (c.stage === 'old') return t('custody.old')
    if (c.stage === 'produce') return t('custody.notProduced')
    return t('custody.remanded', { date: String(r.first_remand_on) })
  }
  const due = (r: CustodyRow, c: Clock) => {
    if (c.stage === 'produce') {
      const m = c.left, abs = Math.abs(m), hm = { h: Math.floor(abs / 60), m: abs % 60 }
      return <>{t('custody.produceBy', { time: fmt(r.produce_by) })}<div className={m < 0 ? 'sub late' : 'sub'}>{m < 0 ? t('custody.overHm', hm) : t('custody.leftHm', hm)}</div></>
    }
    if (c.stage !== 'limit') return ''
    const n = c.left
    return <>{t('custody.lastDay', { date: String(r.chargesheet_last_day) })}<div className={n < 0 ? 'sub late' : 'sub'}>{n < 0 ? t('dash.overdue', { n: -n }) : n === 0 ? t('dash.today') : t('dash.daysLeft', { n })}</div></>
  }
  return (
    <>
      <div className="page-head"><div>
        <h1>{t('custody.title')}</h1>
        <p className="lede">{t('custody.intro')}</p>
      </div></div>
      {error && <p role="alert">{error}</p>}
      {data && (rows.length === 0 ? <p className="empty card">{t('custody.empty')}</p> : (
        <div className="table-scroll"><table className="cards custody">
          <caption>{t('custody.caption', { n: rows.length })}</caption>
          <thead><tr>
            <th scope="col">{t('custody.colPerson')}</th><th scope="col">{t('custody.colArrested')}</th>
            <th scope="col">{t('custody.colStatus')}</th><th scope="col">{t('custody.colDue')}</th>
          </tr></thead>
          <tbody>{rows.map(({ row: r, clock: c }) => (
            <tr key={r.arrest_id}>
              <td data-label={t('custody.colPerson')}><strong>{r.person_label ?? '—'}</strong>
                <div className="sub"><a href={`#/firs/${r.fir_id}/arrests`}>{t('fir.title', { no: r.fir_no, year: r.fir_year })}</a> · {r.station}</div></td>
              <td data-label={t('custody.colArrested')}>{fmt(r.arrested_at)}<div className="sub">{held(r)}</div></td>
              <td data-label={t('custody.colStatus')}><span className={`chip ${c.chip}`}>{t(CHIP[c.chip])}</span> {status(r, c)}
                {r.remand_after_24_hours && <div className="sub late">{t('custody.remandLate')}</div>}</td>
              <td data-label={t('custody.colDue')}>{due(r, c)}</td>
            </tr>
          ))}</tbody>
        </table></div>
      ))}
    </>
  )
}
