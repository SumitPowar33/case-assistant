// @vitest-environment jsdom
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import AccusedCopies from './AccusedCopies'
import CourtPaper from './CourtPaper'
import FirCopy from './FirCopy'
import { setSession } from './api'

// Fictional data only.
beforeEach(() => setSession({ token: 't', user: { id: 'u1', username: 'si.fictional', full_name: 'SI Fictional', rank: 'SI', role: 'io', station_id: 's1' } }))
afterEach(() => { cleanup(); vi.unstubAllGlobals(); setSession(null) })

const WORDS = 'A fictional neighbour saw nothing that evening.'
const head = { fir_no: 5, fir_year: 2026, station: 'Fictional North PS', io_name: 'SI Fictional First', io_rank: 'SI', law: 'bnss', court: 'Fictional Magistrate Court' }
const standing = { id: 'x1', statement_id: 'st1', label: 'W1', statement_recorded_at: '2026-10-02T10:00:00Z', passage: WORDS, ground: 'not_relevant', reason: 'Fictional reason for the court.',
  recorded_at: '2026-10-03T10:00:00Z', recorded_by_name: 'SI Fictional First', withdrawn_reason: null, withdrawn_at: null, withdrawn_by_name: null, translation: null }
const takenBack = { ...standing, id: 'x2', passage: 'Words once asked about here.', ground: 'not_essential', withdrawn_at: '2026-10-04T10:00:00Z', withdrawn_by_name: 'Insp Fictional Head', withdrawn_reason: 'Fictional second thought.' }
const requests = { exclusions: [standing, takenBack], head, accused: [{ id: 'a1', label: 'A1', name: 'Fictional Accused' }, { id: 'a2', label: 'A2', name: null }], signed: true, namesWithheld: false,
  signedOn: '2026-10-05', given: [], translationWords: [], translated: false }
const statements = { witnesses: [], statements: [{ id: 'st1', label: 'W1', recorded_at: '2026-10-02T10:00:00Z', language: 'en', original_text: `I saw a van. ${WORDS} I went home.` }] }

const enclosures = [
  { kind: 'fir', ref: '5/2026', detail: null, on_date: '2026-10-01', state: 'ok', note: null },
  { kind: 'statement', ref: 'W1', detail: null, on_date: '2026-10-02', state: 'ok', note: null },
  { kind: 'arrest_memo', ref: 'A1', detail: null, on_date: '2026-10-03', state: 'ok', note: null },
  { kind: 'notice', ref: 'BNSS_94', detail: null, on_date: '2026-10-03', state: 'wait', note: 'no_reply' },
]
const report = { head: { fir_no: 5, fir_year: 2026, registered_at: '2026-10-01T10:00:00Z', station: 'Fictional North PS', district: 'North', state: 'National', io_name: 'SI Fictional First', io_rank: 'SI',
  sections: 'BNS 318(4)', status: 'signed', facts_text: 'Fictional facts. [withheld]', evidence_text: 'Fictional evidence.', approved_by: 'Insp Fictional Head', approved_rank: 'Inspector',
  signed_by: 'SI Fictional First', signed_rank: 'SI', signed_at: '2026-10-05T10:00:00Z', report_no: null, court: null, filed_on: null },
  people: [], property: [], enclosures, custody: [], namesWithheld: false }
const firPaper = { withheld: false, complaint: null, informants: [], head: { fir_no: 5, fir_year: 2026, registered_at: '2026-10-01T10:00:00Z', information_received_at: '2026-10-01T09:00:00Z', gd_entry_no: 'GD-7', is_zero_fir: false,
  outside_limits_place: null, occurrence_known: false, occurrence_from: null, occurrence_to: null, occurrence_place: 'Fictional Market Road', contents_original: 'Fictional information as given', contents_language: 'en',
  action_taken: 'investigate', action_reason: null, station: 'Fictional North PS', district: 'North', state: 'National', io_name: null, io_rank: null, law: 'bnss', sections: 'BNS 318(4)', later_sections: 0 } }
