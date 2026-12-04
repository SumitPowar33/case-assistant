import { useEffect, useState } from 'react'
import { useLoad } from './useLoad'
import { useT } from './i18n'
import { byDay, chip, roster, type Calendar, type Hearing } from './courtCalendar'

const CHIP_TEXT = { 'c-crit': 'chip.critical', 'c-warn': 'chip.action', 'c-info': 'chip.upcoming' } as const

/**
 * The court calendar (plan section 10, screen 5): the court dates of the officer's cases for the next 30 days, day by
 * day, with the case's investigating officer, how many witnesses are not yet served and what the duty roster has for
 * that officer that day, read again every minute. No witness is named here (the names are on the Court screen). The
 * screen only points out a clash; who attends court is for the officer in charge to decide on the roster.
 */
export default function CourtCalendar() {
  const t = useT()
  const [tick, setTick] = useState(0)
  useEffect(() => {
    const id = setInterval(() => setTick((n) => n + 1), 60_000)
    return () => clearInterval(id)
  }, [])
  const { data, error } = useLoad<Calendar>('/court-calendar', tick)
  const days = byDay(Array.isArray(data?.hearings) ? data.hearings : [])

  const duties = (h: Hearing) => h.duties.map((d) => d.kind === 'duty'
    ? `${t.code('roster.shift', d.shift ?? '')}, ${t.code('roster.post', d.post ?? '')}` : t.code('roster.kind', d.kind)).join('; ')

  return (
    <>
      <div className="page-head"><div>
        <h1>{t('cal.title')}</h1>
        <p className="lede">{t('cal.intro')}</p>
      </div>{data && <a className="head-link" href="#/court">{t('cal.openCourt')}</a>}</div>
      {error && <p role="alert">{error}</p>}
      {data && (days.length === 0 ? <p className="empty card">{t('cal.empty', { days: data.days })}</p> : days.map((d) => (
        <section key={d.date} aria-label={d.date} className={`court-day${d.days_away === 0 ? ' today' : ''}`}>
          <h2>{d.date} <span className="sub">{d.days_away === 0 ? t('cal.today') : t('cal.inDays', { n: d.days_away })}</span></h2>
          <div className="table-scroll"><table className="cards court-days">
            <caption className="visually-hidden">{t('cal.caption', { date: d.date, n: d.rows.length })}</caption>
            <thead><tr>
              <th scope="col">{t('cal.colCase')}</th><th scope="col">{t('court.colStep')}</th>
              <th scope="col">{t('cal.colOfficer')}</th><th scope="col">{t('court.colSummons')}</th><th scope="col">{t('cal.colRoster')}</th>
            </tr></thead>
            <tbody>{d.rows.map((h) => {
              const c = chip(h), r = roster(h), flag = c === 'c-info' ? '' : ` flag-${c.slice(2)}`
              return (
                <tr key={h.event_id}>
                  <td data-label={t('cal.colCase')}><a href={`#/firs/${h.fir_id}`}><strong>{t('fir.title', { no: h.fir_no, year: h.fir_year })}</strong></a>
                    <div className="sub">{h.station}</div>
                    <div className="row-chip"><span className={`chip ${c}`}>{t(CHIP_TEXT[c])}</span></div></td>
                  <td data-label={t('court.colStep')}>{t.code('courtKind', h.kind)}
                    {h.court && <div className="sub">{h.court}{h.case_no ? ` · ${h.case_no}` : ''}</div>}</td>
                  <td data-label={t('cal.colOfficer')}>{h.io_name ? `${h.io_name}${h.io_rank ? ` (${h.io_rank})` : ''}` : t('cal.noIo')}</td>
                  <td data-label={t('court.colSummons')}>{h.summons_total === 0 ? t('cal.noSummons')
                    : h.summons_open > 0 ? <span className={`state${flag}`}>{t('cal.summonsOpen', { n: h.summons_open, of: h.summons_total })}</span>
                      : t('cal.summonsDone', { of: h.summons_total })}</td>
                  <td data-label={t('cal.colRoster')}><span className={`state${r === 'court' || r === 'unknown' ? '' : flag}`}>{t.code('cal.roster', r)}</span>
                    {h.duties.length > 0 && <div className="sub">{duties(h)}</div>}
                    {(r === 'off' || r === 'elsewhere' || r === 'none') && <div className="sub to-roster"><a href="#/roster">{t('cal.openRoster')}</a></div>}</td>
                </tr>
              )
            })}</tbody>
          </table></div>
        </section>
      )))}
    </>
  )
}
