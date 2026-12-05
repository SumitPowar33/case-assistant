import { useRef, useState } from 'react'
import { fmt } from './formats'
import { useT } from './i18n'

export type Marked = { exclusion_id: string; passage: string; recorded_at: string; recorded_by_name: string }

/**
 * For one standing request on a statement with a checked English translation (V80): the words of the translation marked
 * as saying the same, and the form to mark more. The server takes them out of every copy; the translation is never changed.
 */
export default function TranslationWords({ translation, marked, onMark }: { translation: string; marked: Marked[]; onMark: (passage: string) => Promise<string> }) {
  const t = useT()
  const [passage, setPassage] = useState('')
  const [refused, setRefused] = useState('')
  const said = useRef<HTMLTextAreaElement>(null)
  return (
    <>
      {!marked.length && <p><span className="chip c-warn">{t('copies.trUnmarked')}</span></p>}
      {marked.map((m) => <div key={m.passage}>
        <p className="note">{t('copies.trMarkedBy', { name: m.recorded_by_name, date: fmt(m.recorded_at) })}</p>
        <blockquote lang="en">{m.passage}</blockquote>
      </div>)}
      <details>
        <summary>{t('copies.trMark')}</summary>
        {/* the open form covers the page as a side panel, so it closes once the words are kept */}
        <form className="record-form" onSubmit={(e) => {
          e.preventDefault()
          const panel = e.currentTarget.closest('details')!
          setRefused('')
          void onMark(passage).then((why) => { setRefused(why); if (!why) { setPassage(''); panel.open = false } })
        }}>
          <label>{t('copies.trAsKept')}<textarea ref={said} readOnly rows={6} lang="en" value={translation} /></label>
          <button type="button" onClick={() => { const box = said.current!; setPassage(box.value.slice(box.selectionStart, box.selectionEnd)) }}>{t('copies.useSelected')}</button>
          <label>{t('copies.trPassage')}<textarea required rows={3} lang="en" value={passage} onChange={(e) => setPassage(e.target.value)} /></label>
          {refused && <p role="alert">{refused}</p>}
          <button type="submit">{t('copies.trSave')}</button>
        </form>
      </details>
    </>
  )
}