const copy = { accused: { label: 'A1', name: 'Fictional Accused' }, head: { fir_no: 5, fir_year: 2026, station: 'Fictional North PS', law: 'bnss' }, withheld: false, report, fir: firPaper,
  statements: [{ label: 'W1', name: 'Fictional Witness', recorded_at: '2026-10-02T10:00:00Z', recorded_by_name: 'SI Fictional First', language: 'mr', text: 'I saw a van. [withheld] I went home.',
    translation: null, translation_checked_at: null, translation_checked_by_name: null }],
  enclosures, laterStatements: 2, withheldParts: 1, alsoWithheldIn: ['report', 'fir', 'W2'], translationUnmarked: [], translationsLeftOut: [] }

type Call = { url: string; method: string; body: unknown }
function stub(over: Record<string, unknown> = {}, fail: Record<string, string> = {}) {
  const calls: Call[] = []
  const answers: Record<string, unknown> = { '/final-report/exclusions': requests, '/statements': statements, '/final-report/copies/a1': copy, '/final-report/print': report, '/copy': firPaper, ...over }
  vi.stubGlobal('fetch', vi.fn(async (url: string, init?: RequestInit) => {
    const path = url.replace('/api/firs/f1', ''), method = init?.method ?? 'GET'
    calls.push({ url: path, method, body: init?.body ? JSON.parse(init.body as string) : null })
    if (path in fail) return { ok: false, status: 409, json: async () => ({ error: fail[path] }) }
    return { ok: true, status: 200, json: async () => (method === 'GET' ? answers[path] : { id: 'n1' }) }
  }))
  vi.stubGlobal('print', vi.fn())
  return calls
}
const click = (name: string | RegExp) => fireEvent.click(screen.getByRole('button', { name }))
const open = async () => { click('Open the copies and the parts left out'); await screen.findByText('Parts asked to be left out') }

test('nothing is read until the officer opens it; each request shows its words, ground and reason, and what was taken back', async () => {
  const calls = stub()
  render(<AccusedCopies firId="f1" />)
  expect(calls).toEqual([])
  await open()
  expect(calls.map((c) => c.url)).toEqual(['/final-report/exclusions'])
  const text = document.body.textContent!
  for (const part of ['Copies: BNSS 193(8), 230. Leaving out a part: BNSS 193(7).', WORDS, 'Left out of the copies', 'Taken back by Insp Fictional Head', 'Fictional second thought.',
    'Not relevant to the subject matter of the proceedings. Fictional reason for the court.', 'in the public interest', 'Asked by SI Fictional First']) expect(text).toContain(part)
  expect(screen.getByRole('button', { name: 'Prepare the copy for A1 Fictional Accused' })).toBeTruthy()
  expect(screen.getByRole('button', { name: 'Prepare the copy for A2' })).toBeTruthy()
  expect(screen.queryByRole('article')).toBeNull()
})

