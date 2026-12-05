import { useEffect, useState } from 'react'
import { useLoad } from './useLoad'
import { useT } from './i18n'
import { byRisk, caseChip, stationChip, type AtRisk, type District } from './districtView'

const CHIP_TEXT = { 'c-crit': 'chip.critical', 'c-warn': 'chip.action', 'c-info': 'chip.upcoming' } as const
/** A count's cell: right-aligned figures; a nought quieter; a count that asks for action in its colour (always with its figure). */
const num = (n: number, flag?: string) => `num${n === 0 ? ' zero' : flag ? ` ${flag}` : ''}`

/**
 * The district view (plan section 10, screen 7): the stations of the officer's reach with their open cases by nearest
 * deadline, then the cases due within three weeks or overdue with their open readiness gaps, read again every five
 * minutes (the readiness check is worked out case by case). Numbers, FIR numbers and station names only. It says what
 * the files hold; it rates no officer and no station. The server decides who may open it (permission district.view).
 */
export default function DistrictView() {
  const t = useT()
  const [tick, setTick] = useState(0)
  useEffect(() => {
    const id = setInterval(() => setTick((n) => n + 1), 300_000)
    return () => clearInterval(id)
  }, [])
  const { data, error } = useLoad<District>('/district', tick)
  const stations = byRisk(Array.isArray(data?.stations) ? data.stations : [])
  const cases = Array.isArray(data?.cases) ? data.cases : []
  const kind = (c: AtRisk) => (c.kind === 'notice_reply' ? t('dist.noticeReply') : t.code('deadline', c.kind))
  const left = (n: number) => (n < 0 ? t('dash.overdue', { n: -n }) : n === 0 ? t('dash.today') : t('dash.daysLeft', { n }))

  return (
    <>
      <div className="page-head"><div>
        <h1>{t('dist.title')}</h1>
        <p className="lede">{t('dist.intro')}</p>
      </div></div>
      {error && <p role="alert">{error}</p>}
      {data && (stations.length === 0 ? <p className="empty">{t('dist.empty')}</p> : (
        <>
          <h2>{t('dist.stations')}</h2>
          <div className="table-scroll"><table className="cards stations">
            <caption className="visually-hidden">{t('dist.stations')}</caption>
            <thead><tr>{(['dist.colStation', 'dist.colOpen', 'dist.colOverdue', 'dist.colWeek', 'dist.colLater', 'dist.colNoIo', 'dist.colGaps'] as const)
              .map((k) => <th key={k} scope="col">{t(k)}</th>)}</tr></thead>
            <tbody>{stations.map((s) => {
              const c = stationChip(s)
              return (
                <tr key={s.station_id}>
                  <td data-label={t('dist.colStation')}><strong>{s.station}</strong>
                    <div><span className={`chip ${c}`}>{t(CHIP_TEXT[c])}</span></div></td>
                  <td data-label={t('dist.colOpen')} className={num(s.open_cases)}>{s.open_cases}</td>
                  <td data-label={t('dist.colOverdue')} className={num(s.overdue, 'flag-crit')}>{s.overdue}</td>
                  <td data-label={t('dist.colWeek')} className={num(s.due_7)}>{s.due_7}</td>
                  <td data-label={t('dist.colLater')} className={num(s.due_later)}>{s.due_later}</td>
                  <td data-label={t('dist.colNoIo')} className={num(s.without_io, 'flag-warn')}>{s.without_io}</td>
                  <td data-label={t('dist.colGaps')} className="gap-count">{s.open_gaps > 0 ? <strong>{t('dist.gaps', { gaps: s.open_gaps, cases: s.cases_with_gaps })}</strong> : t('sup.noGaps')}</td>
                </tr>
              )
            })}</tbody>
          </table></div>
          <h2>{t('dist.cases')}</h2>
          {data.truncated && <p className="note">{t('dist.truncated')}</p>}
          {cases.length === 0 ? <p className="empty">{t('dist.noCases')}</p> : (
            <div className="table-scroll"><table className="cards at-risk">
              <caption className="visually-hidden">{t('dist.cases')}</caption>
              <thead><tr>{(['sup.colCase', 'dist.colStation', 'sup.colDeadline', 'sup.colGaps'] as const).map((k) => <th key={k} scope="col">{t(k)}</th>)}</tr></thead>
              <tbody>{cases.map((r) => {
                const c = caseChip(r)
                return (
                  <tr key={r.fir_id}>
                    <td data-label={t('sup.colCase')}><a href={`#/firs/${r.fir_id}/readiness`}>{t('fir.title', { no: r.fir_no, year: r.fir_year })}</a>
                      <div><span className={`chip ${c}`}>{t(CHIP_TEXT[c])}</span></div></td>
                    <td data-label={t('dist.colStation')}>{r.station}</td>
                    <td data-label={t('sup.colDeadline')}>{kind(r)}<div className={r.days_left < 0 ? 'sub late' : 'sub'}>{r.due_on} · {left(r.days_left)}</div></td>
                    <td data-label={t('sup.colGaps')}>{r.open_gaps > 0 ? <span className="chip c-crit">{r.open_gaps}</span> : t('sup.noGaps')}</td>
                  </tr>
                )
              })}</tbody>
            </table></div>
          )}
        </>
      ))}
    </>
  )
}
