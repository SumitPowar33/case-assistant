// @vitest-environment jsdom
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import Court from './Court'
import { setSession } from './api'

// Fictional data only.
beforeEach(() => setSession({ token: 't', user: { id: 'u1', username: 'si.fictional', full_name: 'SI Fictional', rank: 'SI', role: 'io', station_id: 's1' } }))
afterEach(() => { cleanup(); vi.unstubAllGlobals(); setSession(null) })

const list = {
  cases: [
    { fir_id: 'f1', fir_no: 7, fir_year: 2026, station: 'Fictional PS', court: 'Fictional Court 4', case_no: 'CC 1/2026', next_date: '2026-12-18', events: 3, summons_open: 2 },
    { fir_id: 'f2', fir_no: 8, fir_year: 2026, station: 'Fictional PS', court: null, case_no: null, next_date: null, events: 1, summons_open: 0 },
  ],
  counts: { coming: 1, no_date: 1 },
}
const one = {
  events: [
    { id: 'e1', kind: 'chargesheet_filed', on_date: '2026-11-08', court: 'Fictional Court 4', case_no: 'CC 1/2026', note: null },
    { id: 'e2', kind: 'charge_framing', on_date: '2026-12-18', court: null, case_no: null, note: 'Brief ready' },
    { id: 'e3', kind: 'odd', on_date: '2027-01-05', court: 'Fictional Court 4', case_no: null, note: null },
  ],
  summons: [
    { id: 's1', witness: 'Fictional Witness A', role: 'Seizure witness', status: 'served', on_date: '2026-11-20', note: null },
    { id: 's2', witness: 'Fictional Witness B', role: null, status: 'not_served', on_date: '2026-11-21', note: 'Moved address' },
    { id: 's3', witness: 'Fictional Witness C', role: null, status: 'strange', on_date: '2026-11-21', note: null },
  ],
}

function stub(load: unknown = list, detail: unknown = one, write = { status: 201 }) {
  const calls: { url: string; method: string; body?: Record<string, unknown> }[] = []
  vi.stubGlobal('fetch', vi.fn(async (url: string, init?: RequestInit) => {
    calls.push({ url, method: init?.method ?? 'GET', body: init?.body ? JSON.parse(init.body as string) : undefined })
    if (init?.method === 'POST') return { ok: write.status < 300, status: write.status, json: async () => ({ message: 'Only the case team can do this.' }) }
    if (url.startsWith('/api/firs?')) return { ok: true, status: 200, json: async () => [{ id: 'f1', fir_no: 7, fir_year: 2026 }] }
    return { ok: true, status: 200, json: async () => (url.endsWith('/court') && url !== '/api/court' ? detail : load) }
  }))
  return calls
}

test('the list shows each case with its court, next date, open summons and the counts', async () => {
  stub()
  render(<Court />)
  const table = await screen.findByRole('table', { name: 'Cases in court' })
  const rows = within(table).getAllByRole('row')
  expect(rows).toHaveLength(3)
  expect(rows[1].textContent).toContain('FIR 7/2026')
  expect(rows[1].textContent).toContain('Fictional Court 4')
  expect(rows[1].textContent).toContain('CC 1/2026')
  expect(rows[1].textContent).toContain('2026-12-18')
  expect(rows[1].textContent).toContain('Not yet served: 2')
  expect(rows[2].textContent).toContain('—')
  expect(screen.getByText('Coming dates: 1')).toBeTruthy()
  expect(screen.getByText('No coming date: 1')).toBeTruthy()
})

test('an empty list says nothing yet, a missing count is zero and a failed read shows its error', async () => {
  stub({ cases: [], counts: {} })
  render(<Court />)
  expect(await screen.findByText('None yet.')).toBeTruthy()
  expect(screen.getByText('Coming dates: 0')).toBeTruthy()
  cleanup()
  stub({})
  render(<Court />)
  expect(await screen.findByText('None yet.')).toBeTruthy()
  cleanup()
  vi.stubGlobal('fetch', vi.fn(async () => ({ ok: false, status: 500, json: async () => ({}) })))
  render(<Court />)
  expect((await screen.findByRole('alert')).textContent).toContain('500')
})