test('a part is chosen from the statement as kept and sent word for word; the list is read again', async () => {
  const calls = stub()
  const changed = vi.fn()
  render(<AccusedCopies firId="f1" onChanged={changed} />)
  await open()
  click('Show the note to the Magistrate')
  click('Ask to leave out a part')
  const select = await screen.findByLabelText('Statement') as HTMLSelectElement
  expect((screen.getByRole('button', { name: 'Keep this request' }) as HTMLButtonElement).disabled).toBe(true)
  fireEvent.change(select, { target: { value: 'st1' } })
  const kept = screen.getByLabelText('The statement as kept (select the words)') as HTMLTextAreaElement
  expect(kept.readOnly).toBe(true)
  const from = kept.value.indexOf(WORDS)
  kept.setSelectionRange(from, from + WORDS.length)
  click('Use the selected words')
  expect((screen.getByLabelText('Words to leave out (at least 10 characters, exactly as kept)') as HTMLTextAreaElement).value).toBe(WORDS)
  fireEvent.change(screen.getByLabelText('Ground'), { target: { value: 'not_essential' } })
  fireEvent.change(screen.getByLabelText('Reasons for the Magistrate'), { target: { value: 'Fictional reason of the officer.' } })
  click('Keep this request')
  await waitFor(() => expect(changed).toHaveBeenCalled())
  expect(calls.find((c) => c.method === 'POST')).toEqual({ url: '/final-report/exclusions', method: 'POST',
    body: { statementId: 'st1', passage: WORDS, ground: 'not_essential', reason: 'Fictional reason of the officer.' } })
  expect(calls.filter((c) => c.url === '/final-report/exclusions' && c.method === 'GET')).toHaveLength(2)
  // a paper made before the change is gone, and the form is closed
  expect(screen.queryByRole('article')).toBeNull()
  expect(screen.queryByLabelText('Statement')).toBeNull()
  // words typed by hand, and another statement clears them
  click('Ask to leave out a part')
  const again = await screen.findByLabelText('Statement')
  fireEvent.change(again, { target: { value: 'st1' } })
  const words = screen.getByLabelText('Words to leave out (at least 10 characters, exactly as kept)') as HTMLTextAreaElement
  fireEvent.change(words, { target: { value: 'typed by hand here' } })
  expect(words.value).toBe('typed by hand here')
  fireEvent.change(again, { target: { value: '' } })
  expect(words.value).toBe('')
})

test('a request is taken back with a reason; a refusal of the server is shown', async () => {
  const calls = stub({}, { '/final-report/exclusions/x1/withdraw': 'This request was already taken back.' })
  render(<AccusedCopies firId="f1" />)
  await open()
  fireEvent.change(screen.getByLabelText('Why it is taken back'), { target: { value: 'Fictional reason to take it back' } })
  click('Take back this request')
  // inside the form: its open side panel covers the part's own line
  const form = screen.getByLabelText('Why it is taken back').closest('form')!
  expect((await within(form).findByRole('alert')).textContent).toBe('This request was already taken back.')
  expect((screen.getByLabelText('Why it is taken back') as HTMLTextAreaElement).value).toBe('Fictional reason to take it back')
  expect(calls.find((c) => c.method === 'POST')!.body).toEqual({ reason: 'Fictional reason to take it back' })
  cleanup()
  const more = stub()
  render(<AccusedCopies firId="f1" />)
  await open()
  click('Take back this request')
  await waitFor(() => expect(more.filter((c) => c.method === 'GET')).toHaveLength(2))
  expect(more.find((c) => c.method === 'POST')!.body).toEqual({ reason: '' })
  expect(screen.queryByRole('alert')).toBeNull()
})

test('the note to the Magistrate holds the standing requests only, and prints', async () => {
  stub()
  render(<AccusedCopies firId="f1" />)
  await open()
  click('Show the note to the Magistrate')
  const note = screen.getByRole('article', { name: 'Note to the Magistrate, paper' })
  for (const part of ['Request to leave parts of statements out of the copies for the accused', 'Under BNSS 193(7)', 'Fictional Magistrate Court', WORDS, 'Fictional reason for the court.', 'SI Fictional First (SI)'])
    expect(note.textContent).toContain(part)
  expect(note.textContent).not.toContain('Words once asked about here.')
  expect(window.print).not.toHaveBeenCalled()
  fireEvent.click(within(note).getByRole('button', { name: 'Print this paper' }))
  await waitFor(() => expect(window.print).toHaveBeenCalled())
})

