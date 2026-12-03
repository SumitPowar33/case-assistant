import { useEffect, useState } from 'react'
import { send } from './api'
import { fmt } from './formats'
import { useLoad } from './useLoad'
import { useT } from './i18n'
import { byAddressee, chip, type LateNotice } from './noticeTracker'

/**
 * The notice reply tracker (plan section 10, screen 4): every notice asking for documents in the officer's cases that is
 * past its reply date, by the bank or telecom company it went to, read again every minute. No item asked for is shown
 * (items often hold account or phone numbers), only how many are still missing. "Draft a follow-up" writes a draft
 * follow-up notice from the notice's own record, by the app and not the AI; the officer reads, signs and sends it on the
 * case's Notices part.
 */
export default function NoticeReplies() {
  const t = useT()
  const [tick, setTick] = useState(0)
  const [busy, setBusy] = useState<string>()
  const [note, setNote] = useState<{ id: string; text: string; ok: boolean }>()
  useEffect(() => {
    const id = setInterval(() => setTick((n) => n + 1), 60_000)
    return () => clearInterval(id)
  }, [])
  const { data, error } = useLoad<LateNotice[]>('/notice-replies', tick)
  const groups = byAddressee(Array.isArray(data) ? data : [])

  async function followUp(n: LateNotice) {
    setBusy(n.notice_id); setNote(undefined)
    try {
      await send(`/notice-replies/${n.notice_id}/follow-up`, 'POST', {})
      setNote({ id: n.notice_id, text: t('replies.drafted'), ok: true })
      setTick((x) => x + 1)
    } catch (err) { setNote({ id: n.notice_id, text: (err as Error).message, ok: false }) }
    setBusy(undefined)
  }

  const chase = (n: LateNotice) => {
    const link = <a href={`#/firs/${n.fir_id}/notices`}>{t('replies.open')}</a>
    if (n.follow_up_status === 'draft') return <>{t('replies.draftWaiting')}<div className="sub">{link}</div></>
    if (n.follow_up_id) return <>{t('replies.followSent', { time: fmt(n.follow_up_sent_at ?? '') })}<div className="sub">{t.code('notice.status', n.follow_up_status ?? '')} · {link}</div></>
    return <button type="button" onClick={() => followUp(n)} disabled={busy !== undefined}>{t(busy === n.notice_id ? 'replies.drafting' : 'replies.followUp')}</button>
  }

  return (
    <>
      <div className="page-head"><div>
        <h1>{t('replies.title')}</h1>
        <p className="lede">{t('replies.intro')}</p>
      </div></div>
      {error && <p role="alert">{error}</p>}
      {data && (groups.length === 0 ? <p className="empty card">{t('replies.empty')}</p> : groups.map((g) => (
        <section key={g.key} aria-label={g.addressee} className="late-group">
          <h2>{g.addressee}</h2>
          <p className="sub">{t('replies.groupLine', { n: g.rows.length, days: g.oldest })}</p>
          <div className="table-scroll"><table className="cards replies">
            <caption className="visually-hidden">{t('replies.caption', { addressee: g.addressee, n: g.rows.length })}</caption>
            <thead><tr>
              <th scope="col">{t('replies.colCase')}</th><th scope="col">{t('replies.colNotice')}</th>
              <th scope="col">{t('replies.colReply')}</th><th scope="col">{t('replies.colFollow')}</th>
            </tr></thead>
            <tbody>{g.rows.map((n) => {
              const c = chip(n)
              return (
                <tr key={n.notice_id}>
                  <td data-label={t('replies.colCase')}><a href={`#/firs/${n.fir_id}/notices`}><strong>{t('fir.title', { no: n.fir_no, year: n.fir_year })}</strong></a>
                    <div className="sub">{n.station}</div></td>
                  <td data-label={t('replies.colNotice')}>{t.code('notice.kind', n.kind)} · {t('replies.sent', { time: fmt(n.issued_at) })}
                    <div className="sub">{t('replies.due', { date: n.reply_due_on })}</div>
                    <div className="late-by"><span className={`chip ${c}`}>{t(c === 'c-crit' ? 'chip.critical' : 'chip.action')}</span> {t('replies.daysLate', { n: n.days_late })}</div></td>
                  <td data-label={t('replies.colReply')}>{t.code('notice.status', n.status)}
                    {n.replies > 0 && n.last_reply_at && <div className="sub">{t('replies.lastReply', { n: n.replies, time: fmt(n.last_reply_at) })}</div>}
                    {n.items_asked > 0 && <div className="sub">{t('replies.missing', { n: n.items_missing, of: n.items_asked })}</div>}</td>
                  <td data-label={t('replies.colFollow')}>{chase(n)}
                    {note?.id === n.notice_id && <p role={note.ok ? 'status' : 'alert'} className="sub">{note.text}</p>}</td>
                </tr>
              )
            })}</tbody>
          </table></div>
        </section>
      )))}
    </>
  )
}
