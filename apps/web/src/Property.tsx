import { useState } from 'react'
import CustodyLog from './CustodyLog'
import { istToday } from './formats'
import { useLoad } from './useLoad'
import { useT } from './i18n'

type Item = {
  id: string; fir_id: string; fir_no: number; fir_year: number; label: string; description: string | null; withheld: boolean; station: string
  moved_at: string | null; location: string | null; place: string | null; seal_intact: boolean | null; status: string; court_date?: string | null
}
type Register = { items: Item[]; counts: Record<string, number>; truncated: boolean }

const STATUS_CHIP: Record<string, string> = { in_malkhana: 'c-ok', out: 'c-info', released: 'c-neu', other: 'c-neu', not_stated: 'c-warn', not_logged: 'c-warn' }

/**
 * The seizure memo as paper (BNSS 106, court format of docs/DESIGN.md "Printed papers"): numbered paragraphs from the register
 * (item, description, where it is now), then the signature lines of the seizing officer and two witnesses (BNSS 105 asks for
 * a recording; the witnesses sign the memo as police practice). A withheld description (protected case) stays withheld.
 */
function SeizurePaper({ item }: { item: Item }) {
  const t = useT()
  return (
    <section className="print-copy" aria-label={t('seize.label')}>
      <h3>{t('seize.title')}</h3>
      <p>{t('fir.title', { no: item.fir_no, year: item.fir_year })} · {item.station}</p>
      <ol>
        <li>{t('seize.item', { label: item.label })}</li>
        <li>{t('seize.desc', { description: item.withheld ? t('common.withheld') : (item.description ?? '—') })}</li>
        {item.location && <li>{t('seize.where', { location: item.location })}</li>}
      </ol>
      <p>{t('seize.sign')}</p>
      <button type="button" className="no-print" onClick={() => window.print()}>{t('seize.print')}</button>
    </section>
  )
}

/** The picked item: its case, the seizure memo as paper, and its hand-over log with the form for the next one. */
function Movements({ item, onSaved }: { item: Item; onSaved: () => void }) {
  const t = useT()
  const [paper, setPaper] = useState(false)
  return (
    <section aria-labelledby="prop-moves">
      <h2 id="prop-moves">{t('prop.moves', { label: item.label })}</h2>
      <p><a href={`#/firs/${item.fir_id}/evidence`}>{t('prop.openCase', { no: item.fir_no, year: item.fir_year })}</a></p>
      <p><button type="button" onClick={() => setPaper(true)}>{t('seize.show')}</button></p>
      {paper && <SeizurePaper item={item} />}
      <CustodyLog firId={item.fir_id} itemId={item.id} label={item.label} onSaved={onSaved} />
    </section>
  )
}

/**
 * Case property register (design board 15): the seized physical items of the cases the person may open, with where each
 * is now by its newest hand-over, and the hand-over log of the item picked. The QR label and scanning of the board are
 * not built (no scanner or label printer yet); an item is picked from the list. Counts are of the list, not a mark on anyone.
 */
export default function Property() {
  const t = useT()
  const [version, setVersion] = useState(0)
  const [picked, setPicked] = useState<string | null>(null)
  const { data, error } = useLoad<Register>('/property', version)
  if (error) return <p role="alert">{error}</p>
  if (!data) return <p>{t('common.loading')}</p>
  const items = Array.isArray(data.items) ? data.items : []
  const item = items.find((i) => i.id === picked)
  return (
    <>
      <h1>{t('prop.title')}</h1>
      <p className="lede">{t('prop.intro')}</p>
      <p>
        <span className="chip c-ok">{t('prop.countIn', { n: data.counts?.in_malkhana ?? 0 })}</span>{' '}
        <span className="chip c-info">{t('prop.countOut', { n: data.counts?.out ?? 0 })}</span>{' '}
        <span className="chip c-neu">{t('prop.countReleased', { n: data.counts?.released ?? 0 })}</span>
        {(data.counts?.due_in_court ?? 0) > 0 && <>{' '}<span className="chip c-warn">{t('prop.countCourt', { n: data.counts.due_in_court })}</span></>}
      </p>
      {data.truncated && <p className="note">{t('prop.truncated')}</p>}
      {items.length === 0 ? <p>{t('prop.none')}</p> : (
        <div className="table-scroll"><table className="cards">
          <caption>{t('prop.caption')}</caption>
          <thead><tr>{(['Item', 'Case', 'Place', 'Status'] as const).map((c) => <th key={c} scope="col">{t(`prop.col${c}`)}</th>)}</tr></thead>
          <tbody>{items.map((i) => (
            <tr key={i.id}>
              <td data-label={t('prop.colItem')}><button type="button" className="btn" aria-pressed={i.id === picked} onClick={() => setPicked(i.id)}>{i.label}</button>
                <div className="sub">{i.withheld ? t('common.withheld') : i.description}</div></td>
              <td data-label={t('prop.colCase')}>{t('fir.title', { no: i.fir_no, year: i.fir_year })}<div className="sub">{i.station}</div></td>
              <td data-label={t('prop.colPlace')}>{i.moved_at ? <>{i.location}<div className="sub">{istToday(Date.parse(i.moved_at))}</div></> : '—'}
                {i.seal_intact === false && <div><span className="chip c-crit">{t('prop.sealBroken')}</span></div>}</td>
              <td data-label={t('prop.colStatus')}><span className={`chip ${STATUS_CHIP[i.status] ?? 'c-neu'}`}>{t.code('propStatus', i.status)}</span>
                {i.court_date && <div><span className="chip c-warn">{t('prop.courtOn', { date: i.court_date })}</span></div>}</td>
            </tr>
          ))}</tbody>
        </table></div>
      )}
      {item && <Movements key={item.id} item={item} onSaved={() => setVersion((n) => n + 1)} />}
    </>
  )
}