test('an old case cites the CrPC; no officer or court is a dash; a protected case offers no note; nothing recorded is said', async () => {
  stub({ '/final-report/exclusions': { ...requests, head: { ...head, law: 'crpc', court: null, io_name: null, io_rank: null }, exclusions: [standing] } })
  render(<AccusedCopies firId="f1" />)
  await open()
  expect(document.body.textContent).toContain('Copies: CrPC 173(7), 207. Leaving out a part: CrPC 173(6).')
  click('Show the note to the Magistrate')
  expect(screen.getByRole('article').textContent).toContain('Under CrPC 173(6)')
  expect(screen.getByRole('article').textContent).toContain('—')
  cleanup()
  stub({ '/final-report/exclusions': { ...requests, namesWithheld: true } })
  render(<AccusedCopies firId="f1" />)
  await open()
  expect(screen.queryByRole('button', { name: 'Show the note to the Magistrate' })).toBeNull()
  expect(document.body.textContent).toContain('the app prints no note')
  cleanup()
  stub({ '/final-report/exclusions': { ...requests, exclusions: [], accused: [], head: { ...head, law: 'something new' } }, '/statements': { witnesses: [], statements: [] } })
  render(<AccusedCopies firId="f1" />)
  await open()
  expect(screen.getAllByText('None yet.').length).toBe(2)
  expect(screen.queryByRole('button', { name: 'Show the note to the Magistrate' })).toBeNull()
  click('Ask to leave out a part')
  expect(await screen.findByText('No statement is recorded on this case.')).toBeTruthy()
})

test('an FIR registered before 1 July 2024: no line of the court paper or of a copy cites the new codes', async () => {
  const old = [...enclosures.filter((e) => e.kind !== 'notice'), { kind: 'medical_report', ref: null, detail: null, on_date: null, state: 'missing', note: 'no_medical' }]
  stub({ '/final-report/copies/a1': { ...copy, head: { ...copy.head, law: 'crpc' }, report: { ...report, head: { ...report.head, law: 'crpc' }, enclosures: old }, enclosures: old,
    fir: { ...firPaper, head: { ...firPaper.head, law: 'crpc' } } } })
  render(<AccusedCopies firId="f1" />)
  await open()
  click('Prepare the copy for A1 Fictional Accused')
  const paper = await screen.findByRole('article', { name: 'Copy for the accused, paper' })
  const text = paper.textContent!
  expect(text).toContain('Statement of W1 (CrPC 161)')
  expect(text).toContain('Medical examination report (CrPC 173(2)(i)(h))')
  expect(text).not.toContain('BNSS')
})

test('a copy holds its index, the report, the FIR and the statements; what the officer must check stays outside the paper', async () => {
  const calls = stub()
  render(<AccusedCopies firId="f1" />)
  await open()
  click('Prepare the copy for A1 Fictional Accused')
  const paper = await screen.findByRole('article', { name: 'Copy for the accused, paper' })
  expect(calls.map((c) => c.url)).toContain('/final-report/copies/a1')
  expect(paper.querySelector('thead')!.textContent).toBe('Copy for accused A1 · FIR 5/2026 · Fictional North PS')
  const text = paper.textContent!
  for (const part of ['Copy for the accused', 'Under BNSS 193(8), 230', 'Accused: A1 Fictional Accused', 'Where this copy says [withheld]', 'BNSS 193(7)', 'Final report (charge-sheet)',
    'Fictional facts. [withheld]', 'Fictional information as given', 'Statements of witnesses (BNSS 180(3))', 'Statement of W1 Fictional Witness', 'SI Fictional First, in MR',
    'I saw a van. [withheld] I went home.', 'Received a copy (accused or advocate), with date']) expect(text).toContain(part)
  const rows = within(paper.querySelectorAll('table table')[0] as HTMLElement).getAllByRole('row').slice(1).map((r) => [...r.querySelectorAll('td')].map((c) => c.textContent))
  expect(rows.map((r) => [r[1], r[3]])).toEqual([
    ['Final report (charge-sheet)', 'Included'], ['FIR 5/2026', 'Included'], ['Statement of W1 (BNSS 180)', 'Included'],
    ['Arrest memo of A1', 'To be attached'], [expect.stringContaining('Notice'), expect.not.stringContaining('To be attached')]])
  expect(paper.querySelector('blockquote[lang="mr"]')).toBeTruthy()
  expect(paper.querySelectorAll('.paper-next')).toHaveLength(3)
  const warning = screen.getByRole('alert')
  expect(warning.textContent).toContain('the report, the FIR, W2')
  expect(paper.contains(warning)).toBe(false)
  expect(text).not.toContain('go with a further report')
  expect(document.body.textContent).toContain('2 statement(s) recorded after the report was signed')
  expect(window.print).not.toHaveBeenCalled()
  fireEvent.click(within(paper).getByRole('button', { name: 'Print this paper' }))
  await waitFor(() => expect(window.print).toHaveBeenCalled())
})