test('picking a case shows its timeline and the newest summons status of each witness', async () => {
  stub()
  render(<Court />)
  fireEvent.click(await screen.findByRole('button', { name: 'FIR 7/2026' }))
  const timeline = await screen.findByRole('table', { name: 'Timeline of court dates' })
  const rows = within(timeline).getAllByRole('row')
  expect(rows).toHaveLength(4)
  expect(rows[1].textContent).toContain('Chargesheet filed')
  expect(rows[1].textContent).toContain('Fictional Court 4 · CC 1/2026')
  expect(rows[2].textContent).toContain('Brief ready')
  expect(rows[3].textContent).toContain('odd')   // a stage the screen does not know is shown as it is
  const summons = within(screen.getByRole('table', { name: 'Summons to witnesses' })).getAllByRole('row')
  expect(summons[1].textContent).toContain('Seizure witness')
  expect(summons[2].textContent).toContain('Not served (not found or moved)')
  expect(summons[2].textContent).toContain('Moved address')
  expect(summons[3].textContent).toContain('strange')
  expect(screen.getByRole('link', { name: 'Open FIR 7/2026' }).getAttribute('href')).toBe('#/firs/f1')
})

test('a court date and a summons step go to their routes, then the list is read again; a refusal shows its reason', async () => {
  const calls = stub()
  render(<Court />)
  fireEvent.click(await screen.findByRole('button', { name: 'FIR 7/2026' }))
  const dateForm = (await screen.findByRole('heading', { name: 'Add a court date' })).closest('form')!
  const d = (label: string) => within(dateForm).getByLabelText(new RegExp(label))
  fireEvent.change(d('Stage'), { target: { value: 'judgment' } })
  fireEvent.change(d('Date'), { target: { value: '2027-02-01' } })
  fireEvent.change(d('Court$'), { target: { value: ' Fictional Court 4 ' } })
  fireEvent.change(d('Court case number'), { target: { value: 'CC 1/2026' } })
  fireEvent.change(d('Note'), { target: { value: ' final ' } })
  fireEvent.submit(dateForm)
  await waitFor(() => expect(calls.some((c) => c.url === '/api/firs/f1/court-events')).toBe(true))
  expect(calls.find((c) => c.url === '/api/firs/f1/court-events')!.body).toEqual({ kind: 'judgment', date: '2027-02-01', court: 'Fictional Court 4', caseNo: 'CC 1/2026', note: 'final' })
  const sForm = screen.getByRole('heading', { name: 'Record a summons step' }).closest('form')!
  const s = (label: string) => within(sForm).getByLabelText(new RegExp(label))
  fireEvent.change(s('Witness'), { target: { value: 'Fictional Witness D' } })
  fireEvent.change(s('Status'), { target: { value: 'appeared' } })
  fireEvent.change(s('Date'), { target: { value: '2026-11-25' } })
  fireEvent.submit(sForm)
  await waitFor(() => expect(calls.some((c) => c.url === '/api/firs/f1/court-summons')).toBe(true))
  expect(calls.find((c) => c.url === '/api/firs/f1/court-summons')!.body).toEqual({ witness: 'Fictional Witness D', role: '', status: 'appeared', date: '2026-11-25', note: '' })
  await waitFor(() => expect(calls.filter((c) => c.url === '/api/court').length).toBeGreaterThan(1))
  cleanup()
  stub(list, one, { status: 403 })
  render(<Court />)
  fireEvent.click(await screen.findByRole('button', { name: 'FIR 7/2026' }))
  fireEvent.submit((await screen.findByRole('heading', { name: 'Add a court date' })).closest('form')!)
  expect((await screen.findByRole('alert')).textContent).toContain('Only the case team can do this.')
})

test('a failed read of one case shows its error', async () => {
  vi.stubGlobal('fetch', vi.fn(async (url: string) => (url === '/api/court' || url.startsWith('/api/firs?'))
    ? { ok: true, status: 200, json: async () => (url === '/api/court' ? list : []) } : { ok: false, status: 404, json: async () => ({}) }))
  render(<Court />)
  fireEvent.click(await screen.findByRole('button', { name: 'FIR 7/2026' }))
  expect((await screen.findByRole('alert')).textContent).toContain('404')
})

