import { useEffect, useState } from 'react'
import { fmt, rupees } from './formats'
import { useLoad } from './useLoad'
import { useT, type Key } from './i18n'
import { byUrgency, minutesTo1930, type Freeze, type HoldCase, type Need } from './moneyHolds'

const CHIP: Record<'c-crit' | 'c-warn' | 'c-ok', Key> = { 'c-crit': 'chip.critical', 'c-warn': 'chip.action', 'c-ok': 'holds.chipOk' }

/**
 * The money hold tracker (plan section 10, screen 3): each online-fraud case of the officer's case teams, the report on the
 * 1930 helpline or the NCRP, the money moved out and held by banks, and each BNSS 106 freeze with the bank's reply and the
 * report to the Magistrate; the cases with something red first, read again every minute. No account number and no name.
 */
export default function MoneyHolds() {
  const t = useT()
  const [tick, setTick] = useState(0)
  useEffect(() => {
    const id = setInterval(() => setTick((n) => n + 1), 60_000)
    return () => clearInterval(id)
  }, [])
  const { data, error } = useLoad<HoldCase[]>('/money-holds', tick)
  const now = Date.now()
  const rows = byUrgency(Array.isArray(data) ? data : [], now)
  const r1930 = (c: HoldCase, n: Need[]) => {
    if (!c.report_1930_asked) return <span className="sub">{t('holds.no1930')}</span>
    if (!c.report_1930_at) {
      const late = n.find((x) => x.kind === 'r1930')?.chip === 'c-crit'
      return <><span className={`chip ${late ? 'c-crit' : 'c-warn'}`}>{t(late ? 'chip.critical' : 'chip.action')}</span> {t('holds.not1930')}
        {c.report_1930_due_at && <div className="sub">{t('holds.due1930', { time: fmt(c.report_1930_due_at) })}</div>}</>
    }
    const m = minutesTo1930(c)
    return <>{t('holds.done1930', { time: fmt(c.report_1930_at) })}
      {m !== null && <div className={`sub${c.report_1930_due_at && Date.parse(c.report_1930_at) > Date.parse(c.report_1930_due_at) ? ' late' : ''}`}>{t('holds.after', { n: m })}</div>}
      {c.report_1930_note && <div className="sub">{t('holds.note', { note: c.report_1930_note })}</div>}</>
  }
  const freeze = (f: Freeze, n: Need[]) => {
    const mine = n.filter((x) => x.noticeId === f.notice_id)
    const late = mine.some((x) => x.kind === 'report' && x.chip === 'c-crit')
    return (
      <li key={f.notice_id} className={late ? 'crit' : f.released_on || f.reported_on ? undefined : 'warn'}>
        <strong>{f.addressee}</strong> · {t('holds.accounts', { n: f.accounts })} · {t('holds.sent', { time: fmt(f.issued_at) })}
        <div className="sub">{t.code('holds.status', f.status)}{f.last_reply_at ? ` · ${t('holds.lastReply', { time: fmt(f.last_reply_at) })}` : ''}
          {f.reply_due_on && f.status !== 'complete' ? ` · ${t('holds.replyDue', { date: f.reply_due_on })}` : ''}
          {mine.some((x) => x.kind === 'reply') && <> <span className="chip c-warn">{t('holds.replyLate')}</span></>}</div>
        <div className="sub">{t('holds.heldHere', { amount: rupees(f.held_paise) })}</div>
        <div className="sub">{f.released_on ? t('holds.released', { date: f.released_on })
          : f.reported_on ? t('holds.reported', { date: f.reported_on })
          : <><span className={`chip ${late ? 'c-crit' : 'c-warn'}`}>{t(late ? 'chip.critical' : 'chip.action')}</span> {t('holds.reportDue', { date: f.report_due_on })}</>}</div>
      </li>
    )
  }
  return (
    <>
      <div className="page-head"><div>
        <h1>{t('holds.title')}</h1>
        <p className="lede">{t('holds.intro')}</p>
      </div></div>
      {error && <p role="alert">{error}</p>}
      {data && (rows.length === 0 ? <p className="empty card">{t('holds.empty')}</p> : (
        <div className="table-scroll"><table className="cards holds">
          <caption>{t('holds.caption', { n: rows.length })}</caption>
          <thead><tr>
            <th scope="col">{t('holds.colCase')}</th><th scope="col">{t('holds.col1930')}</th>
            <th scope="col">{t('holds.colMoney')}</th><th scope="col">{t('holds.colFreezes')}</th>
          </tr></thead>
          <tbody>{rows.map(({ row: c, needs: n, chip }) => (
            <tr key={c.fir_id}>
              <td data-label={t('holds.colCase')}><a href={`#/firs/${c.fir_id}/money`}><strong>{t('fir.title', { no: c.fir_no, year: c.fir_year })}</strong></a>
                <div className="sub">{c.station}</div>
                <div className="hold-state"><span className={`chip ${chip}`}>{t(CHIP[chip])}</span> {n.length ? t('holds.waiting', { n: n.length }) : t('holds.nothing')}</div></td>
              <td data-label={t('holds.col1930')}>{r1930(c, n)}</td>
              <td data-label={t('holds.colMoney')}>{t('holds.moved', { amount: rupees(c.transferred_paise) })}<div className="sub">{t('holds.held', { amount: rupees(c.held_paise) })}</div></td>
              <td data-label={t('holds.colFreezes')}>{c.freezes.length === 0 ? <span className="sub">{t('holds.noFreeze')}</span> : <ul className="plain freezes">{c.freezes.map((f) => freeze(f, n))}</ul>}</td>
            </tr>
          ))}</tbody>
        </table></div>
      ))}
    </>
  )
}