test('on a protected case the copy is the index only', async () => {
  stub({ '/final-report/copies/a1': { ...copy, withheld: true, accused: { label: 'A1', name: null }, report: null, fir: null, laterStatements: 0, alsoWithheldIn: [],
    statements: [{ label: 'W1', name: null, recorded_at: '2026-10-02T10:00:00Z', recorded_by_name: null, language: 'mr', text: null }], enclosures: enclosures.filter((e) => e.kind !== 'fir') } })
  render(<AccusedCopies firId="f1" />)
  await open()
  click('Prepare the copy for A1 Fictional Accused')
  const paper = await screen.findByRole('article', { name: 'Copy for the accused, paper' })
  expect(paper.textContent).toContain('This copy holds the index only')
  expect(paper.textContent).not.toContain('Where this copy says')
  expect(paper.textContent).not.toContain('Statements of witnesses')
  expect(paper.querySelectorAll('.paper-next')).toHaveLength(0)
  expect(paper.textContent).toContain('As the court directs')
  expect(paper.textContent).not.toContain('Included')
  expect(screen.queryByRole('alert')).toBeNull()
  expect(document.body.textContent).not.toContain('recorded after the report was signed')
})

test('before the signature no copy is offered', async () => {
  stub({ '/final-report/exclusions': { ...requests, signed: false } })
  render(<AccusedCopies firId="f1" />)
  await open()
  expect(screen.queryByRole('button', { name: /Prepare the copy/ })).toBeNull()
  expect(document.body.textContent).toContain('once the report is signed')
})

test('a copy the server refuses leaves no paper standing, not even an earlier one', async () => {
  stub({}, { '/final-report/copies/a2': 'refused' })
  render(<AccusedCopies firId="f1" />)
  await open()
  click('Prepare the copy for A1 Fictional Accused')
  await screen.findByRole('article')
  click('Prepare the copy for A2')
  expect((await screen.findByRole('alert')).textContent).toBe('The server answered 409 for /firs/f1/final-report/copies/a2')
  expect(screen.queryByRole('article')).toBeNull()
})

test('only one paper stands on the page, so an accused is never handed the court paper with the copy', async () => {
  stub()
  render(<><CourtPaper firId="f1" /><AccusedCopies firId="f1" /><FirCopy firId="f1" /></>)
  await open()
  const papers = () => screen.queryAllByRole('article').map((a) => a.getAttribute('aria-label'))
  click('Print for the court')
  await waitFor(() => expect(papers()).toEqual(['Final report (charge-sheet)']))
  click('Prepare the copy for A1 Fictional Accused')
  await waitFor(() => expect(papers()).toEqual(['Copy for the accused, paper']))
  click('Show the note to the Magistrate')
  expect(papers()).toEqual(['Note to the Magistrate, paper'])
  click('Show the FIR as paper')
  await waitFor(() => expect(papers()).toEqual(['First information report, paper copy']))
  click('Print for the court')
  await waitFor(() => expect(papers()).toEqual(['Final report (charge-sheet)']))
})

