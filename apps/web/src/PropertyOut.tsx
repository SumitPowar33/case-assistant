import { useEffect, useState } from 'react'
import { istToday } from './formats'
import { useLoad } from './useLoad'
import { useT } from './i18n'
import { byUrgency, chip, reasons, type Movement } from './propertyMovement'

const CHIP_TEXT = { 'c-crit': 'chip.critical', 'c-warn': 'chip.action', 'c-info': 'pmove.chipOut' } as const

/**
 * Property out of the malkhana (plan section 10, screen 6): the seized physical items sent to a lab or a court and not
 * yet back, for the case team and the station's malkhana, read again every minute, the ones to ask about first. A
 * hand-over (the item's return) is written on the case property register, as before; nothing is changed here.
 */
export default function PropertyOut() {
  const t = useT()
  const [tick, setTick] = useState(0)
  useEffect(() => {
    const id = setInterval(() => setTick((n) => n + 1), 60_000)
    return () => clearInterval(id)
  }, [])
  const { data, error } = useLoad<Movement>('/property/out', tick)
  const items = byUrgency(Array.isArray(data?.items) ? data.items : [])

  return (
    <>
      <div className="page-head"><div>
        <h1>{t('pmove.title')}</h1>
        <p className="lede">{t('pmove.intro')}</p>
      </div></div>
      {error && <p role="alert">{error}</p>}
      {data && (items.length === 0 ? <p className="empty">{t('pmove.none')}</p> : (
        <>
          <p>
            <span className="chip c-info">{t('pmove.countLab', { n: items.filter((i) => i.sent_to === 'lab').length })}</span>{' '}
            <span className="chip c-info">{t('pmove.countCourt', { n: items.filter((i) => i.sent_to === 'court').length })}</span>
          </p>
          {data.truncated && <p className="note">{t('pmove.truncated')}</p>}
          <div className="table-scroll"><table className="cards">
            <caption>{t('pmove.caption')}</caption>
            <thead><tr>{(['prop.colItem', 'prop.colCase', 'pmove.colSent', 'pmove.colLast', 'pmove.colWhy'] as const)
              .map((k) => <th key={k} scope="col">{t(k)}</th>)}</tr></thead>
            <tbody>{items.map((i) => {
              const c = chip(i), found = reasons(i)
              return (
                <tr key={i.id}>
                  <td data-label={t('prop.colItem')}><strong>{i.label}</strong>
                    <div className="sub">{i.withheld ? t('pmove.withheld') : i.description}</div></td>
                  <td data-label={t('prop.colCase')}><a href={`#/firs/${i.fir_id}`}>{t('fir.title', { no: i.fir_no, year: i.fir_year })}</a>
                    <div className="sub">{i.station}</div></td>
                  <td data-label={t('pmove.colSent')}>{t.code('propPlace', i.sent_to)}
                    <div className="sub">{t('pmove.since', { date: istToday(Date.parse(i.out_since)), n: i.days_out })}</div></td>
                  <td data-label={t('pmove.colLast')}>{istToday(Date.parse(i.moved_at))}
                    {i.received_by && <div className="sub">{t('pmove.received', { name: i.received_by })}</div>}
                    {i.location && <div className="sub">{i.location}{i.purpose ? ` · ${i.purpose}` : ''}</div>}
                    {i.place !== i.sent_to && <div className="sub">{t('pmove.lastPlace', { place: i.place ? t.code('propPlace', i.place) : t('propStatus.not_stated') })}</div>}</td>
                  <td data-label={t('pmove.colWhy')}><span className={`chip ${c}`}>{t(CHIP_TEXT[c])}</span>
                    {found.map((r) => <div key={r.key} className="sub">{t(`pmove.reason.${r.key}`, { n: r.days })}</div>)}</td>
                </tr>
              )
            })}</tbody>
          </table></div>
        </>
      ))}
      {data && <p className="sub"><a href="#/property">{t('pmove.openRegister')}</a></p>}
    </>
  )
}
