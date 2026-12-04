// @vitest-environment jsdom
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import AccusedCopies from './AccusedCopies'
import CourtPaper from './CourtPaper'
import { setSession } from './api'
import { istToday } from './formats'

// Fictional data only.
beforeEach(() => setSession({ token: 't', user: { id: 'u1', username: 'si.fictional', full_name: 'SI Fictional', rank: 'SI', role: 'io', station_id: 's1' } }))
afterEach(() => { cleanup(); vi.unstubAllGlobals(); setSession(null) })

const head = { fir_no: 5, fir_year: 2026, station: 'Fictional North PS', io_name: 'SI Fictional First', io_rank: 'SI', law: 'bnss', court: null }
const accused = [{ id: 'a1', label: 'A1', name: 'Fictional Accused' }, { id: 'a2', label: 'A2', name: null }]
const record = { id: 'g1', person_id: 'a1', label: 'A1', given_to: 'court', given_on: '2026-10-06', recorded_at: '2026-10-06T10:00:00Z', recorded_by_name: 'SI Fictional First',
  withdrawn_reason: null, withdrawn_at: null, withdrawn_by_name: null, parts_asked_after: 0 }
const takenBack = { ...record, id: 'g2', person_id: 'a2', label: 'A2', given_to: 'accused', withdrawn_reason: 'wrong_day', withdrawn_at: '2026-10-07T10:00:00Z',
  withdrawn_by_name: 'Insp Fictional Head', parts_asked_after: 3 }
const requests = { exclusions: [], head, accused, signed: true, namesWithheld: false, signedOn: '2026-10-05', given: [record, takenBack] }

type Call = { url: string; method: string; body: unknown }
function stub(list: unknown = requests, fail?: string) {
  const calls: Call[] = []
  vi.stubGlobal('fetch', vi.fn(async (url: string, init?: RequestInit) => {
    const path = url.replace('/api/firs/f1', ''), method = init?.method ?? 'GET'
    calls.push({ url: path, method, body: init?.body ? JSON.parse(init.body as string) : null })
    if (method === 'POST' && fail) return { ok: false, status: 409, json: async () => ({ error: fail }) }
    return { ok: true, status: 200, json: async () => (method === 'GET' ? list : { id: 'n1' }) }
  }))
  return calls
}
const open = async () => {
  fireEvent.click(screen.getByRole('button', { name: 'Open the copies and the parts left out' }))
  await screen.findByText('Parts asked to be left out')
}
const section = () => screen.getByRole('region', { name: 'Copies submitted or handed over' })
const line = (start: RegExp) => within(section()).getAllByRole('listitem').find((li) => start.test(li.textContent!))!

test('each record says whose copy went where and when; who has none is named; a taken back record keeps its reason', async () => {
  stub()
  render(<AccusedCopies firId="f1" />)
  await open()
  expect(line(/^Copy for A1/).textContent).toContain('Copy for A1: Submitted to the court, 2026-10-06')
  expect(line(/^Copy for A1/).textContent).toContain('Recorded by SI Fictional First')
  const back = line(/^Copy for A2/)
  expect(back.textContent).toContain('Handed to the accused')
  expect(back.textContent).toContain('Taken back by Insp Fictional Head')
  expect(back.textContent).toContain('Wrong day')
  expect(back.textContent).not.toContain('Check the copy that was given')   // a record that was taken back warns of nothing
  expect(within(back).queryByRole('button')).toBeNull()
  expect(within(section()).getByText('No copy recorded yet for: A2')).toBeTruthy()
  expect(section().textContent).toContain('(BNSS 193(8), 230)')
  expect(section().textContent).not.toContain('Check the copy that was given')
})

test('words asked to be left out after a copy are pointed out; with a record for everyone nobody is listed as missing', async () => {
  stub({ ...requests, accused: [accused[0]], given: [{ ...record, parts_asked_after: 2 }] })
  render(<AccusedCopies firId="f1" />)
  await open()
  expect(within(section()).getByText('Words asked to be left out on or after the day of this copy: 2. Check the copy that was given.')).toBeTruthy()
  expect(section().textContent).not.toContain('No copy recorded yet')
})

test('a copy is recorded with the accused, the receiver and a day from the signing to today, and the list is read again', async () => {
  const calls = stub()
  render(<AccusedCopies firId="f1" />)
  await open()
  const day = within(section()).getByLabelText('Day of the copy') as HTMLInputElement
  expect([day.min, day.max]).toEqual(['2026-10-05', istToday()])
  fireEvent.change(within(section()).getByLabelText('Accused person'), { target: { value: 'a2' } })
  fireEvent.change(within(section()).getByLabelText('Where the copy went'), { target: { value: 'accused' } })
  fireEvent.change(day, { target: { value: '2026-10-08' } })
  fireEvent.submit(day.closest('form')!)
  await waitFor(() => expect(calls.length).toBe(3))
  expect(calls[1]).toEqual({ url: '/final-report/given', method: 'POST', body: { personId: 'a2', to: 'accused', on: '2026-10-08' } })
  expect(calls[2].method).toBe('GET')
  await waitFor(() => expect(day.value).toBe(''))
})

test('a record is taken back with a reason from the list', async () => {
  const calls = stub()
  render(<AccusedCopies firId="f1" />)
  await open()
  const reason = within(line(/^Copy for A1/)).getByLabelText('Why the record is taken back') as HTMLSelectElement
  expect([...reason.options].map((o) => o.value)).toEqual(['', 'wrong_accused', 'wrong_day', 'wrong_receiver', 'not_given'])
  fireEvent.change(reason, { target: { value: 'not_given' } })
  fireEvent.submit(reason.closest('form')!)
  await waitFor(() => expect(calls.length).toBe(3))
  expect(calls[1]).toEqual({ url: '/final-report/given/g1/withdraw', method: 'POST', body: { reason: 'not_given' } })
})