test('what the record does not hold is left blank, never "null", in the list, the note and a copy', async () => {
  const bare = { ...takenBack, withdrawn_by_name: null, withdrawn_reason: null }
  stub({ '/final-report/exclusions': { ...requests, exclusions: [standing, bare], head: { ...head, io_rank: null }, accused: [{ id: 'a1', label: null, name: 'Fictional Accused' }] },
    '/statements': { witnesses: [], statements: [{ ...statements.statements[0], label: null }] },
    '/final-report/copies/a1': { ...copy, accused: { label: null, name: null }, head: { ...copy.head, law: 'something new' }, report: { ...report, head: { ...report.head, signed_at: null }, enclosures: [{ kind: 'statement', ref: null, detail: null, on_date: null, state: 'ok', note: null }] }, fir: null,
      statements: [{ ...copy.statements[0], label: null, name: null, recorded_by_name: null, translation: 'A fictional translation.', translation_checked_at: '2026-10-04T10:00:00Z', translation_checked_by_name: null }],
      enclosures: [{ kind: 'notice', ref: 'BNSS_94', detail: null, on_date: null, state: 'wait', note: null }], laterStatements: 0, alsoWithheldIn: [] } })
  render(<AccusedCopies firId="f1" />)
  await open()
  click('Show the note to the Magistrate')
  expect(screen.getByRole('article').textContent).toContain('SI Fictional First (—)')
  click('Ask to leave out a part')
  expect((await screen.findByRole('option', { name: /statement of/ })).textContent).toMatch(/^, statement of/)
  click('Prepare the copy for Fictional Accused')
  const paper = await screen.findByRole('article', { name: 'Copy for the accused, paper' })
  expect(paper.textContent).toContain('Under BNSS 193(8), 230')
  expect(paper.textContent).toContain('Statement of , recorded')
  expect(paper.textContent).toContain('English translation, checked by ,')
  expect(paper.textContent).toContain('English translation of the statement of ')
  expect(paper.textContent).toContain('Statement of  (BNSS 180)')   // the report's own index, for a witness with no label
  expect(paper.textContent).not.toMatch(/null|undefined/)
  expect(document.body.textContent).not.toMatch(/null|undefined/)
})


test('printing reads the paper again first, so words asked to be left out in another window are never printed', async () => {
  const answers: Record<string, unknown> = {}
  const calls = stub(answers)
  render(<AccusedCopies firId="f1" />)
  await open()
  click('Prepare the copy for A1 Fictional Accused')
  const paper = await screen.findByRole('article', { name: 'Copy for the accused, paper' })
  expect(paper.textContent).toContain('I saw a van.')
  // meanwhile, in another window, more words were asked to be left out
  vi.stubGlobal('fetch', vi.fn(async (url: string) => {
    calls.push({ url: url.replace('/api/firs/f1', ''), method: 'GET', body: null })
    return { ok: true, status: 200, json: async () => ({ ...copy, statements: [{ ...copy.statements[0], text: '[withheld] I went home.' }] }) }
  }))
  fireEvent.click(within(paper).getByRole('button', { name: 'Print this paper' }))
  await waitFor(() => expect(window.print).toHaveBeenCalled())
  const printed = screen.getByRole('article', { name: 'Copy for the accused, paper' }).textContent!
  expect(printed).toContain('[withheld] I went home.')
  expect(printed).not.toContain('I saw a van.')
  expect(calls.filter((c) => c.url === '/final-report/copies/a1')).toHaveLength(2)
})

test('a copy the server no longer gives is not printed', async () => {
  stub()
  render(<AccusedCopies firId="f1" />)
  await open()
  click('Prepare the copy for A1 Fictional Accused')
  const paper = await screen.findByRole('article', { name: 'Copy for the accused, paper' })
  vi.stubGlobal('fetch', vi.fn(async () => ({ ok: false, status: 404, json: async () => ({ error: 'Not found.' }) })))
  fireEvent.click(within(paper).getByRole('button', { name: 'Print this paper' }))
  expect((await screen.findByRole('alert')).textContent).toBeTruthy()
  expect(screen.queryByRole('article')).toBeNull()
  expect(window.print).not.toHaveBeenCalled()
})