test('a case with an answer of another shape shows empty tables, and the first-date form starts a record, with a refusal shown', async () => {
  const calls = stub(list, {})
  render(<Court />)
  fireEvent.click(await screen.findByRole('button', { name: 'FIR 7/2026' }))
  expect(await screen.findByRole('table', { name: 'Timeline of court dates' })).toBeTruthy()
  const form = screen.getByRole('heading', { name: 'Start a court record' }).closest('form')!
  await within(form).findByRole('option', { name: 'FIR 7/2026' })
  const f = (label: string) => within(form).getByLabelText(new RegExp(label))
  fireEvent.change(f('Case'), { target: { value: 'f1' } })
  fireEvent.change(f('Date'), { target: { value: '2026-11-08' } })
  fireEvent.submit(form)
  await waitFor(() => expect(calls.some((c) => c.method === 'POST')).toBe(true))
  expect(calls.find((c) => c.method === 'POST')!.body).toEqual({ kind: 'chargesheet_filed', date: '2026-11-08', court: '', caseNo: '', note: '' })
  cleanup()
  stub(list, one, { status: 403 })
  render(<Court />)
  const again = (await screen.findByRole('heading', { name: 'Start a court record' })).closest('form')!
  fireEvent.submit(again)
  expect((await within(again).findByRole('alert')).textContent).toContain('Only the case team can do this.')
  cleanup()
  vi.stubGlobal('fetch', vi.fn(async (url: string) => ({ ok: true, status: 200, json: async () => (url.startsWith('/api/firs?') ? {} : list) })))
  render(<Court />)
  expect(await screen.findByRole('option', { name: 'Choose a case' })).toBeTruthy()
})

// item 13i: a reminder for a summons not served when the next court date is within 7 days (decision 94)
test('summons not served before a court date within 7 days are marked on the row, counted at the top and named in the case', async () => {
  const due = {
    cases: [{ ...list.cases[0], summons_due: 2 }, { ...list.cases[1], summons_due: 0 },
      { fir_id: 'f3', fir_no: 9, fir_year: 2026, station: 'Fictional PS', court: null, case_no: null, next_date: '2027-01-20', events: 1, summons_open: 1, summons_due: 0 }],
    counts: { coming: 2, no_date: 1, summons_due: 1 },
  }
  stub(due)
  render(<Court />)
  const rows = within(await screen.findByRole('table', { name: 'Cases in court' })).getAllByRole('row')
  expect(rows[1].querySelector('.chip.c-crit')?.textContent).toBe('Serve before 2026-12-18: 2')
  expect(rows[3].querySelector('.chip.c-warn')?.textContent).toBe('Not yet served: 1')    // the date is further off
  expect(rows[3].querySelector('.chip.c-crit')).toBeNull()
  expect(screen.getByText('Summons to serve before a court date within 7 days: 1 case(s)').className).toContain('c-crit')
  fireEvent.click(screen.getByRole('button', { name: 'FIR 7/2026' }))
  const summons = within(await screen.findByRole('table', { name: 'Summons to witnesses' })).getAllByRole('row')
  expect(summons[1].textContent).not.toContain('Serve before')                          // served
  expect(summons[2].textContent).toContain('Serve before the court date of 2026-12-18')  // not served
  cleanup()
  stub()    // nothing due: no count at the top and no mark in the case
  render(<Court />)
  await screen.findByRole('table', { name: 'Cases in court' })
  expect(screen.queryByText(/Summons to serve before/)).toBeNull()
  fireEvent.click(screen.getByRole('button', { name: 'FIR 7/2026' }))
  await screen.findByRole('table', { name: 'Summons to witnesses' })
  expect(screen.queryByText(/Serve before/)).toBeNull()
})

function stubBrief(draft: string, opts: { failSections?: boolean } = {}) {
  const calls: { url: string; method: string; body?: Record<string, unknown> }[] = []
  vi.stubGlobal('fetch', vi.fn(async (url: string, init?: RequestInit) => {
    calls.push({ url, method: init?.method ?? 'GET', body: init?.body ? JSON.parse(init.body as string) : undefined })
    const json = (status: number, body: unknown) => ({ ok: status < 300, status, json: async () => body })
    if (url.endsWith('/v1/generate')) return json(200, { request_id: 'r1', draft, provider: 'fake', model: 'echo' })
    if (url.endsWith('/v1/decisions')) return json(200, { logged: 2 })
    if (url === '/api/firs/f1/sections') return opts.failSections ? json(404, { message: 'Not found' }) : json(200, { sections: [{ act: 'BNS', section: '318(4)' }] })
    if (url === '/api/firs/f1/readiness') return json(200, { charges: [{ law: 'BNS 318(4)', label: 'Cheating', ingredients: [{ text: 'Deception of a person', evidence: [] }] }],
      gaps: [{ key: 'second-link:p9', text: 'Fictional Ravi A1 is an account holder with no independent second link yet.', override: null }] })
    if (url.startsWith('/api/firs?')) return json(200, [])
    return json(200, url === '/api/court' ? list : one)
  }))
  return calls
}