test('a refusal is shown and what was chosen stays', async () => {
  stub(requests, 'This copy is already recorded.')
  render(<AccusedCopies firId="f1" />)
  await open()
  const day = within(section()).getByLabelText('Day of the copy') as HTMLInputElement
  fireEvent.change(within(section()).getByLabelText('Accused person'), { target: { value: 'a1' } })
  fireEvent.change(day, { target: { value: '2026-10-06' } })
  fireEvent.submit(day.closest('form')!)
  expect((await within(section()).findByRole('alert')).textContent).toContain('already recorded')
  expect(day.value).toBe('2026-10-06')
})

test('before the report is signed nothing is recorded; a case with no accused has no form', async () => {
  stub({ ...requests, signed: false, signedOn: null, given: [] })
  render(<AccusedCopies firId="f1" />)
  await open()
  expect(screen.queryByText('Copies submitted or handed over')).toBeNull()
  cleanup()
  stub({ ...requests, accused: [], given: [] })
  render(<AccusedCopies firId="f1" />)
  await open()
  expect(within(section()).queryByLabelText('Day of the copy')).toBeNull()
  expect(section().textContent).not.toContain('No copy recorded yet')
})

test('a record of an accused with no label, taken back with nothing more known, still reads as a line', async () => {
  stub({ ...requests, accused: [], given: [{ ...takenBack, label: null, withdrawn_by_name: null, withdrawn_reason: null }] })
  render(<AccusedCopies firId="f1" />)
  await open()
  expect(line(/^Copy for/).textContent).toContain('Handed to the accused')
  expect(line(/^Copy for/).textContent).toContain('Taken back by')
  expect(line(/^Copy for/).textContent).not.toContain('null')
})

test.each([['crpc', 'Under section 173 of the Code of Criminal Procedure, 1973'], ['bnss', 'Under section 193 of the Bharatiya Nagarik Suraksha Sanhita, 2023']])(
  "the court's paper of a %s case is headed by its own law", async (law, heading) => {
    stub({ head: { fir_no: 5, fir_year: 2026, registered_at: '2024-06-30T10:00:00Z', station: 'Fictional North PS', district: null, state: 'National', io_name: null, io_rank: null,
      sections: '', status: 'draft', facts_text: null, evidence_text: null, approved_by: null, approved_rank: null, signed_by: null, signed_rank: null, signed_at: null, report_no: null,
      court: null, filed_on: null, law }, people: [], property: [], enclosures: [], custody: [], namesWithheld: false })
    vi.stubGlobal('print', vi.fn())
    render(<CourtPaper firId="f1" />)
    fireEvent.click(screen.getByRole('button', { name: 'Print for the court' }))
    expect((await screen.findByText(heading)).className).toBe('paper-sub')
  })

test('a refused taking back shows why inside its own form, which covers the part, and keeps the chosen reason', async () => {
  const calls = stub(requests, 'This record was already taken back.')
  render(<AccusedCopies firId="f1" />)
  await open()
  const why = within(line(/^Copy for A1/)).getByRole('combobox') as HTMLSelectElement
  fireEvent.change(why, { target: { value: 'wrong_day' } })
  fireEvent.submit(why.closest('form')!)
  expect((await within(why.closest('form')!).findByRole('alert')).textContent).toBe('This record was already taken back.')
  expect(why.value).toBe('wrong_day')
  expect(calls.filter((c) => c.method === 'GET').length).toBe(1)
})

test('where a translation could be in a copy the officer must say whether it was; nothing is chosen for them', async () => {
  const calls = stub({ ...requests, translationsAsked: true, given: [] })
  render(<AccusedCopies firId="f1" />)
  await open()
  const said = within(section()).getByLabelText('Checked English translations in this copy') as HTMLSelectElement
  expect([said.value, said.required]).toEqual(['', true])
  for (const [value, translations] of [['yes', true], ['no', false]] as const) {
    fireEvent.change(within(section()).getByLabelText('Accused person'), { target: { value: 'a1' } })
    fireEvent.change(within(section()).getByLabelText('Day of the copy'), { target: { value: '2026-10-08' } })
    fireEvent.change(said, { target: { value } })
    fireEvent.submit(said.closest('form')!)
    await waitFor(() => expect(said.value).toBe(''))
    expect(calls.filter((c) => c.method === 'POST').slice(-1)[0].body).toEqual({ personId: 'a1', to: 'court', on: '2026-10-08', translations })
  }
})

test('a record shows what was answered; one from before the question says nothing and offers no reason about translations', async () => {
  const rows = [{ ...record, with_translations: true }, { ...record, id: 'g3', person_id: 'a2', label: 'A2', with_translations: false },
    { ...record, id: 'g4', label: 'A3', with_translations: null }]
  stub({ ...requests, given: rows })
  render(<AccusedCopies firId="f1" />)
  await open()
  expect(line(/^Copy for A1/).textContent).toContain('With the checked translations of statements')
  expect(line(/^Copy for A2/).textContent).toContain('Without translations of statements')
  const old = line(/^Copy for A3/)
  expect(old.textContent).not.toContain('translations')
  expect(within(old).queryByRole('option', { name: 'Wrong answer about the translations' })).toBeNull()
  expect(within(line(/^Copy for A1/)).getByRole('option', { name: 'Wrong answer about the translations' })).toBeTruthy()
  expect(within(section()).queryByLabelText('Checked English translations in this copy')).toBeNull()
})