test('the note to the Magistrate is read again before it prints; with every request taken back nothing prints', async () => {
  stub()
  render(<AccusedCopies firId="f1" />)
  await open()
  click('Show the note to the Magistrate')
  stub({ '/final-report/exclusions': { ...requests, exclusions: [{ ...standing, passage: 'Newer words asked in another window.' }] } })
  click('Print this paper')
  await waitFor(() => expect(window.print).toHaveBeenCalled())
  expect(screen.getByRole('article').textContent).toContain('Newer words asked in another window.')
  expect(screen.getByRole('article').textContent).not.toContain(WORDS)
  stub({ '/final-report/exclusions': { ...requests, exclusions: [takenBack] } })
  click('Print this paper')
  await waitFor(() => expect(screen.queryByRole('article')).toBeNull())
  expect(window.print).not.toHaveBeenCalled()
})

const ENGLISH = 'I saw a vehicle. A neighbour saw nothing at all that night. I went back.'
const SAYS = 'A neighbour saw nothing at all that night.'
const translated = { ...requests, translated: true, exclusions: [{ ...standing, translation: ENGLISH }, { ...takenBack, translation: ENGLISH }] }

test('words of the checked translation are marked for a standing request, from a selection, and sent word for word', async () => {
  const calls = stub({ '/final-report/exclusions': translated })
  const changed = vi.fn()
  render(<AccusedCopies firId="f1" onChanged={changed} />)
  await open()
  // only the standing request asks for it
  expect(screen.getAllByText('Not yet marked in the English translation')).toHaveLength(1)
  const kept = screen.getByLabelText('The checked translation (select the words)') as HTMLTextAreaElement
  expect(kept.readOnly).toBe(true)
  const from = ENGLISH.indexOf(SAYS)
  kept.setSelectionRange(from, from + SAYS.length)
  click('Use the selected words')
  const words = screen.getByLabelText('Words of the translation that say the same (at least 10 characters, exactly as kept)') as HTMLTextAreaElement
  expect(words.value).toBe(SAYS)
  words.closest('details')!.open = true
  click('Keep these words of the translation')
  await waitFor(() => expect(changed).toHaveBeenCalled())
  expect(calls.find((c) => c.method === 'POST')).toEqual({ url: '/final-report/exclusions/x1/translation', method: 'POST', body: { passage: SAYS } })
  await waitFor(() => expect(words.value).toBe(''))
  expect(words.closest('details')!.open).toBe(false)   // the side panel no longer covers the page
})

test('a refused marking keeps the typed words and shows why', async () => {
  stub({ '/final-report/exclusions': translated }, { '/final-report/exclusions/x1/translation': 'These words of the translation are already marked.' })
  render(<AccusedCopies firId="f1" />)
  await open()
  const words = screen.getByLabelText('Words of the translation that say the same (at least 10 characters, exactly as kept)') as HTMLTextAreaElement
  fireEvent.change(words, { target: { value: SAYS } })
  words.closest('details')!.open = true
  click('Keep these words of the translation')
  const why = await screen.findByRole('alert')
  expect(why.textContent).toBe('These words of the translation are already marked.')
  expect(why.closest('form')).toBe(words.closest('form'))   // the open side panel covers the rest of the page
  expect(words.closest('details')!.open).toBe(true)
  expect(words.value).toBe(SAYS)
  // sent again and kept, the line is gone
  stub({ '/final-report/exclusions': translated })
  click('Keep these words of the translation')
  await waitFor(() => expect(words.value).toBe(''))
  expect(screen.queryByRole('alert')).toBeNull()
})