test('the brief for the prosecutor sends numbered facts without a name, shows only grounded sentences and logs the answer', async () => {
  const calls = stubBrief(JSON.stringify([
    { text: 'Deception of a person has no evidence linked yet.', facts: ['F6'] },
    { text: 'The defence will say the witness was never served.', facts: ['F5'] },
    { text: 'The framing of charge is on 2026-12-19.', facts: ['F3'] },
  ]))
  render(<Court />)
  fireEvent.click(await screen.findByRole('button', { name: 'FIR 7/2026' }))
  const brief = await screen.findByRole('region', { name: 'Brief for the prosecutor on FIR 7/2026' })
  expect(calls.some((c) => c.url.endsWith('/readiness') || c.url.endsWith('/sections'))).toBe(false)   // nothing read before the officer asks
  fireEvent.change(within(brief).getByLabelText('Language of the briefing'), { target: { value: 'hi' } })
  fireEvent.click(within(brief).getByRole('button', { name: 'Draft the brief with AI' }))
  expect(await within(brief).findByText('Deception of a person has no evidence linked yet.')).toBeTruthy()
  expect(within(brief).getByText('From: BNS 318(4) (Cheating), ingredient "Deception of a person": no evidence linked yet')).toBeTruthy()
  expect(within(brief).queryByText(/defence/)).toBeNull()
  expect(within(brief).getByRole('note').textContent).toBe('Not shown: 1 sentences that named no fact or had numbers not in the facts, 1 that argued the case, weighed the evidence, judged a person or predicted the outcome.')
  expect(within(brief).getByText('The brief lists what the record says. Arguments are for the prosecutor.')).toBeTruthy()
  const sent = calls.find((c) => c.url.endsWith('/v1/generate'))!.body!
  expect(sent).toMatchObject({ feature: 'prosecutor_brief', prompt_version: 'prosecutor_brief/court@1', case_ref: 'f1' })
  expect(String(sent.prompt)).toContain('for the public prosecutor in Hindi')
  expect(String(sent.prompt)).toContain('F1: FIR 7/2026, sections: BNS 318(4)')
  expect(String(sent.prompt)).toContain('witness summons, by the newest step for each witness: 1 served, 1 not served (not found or moved)')
  expect(String(sent.prompt)).not.toMatch(/Fictional|Seizure witness|Moved address|Brief ready|Ravi/)
  fireEvent.click(within(brief).getByRole('button', { name: 'Not useful' }))
  expect(await within(brief).findByText(/Your answer \(.+\) is logged/)).toBeTruthy()
  expect(calls.find((c) => c.url.endsWith('/v1/decisions'))!.body).toEqual({
    request_id: 'r1', decision: 'rejected', feature: 'prosecutor_brief', case_ref: 'f1', note: 'the officer found the briefing not useful' })
})

test('a brief with no grounded sentence is not shown and logged as rejected; a failed read of the record shows its error', async () => {
  const calls = stubBrief(JSON.stringify([{ text: 'The evidence is strong.', facts: ['F1'] }]))
  render(<Court />)
  fireEvent.click(await screen.findByRole('button', { name: 'FIR 7/2026' }))
  const brief = await screen.findByRole('region', { name: 'Brief for the prosecutor on FIR 7/2026' })
  fireEvent.click(within(brief).getByRole('button', { name: 'Draft the brief with AI' }))
  expect(await within(brief).findByText(/No sentence of the AI's briefing rested on the facts/)).toBeTruthy()
  expect(within(brief).queryByText(/Arguments are for the prosecutor/)).toBeNull()
  await waitFor(() => expect(calls.find((c) => c.url.endsWith('/v1/decisions'))?.body).toMatchObject({ decision: 'rejected', feature: 'prosecutor_brief' }))
  cleanup()
  const failed = stubBrief('[]', { failSections: true })
  render(<Court />)
  fireEvent.click(await screen.findByRole('button', { name: 'FIR 7/2026' }))
  const again = await screen.findByRole('region', { name: 'Brief for the prosecutor on FIR 7/2026' })
  fireEvent.click(within(again).getByRole('button', { name: 'Draft the brief with AI' }))
  expect(await within(again).findByRole('alert')).toBeTruthy()
  expect(failed.some((c) => c.url.endsWith('/v1/generate'))).toBe(false)
})
