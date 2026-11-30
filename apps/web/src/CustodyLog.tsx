import { useState } from 'react'
import { send } from './api'
import { istIso, istMinute } from './formats'
import { useLoad } from './useLoad'
import { useT } from './i18n'

type Move = { at: string; handed_by: string; received_by: string; location: string; purpose: string; seal_intact: boolean; place: string | null }

const PLACES = ['malkhana', 'lab', 'court', 'owner', 'other'] as const

/**
 * The hand-overs of one item, oldest first, and the form that adds the next one (the log only grows, V1 and V43). Used on
 * the property register for physical items and on a case's Evidence part for every item: the final report prints the
 * custody of electronic devices (BNSS 193(3)(i)(i)), which are not on the register.
 */
export default function CustodyLog({ firId, itemId, label, onSaved }: { firId: string; itemId: string; label: string; onSaved?: () => void }) {
  const t = useT()
  const [version, setVersion] = useState(0)
  const [error, setError] = useState('')
  const { data, error: loadError } = useLoad<Move[]>(`/firs/${firId}/evidence/${itemId}/custody`, version)
  async function save(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault()
    setError('')
    const form = e.currentTarget, f = new FormData(form)
    const v = (k: string) => String(f.get(k) ?? '').trim()
    try {
      await send(`/firs/${firId}/evidence/${itemId}/custody`, 'POST', {
        at: v('at') ? istIso(v('at')) : new Date().toISOString(), handedBy: v('handedBy'), receivedBy: v('receivedBy'), location: v('location'),
        purpose: v('purpose'), sealIntact: f.get('sealIntact') === 'on', place: v('place'),
      })
      form.reset()
      setVersion((n) => n + 1)
      onSaved?.()
    } catch (err) { setError((err as Error).message) }
  }
  const moves = Array.isArray(data) ? data : []
  return (
    <>
      {loadError ? <p role="alert">{loadError}</p> : moves.length === 0 ? <p>{t('common.noneYet')}</p> : (
        <div className="table-scroll"><table className="cards">
          <caption>{t('prop.moves', { label })}</caption>
          <thead><tr>{(['When', 'From', 'To', 'Where', 'Why', 'Seal'] as const).map((c) => <th key={c} scope="col">{t(`prop.col${c}`)}</th>)}</tr></thead>
          <tbody>{moves.map((m, i) => (
            <tr key={i}>
              <td data-label={t('prop.colWhen')}>{istMinute(m.at)} IST</td><td data-label={t('prop.colFrom')}>{m.handed_by}</td><td data-label={t('prop.colTo')}>{m.received_by}</td>
              <td data-label={t('prop.colWhere')}>{m.location}{m.place ? <div className="sub">{t.code('propPlace', m.place)}</div> : null}</td><td data-label={t('prop.colWhy')}>{m.purpose}</td>
              <td data-label={t('prop.colSeal')}>{m.seal_intact ? t('prop.sealOk') : <span className="chip c-crit">{t('prop.sealBroken')}</span>}</td>
            </tr>
          ))}</tbody>
        </table></div>
      )}
      {error && <p role="alert">{error}</p>}
      <form className="record-form" onSubmit={(e) => void save(e)}>
        <h3>{t('prop.record')}</h3>
        <label>{t('prop.when')} <input name="at" type="datetime-local" /></label>
        <label>{t('prop.colFrom')} <input name="handedBy" required maxLength={120} /></label>
        <label>{t('prop.colTo')} <input name="receivedBy" required maxLength={120} /></label>
        <label>{t('prop.colWhere')} <input name="location" required maxLength={200} /></label>
        <label>{t('prop.place')} <select name="place" defaultValue="malkhana">
          {PLACES.map((p) => <option key={p} value={p}>{t.code('propPlace', p)}</option>)}
        </select></label>
        <label>{t('prop.colWhy')} <input name="purpose" required maxLength={200} /></label>
        <label><input name="sealIntact" type="checkbox" defaultChecked /> {t('prop.sealOk')}</label>
        <button type="submit">{t('prop.save')}</button>
      </form>
    </>
  )
}