test('marked words are shown with the request and in the note to the Magistrate', async () => {
  stub({ '/final-report/exclusions': { ...translated, translationWords: [{ exclusion_id: 'x1', passage: SAYS, recorded_at: '2026-10-06T10:00:00Z', recorded_by_name: 'SI Fictional Marker' }] } })
  render(<AccusedCopies firId="f1" />)
  await open()
  expect(document.body.textContent).toContain('Marked in the translation by SI Fictional Marker')
  expect(screen.queryByText('Not yet marked in the English translation')).toBeNull()
  click('Show the note to the Magistrate')
  expect(screen.getByRole('article').textContent).toContain(`In the English translation: ${SAYS}`)
})

test('the translations are asked for only when ticked, printed under the statement and listed in the index', async () => {
  const withIt = { ...copy, statements: [{ ...copy.statements[0], translation: 'I saw a vehicle. [withheld] I went back.', translation_checked_at: '2026-10-04T10:00:00Z', translation_checked_by_name: 'SI Fictional Checker' }] }
  const calls = stub({ '/final-report/exclusions': translated, '/final-report/copies/a1?translations=true': withIt })
  render(<AccusedCopies firId="f1" />)
  await open()
  click('Prepare the copy for A1 Fictional Accused')
  const plain = await screen.findByRole('article', { name: 'Copy for the accused, paper' })
  expect(plain.textContent).not.toContain('English translation')
  const box = screen.getByRole('checkbox', { name: 'Add the checked English translations of statements' })
  fireEvent.click(box)
  // the paper made without them is gone
  expect(screen.queryByRole('article')).toBeNull()
  click('Prepare the copy for A1 Fictional Accused')
  const paper = await screen.findByRole('article', { name: 'Copy for the accused, paper' })
  expect(paper.querySelector('blockquote[lang="mr"] ~ blockquote[lang="en"]')!.textContent).toBe('I saw a vehicle. [withheld] I went back.')
  expect(paper.textContent).toContain('English translation, checked by SI Fictional Checker')
  expect(paper.textContent).toContain('The statement as recorded above is the record.')
  expect(paper.textContent).toContain('English translation of the statement of W1')
  fireEvent.click(within(paper).getByRole('button', { name: 'Print this paper' }))
  await waitFor(() => expect(window.print).toHaveBeenCalled())
  expect(calls.filter((c) => c.url === '/final-report/copies/a1?translations=true')).toHaveLength(2)
})

test('the officer is told, outside the paper, what was not searched in English and why a translation was left out', async () => {
  stub({ '/final-report/copies/a1': { ...copy, translationUnmarked: ['W1', 'W1', 'W3'],
    translationsLeftOut: [{ label: 'W2', recorded_at: '2026-10-02T10:00:00Z', why: 'repeats' }, { label: 'W4', recorded_at: '2026-10-02T10:00:00Z', why: 'after_signing' }] } })
  render(<AccusedCopies firId="f1" />)
  await open()
  expect(screen.queryByRole('checkbox')).toBeNull()   // no translation on this case
  click('Prepare the copy for A1 Fictional Accused')
  const paper = await screen.findByRole('article', { name: 'Copy for the accused, paper' })
  const alerts = screen.getAllByRole('alert').map((a) => a.textContent)
  expect(alerts.some((a) => a!.startsWith('The words left out of the statement of W1, W3 are not yet marked'))).toBe(true)
  expect(document.body.textContent).toContain('Translation of the statement of W2')
  expect(document.body.textContent).toContain('ask for them on this statement too and mark them')
  expect(document.body.textContent).toContain('it was checked after the report was signed')
  expect(paper.textContent).not.toContain('not added')
  expect(paper.textContent).not.toContain('not yet marked')
})

test('a protected case offers no translations', async () => {
  stub({ '/final-report/exclusions': { ...translated, namesWithheld: true } })
  render(<AccusedCopies firId="f1" />)
  await open()
  expect(screen.queryByRole('checkbox')).toBeNull()
})
