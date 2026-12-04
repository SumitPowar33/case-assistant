// @vitest-environment jsdom
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { useState } from 'react'
import { cleanup, fireEvent, render, screen, within } from '@testing-library/react'
import { AddEvidenceForm, AddPersonForm, Form, NewFirForm } from './Forms'
import TypingField from './TypingField'
import { istIso, parseSections } from './formats'
import { send, setSession } from './api'
import { ScreenLangContext } from './i18n'

const io = { id: 'u1', username: 'si.fictional', full_name: 'SI Fictional', rank: 'SI', role: 'io', station_id: 's1', permissions: ['fir.register', 'case.lead'], case_scope: 'none' as const }
beforeEach(() => setSession({ token: 't', user: io }))
afterEach(() => { cleanup(); vi.unstubAllGlobals(); setSession(null); window.location.hash = '' })

function stub(status = 201, body: unknown = { id: 'new1' }) {
  const calls: { url: string; body: unknown }[] = []
  vi.stubGlobal('fetch', vi.fn(async (url: string, init?: RequestInit) => {
    calls.push({ url, body: init?.body && JSON.parse(init.body as string) })
    return { ok: status < 300, status, json: async () => body }
  }))
  return calls
}
const type = (label: string | RegExp, value: string) => fireEvent.change(screen.getByLabelText(label), { target: { value } })

test('sections are read from plain text, with the act names the server knows', () => {
  expect(parseSections('BNS 318(4), it act 66D; POCSO Act s. 4')).toEqual([
    { act: 'BNS', section: '318(4)' }, { act: 'IT Act', section: '66D' }, { act: 'POCSO Act', section: '4' }])
  expect(parseSections('  ')).toEqual([])
  expect(() => parseSections('BNS 318(4), Cheating 420')).toThrow('Not understood: "Cheating 420"')
  expect(() => parseSections('BNS')).toThrow()
})

test('times typed in the form are India time', () => {
  expect(istIso('2026-10-01T09:30')).toBe('2026-10-01T09:30:00+05:30')
  expect(() => istIso('')).toThrow('Give the date and time.')
})

test('registering an FIR sends the station, India times and sections, then opens it', async () => {
  const calls = stub()
  render(<NewFirForm />)
  type('FIR number', '41'); type('General diary entry', 'GD-3')
  type(/Information received/, '2026-10-01T09:00'); type(/^Registered/, '2026-10-01T10:00')
  type("Information as given (in the informant's words)", 'Fictional caller posed as a bank officer')
  type('Sections', 'BNS 318(4), BNS 319(2)')
  fireEvent.click(screen.getByRole('button', { name: 'Save' }))
  await vi.waitFor(() => expect(window.location.hash).toBe('#/firs/new1'))
  expect(calls[0]).toMatchObject({ url: '/api/firs', body: { stationId: 's1', ioId: 'u1', firNo: 41, gdEntryNo: 'GD-3', contentsLanguage: 'en',
    informationReceivedAt: '2026-10-01T09:00:00+05:30', registeredAt: '2026-10-01T10:00:00+05:30', actionTaken: 'investigate',
    sections: [{ act: 'BNS', section: '318(4)' }, { act: 'BNS', section: '319(2)' }], occurrenceFrom: null, occurrenceTo: null } })
})

test('the offence time is sent in India time when typed, and as null when left empty', async () => {
  const calls = stub()
  render(<NewFirForm />)
  type('FIR number', '43'); type('General diary entry', 'GD-5')
  type(/Information received/, '2026-10-01T09:00'); type(/^Registered/, '2026-10-01T10:00')
  type(/^Offence began/, '2024-06-20T08:00'); type(/^Offence ended/, '2024-06-21T08:00')
  type("Information as given (in the informant's words)", 'A fictional old matter reported late')
  fireEvent.click(screen.getByRole('button', { name: 'Save' }))
  await vi.waitFor(() => expect(calls.length).toBe(1))
  expect(calls[0].body).toMatchObject({ occurrenceFrom: '2024-06-20T08:00:00+05:30', occurrenceTo: '2024-06-21T08:00:00+05:30' })
})

test('a state law is taken in the sections only when the server names it for the officer\'s state (GET /api/me acts)', async () => {
  const calls = stub()
  setSession({ token: 't', user: { ...io, acts: ['BNS', 'IPC', 'MPID Act'] } })
  render(<NewFirForm />)
  type('FIR number', '42'); type('General diary entry', 'GD-4')
  type(/Information received/, '2026-10-01T09:00'); type(/^Registered/, '2026-10-01T10:00')
  type("Information as given (in the informant's words)", 'A fictional scheme kept the deposits')
  type('Sections', 'mpid act 3, BNS 318(4)')
  fireEvent.click(screen.getByRole('button', { name: 'Save' }))
  await vi.waitFor(() => expect(window.location.hash).toBe('#/firs/new1'))
  expect(calls[0]).toMatchObject({ body: { sections: [{ act: 'MPID Act', section: '3' }, { act: 'BNS', section: '318(4)' }] } })
})

test('"I am the IO" follows the permission case.lead: ticked for an officer of their own cases, offered unticked to a supervisor, absent without it', () => {
  const box = () => screen.queryByLabelText<HTMLInputElement>('I am the investigating officer')
  const { unmount } = render(<NewFirForm />)
  expect(box()!.checked).toBe(true)
  unmount()
  setSession({ token: 't', user: { ...io, role: 'sho', permissions: ['fir.register', 'case.lead'], case_scope: 'station' } })
  const second = render(<NewFirForm />)
  expect(box()!.checked).toBe(false)
  second.unmount()
  setSession({ token: 't', user: { ...io, role: 'io', permissions: ['fir.register'], case_scope: 'none' } })
  render(<NewFirForm />)
  expect(box()).toBeNull()
})

test('a bad section is shown and nothing is sent', async () => {
  const calls = stub()
  render(<NewFirForm />)
  type('FIR number', '41'); type('General diary entry', 'GD-3')
  type(/Information received/, '2026-10-01T09:00'); type(/^Registered/, '2026-10-01T10:00')
  type("Information as given (in the informant's words)", 'Fictional text')
  type('Sections', 'Section 420')
  fireEvent.click(screen.getByRole('button', { name: 'Save' }))
  expect((await screen.findByRole('alert')).textContent).toMatch(/Not understood: "Section 420"/)
  expect(calls).toHaveLength(0)
})

test('only station staff see the FIR form', () => {
  setSession({ token: 't', user: { id: 'u2', username: 'state.admin', full_name: 'Admin', rank: 'Admin', role: 'state_admin', station_id: null } })
  render(<NewFirForm />)
  expect(screen.getByText('Only police station staff can register an FIR.')).toBeTruthy()
})

test('a person is added; an unknown name is sent as identity not known', async () => {
  const calls = stub()
  const saved = vi.fn()
  render(<AddPersonForm firId="f1" onSaved={saved} />)
  fireEvent.change(screen.getByLabelText('Role'), { target: { value: 'accused' } })
  type('Label', 'A3')
  fireEvent.click(screen.getByRole('button', { name: 'Save' }))
  await vi.waitFor(() => expect(saved).toHaveBeenCalled())
  expect(calls[0]).toMatchObject({ url: '/api/firs/f1/people', body: { role: 'accused', label: 'A3', identityKnown: false, fullName: null, language: null } })
})

test('the language a person reads is kept on the record when chosen', async () => {
  const calls = stub()
  const saved = vi.fn()
  render(<AddPersonForm firId="f1" onSaved={saved} />)
  fireEvent.change(screen.getByLabelText('Role'), { target: { value: 'victim' } })
  fireEvent.change(screen.getByLabelText(/Language the person reads/), { target: { value: 'mr' } })
  fireEvent.click(screen.getByRole('button', { name: 'Save' }))
  await vi.waitFor(() => expect(saved).toHaveBeenCalled())
  expect(calls[0].body).toMatchObject({ role: 'victim', language: 'mr' })
})

test('electronic evidence needs its SHA-256; the server refusal is shown', async () => {
  const calls = stub(403, { message: 'Only the case team can do this.' })
  render(<AddEvidenceForm firId="f1" onSaved={() => {}} />)
  type('Label', 'E-02'); type('Description', 'Fictional phone'); type(/Seized/, '2026-10-02T10:00'); type('Seizure memo number', 'SM-2')
  fireEvent.change(screen.getByLabelText('Kind'), { target: { value: 'electronic' } })
  fireEvent.click(screen.getByRole('button', { name: 'Save' }))
  expect((await screen.findByRole('alert')).textContent).toMatch(/needs the 64-character SHA-256/)
  expect(calls).toHaveLength(0)
  type(/SHA-256/, 'A'.repeat(64))
  fireEvent.click(screen.getByRole('button', { name: 'Save' }))
  await vi.waitFor(() => expect(screen.getByRole('alert').textContent).toBe('Only the case team can do this.'))
  expect(calls[0].body).toMatchObject({ kind: 'electronic', sha256: 'A'.repeat(64), seizedAt: '2026-10-02T10:00:00+05:30' })
})

test('dates are shown in India time', async () => {
  const { fmt } = await import('./formats')
  expect(fmt('2026-10-01T04:30:00Z')).toMatch(/10:00\s?am IST$/i)
})

test('in Marathi the FIR, person and evidence forms and their refusals are in Marathi; the codes sent stay the same', async () => {
  const calls = stub()
  render(<ScreenLangContext.Provider value="mr"><NewFirForm /><AddPersonForm firId="f1" onSaved={() => {}} /><AddEvidenceForm firId="f1" onSaved={() => {}} /></ScreenLangContext.Provider>)
  const fir = screen.getByText('नवीन एफआयआर नोंदवा').closest('details')!
  expect(within(fir).getByRole('option', { name: 'हद्द असलेल्या पोलीस ठाण्याकडे वर्ग केले' })).toBeTruthy()
  expect(within(fir).getByLabelText(/मी तपास अधिकारी आहे/)).toBeTruthy()
  fireEvent.change(within(fir).getByLabelText('एफआयआर क्रमांक'), { target: { value: '9' } })
  fireEvent.change(within(fir).getByLabelText('स्टेशन डायरी नोंद'), { target: { value: 'GD-9' } })
  fireEvent.change(within(fir).getByLabelText('माहिती मिळाली (तारीख आणि वेळ, IST)'), { target: { value: '2026-10-01T09:00' } })
  fireEvent.change(within(fir).getByLabelText('नोंदवली (तारीख आणि वेळ, IST)'), { target: { value: '2026-10-01T10:00' } })
  fireEvent.click(within(fir).getByRole('button', { name: 'जतन करा' }))
  expect((await within(fir).findByRole('alert')).textContent).toBe('दिलेली माहिती लिहा.')
  const person = screen.getByText('व्यक्ती जोडा').closest('details')!
  expect(within(person).getByRole('option', { name: 'साक्षीदार' })).toBeTruthy()
  fireEvent.change(within(person).getByLabelText('भूमिका'), { target: { value: 'witness' } })
  fireEvent.change(within(person).getByLabelText('लेबल'), { target: { value: 'W1' } })
  expect(within(person).getByLabelText(/या व्यक्तीची ओळख सुरक्षित ठेवा/)).toBeTruthy()
  fireEvent.click(within(person).getByRole('button', { name: 'जतन करा' }))
  await vi.waitFor(() => expect(calls).toHaveLength(1))
  expect(calls[0].body).toMatchObject({ role: 'witness', label: 'W1' })
  const ev = screen.getByText('पुरावा जोडा').closest('details')!
  fireEvent.change(within(ev).getByLabelText('लेबल'), { target: { value: 'E-03' } })
  fireEvent.change(within(ev).getByLabelText('जप्त (तारीख आणि वेळ, IST)'), { target: { value: '2026-10-02T10:00' } })
  fireEvent.change(within(ev).getByLabelText('जप्ती पंचनामा क्रमांक'), { target: { value: 'SM-3' } })
  fireEvent.change(within(ev).getByLabelText('प्रकार'), { target: { value: 'electronic' } })
  expect(within(ev).getByRole('option', { name: 'इलेक्ट्रॉनिक' })).toBeTruthy()
  fireEvent.click(within(ev).getByRole('button', { name: 'जतन करा' }))
  expect((await within(ev).findByRole('alert')).textContent).toBe('इलेक्ट्रॉनिक पुराव्यासाठी जप्तीच्या वेळी घेतलेला 64 अक्षरी SHA-256 हवा.')
})

test('in Hindi the FIR form from a signed complaint names where the text comes from; a non-station account is told in Hindi', () => {
  render(<ScreenLangContext.Provider value="hi"><NewFirForm complaintId="c1" /></ScreenLangContext.Provider>)
  expect(screen.getByText('इस शिकायत से एफआईआर दर्ज करें')).toBeTruthy()
  expect(screen.getByText('सूचना और उसके प्राप्त होने का समय हस्ताक्षरित शिकायत से, बिना बदले, लिए जाते हैं।')).toBeTruthy()
  cleanup()
  setSession({ token: 't', user: { id: 'u2', username: 'state.admin', full_name: 'Admin', rank: 'Admin', role: 'state_admin', station_id: null } })
  render(<ScreenLangContext.Provider value="hi"><NewFirForm /></ScreenLangContext.Provider>)
  expect(screen.getByText('केवल पुलिस थाने के कर्मचारी एफआईआर दर्ज कर सकते हैं।')).toBeTruthy()
})

test('when the network drops, what was typed stays, a note says so, and the form is sent again once when the network is back; nothing goes to the phone storage', async () => {
  const calls: unknown[] = []
  let down = true
  vi.stubGlobal('fetch', vi.fn(async (_url: string, init?: RequestInit) => {
    if (down) throw new TypeError('Failed to fetch')
    calls.push(JSON.parse(init!.body as string))
    return { ok: true, status: 201, json: async () => ({}) }
  }))
  const saved = vi.fn()
  const setItem = vi.spyOn(Storage.prototype, 'setItem')
  render(<AddPersonForm firId="f1" onSaved={saved} />)
  fireEvent.change(screen.getByLabelText('Role'), { target: { value: 'accused' } })
  type('Label', 'A9')
  fireEvent.click(screen.getByRole('button', { name: 'Save' }))
  expect((await screen.findByRole('alert')).textContent).toMatch(/No network.*sent again/)
  expect((screen.getByLabelText('Label') as HTMLInputElement).value).toBe('A9')
  expect(saved).not.toHaveBeenCalled()
  down = false
  window.dispatchEvent(new Event('online'))
  await vi.waitFor(() => expect(saved).toHaveBeenCalledTimes(1))
  expect(calls).toHaveLength(1)
  expect(calls[0]).toMatchObject({ role: 'accused', label: 'A9' })
  window.dispatchEvent(new Event('online'))   // a second "online" sends nothing more
  await Promise.resolve()
  expect(calls).toHaveLength(1)
  expect(setItem).not.toHaveBeenCalled()
  setItem.mockRestore()
})

test('a refusal from the server is not sent again when the network comes back', async () => {
  const calls = stub(403, { message: 'Only the case team can do this.' })
  render(<AddPersonForm firId="f1" onSaved={() => undefined} />)
  fireEvent.click(screen.getByRole('button', { name: 'Save' }))
  await screen.findByText('Only the case team can do this.')
  window.dispatchEvent(new Event('online'))
  await Promise.resolve()
  expect(calls).toHaveLength(1)
})

test('if the network is still down when "online" fires, the form waits for the next one', async () => {
  let fail = true
  const fetchMock = vi.fn(async () => { if (fail) throw new TypeError('Failed to fetch'); return { ok: true, status: 201, json: async () => ({}) } })
  vi.stubGlobal('fetch', fetchMock)
  const saved = vi.fn()
  render(<AddPersonForm firId="f1" onSaved={saved} />)
  fireEvent.click(screen.getByRole('button', { name: 'Save' }))
  await screen.findByRole('alert')
  window.dispatchEvent(new Event('online'))
  await vi.waitFor(() => expect(fetchMock).toHaveBeenCalledTimes(2))
  await screen.findByRole('alert')
  fail = false
  window.dispatchEvent(new Event('online'))
  await vi.waitFor(() => expect(saved).toHaveBeenCalledTimes(1))
})

/** fetch that is down until `net.down` is cleared; each answered body is kept. */
function flaky() {
  const net = { down: true, sent: [] as Record<string, unknown>[], hold: null as Promise<void> | null }
  vi.stubGlobal('fetch', vi.fn(async (_url: string, init?: RequestInit) => {
    if (net.down) throw new TypeError('Failed to fetch')
    net.sent.push(JSON.parse(init!.body as string))
    await net.hold
    return { ok: true, status: 201, json: async () => ({}) }
  }))
  return net
}
async function savedOffline(saved = vi.fn()) {
  const net = flaky()
  const view = render(<AddPersonForm firId="f1" onSaved={saved} />)
  type('Label', 'A9')
  fireEvent.click(screen.getByRole('button', { name: 'Save' }))
  await screen.findByRole('alert')
  net.down = false
  return { net, saved, form: view.container.querySelector('form')! }
}

test('after the automatic send the form is reset as after a pressed save, so its panel closes and nothing typed stays to be saved twice', async () => {
  const { saved, form } = await savedOffline()
  const reset = vi.fn()
  form.addEventListener('reset', reset)   // App.tsx closes the open panel on this
  window.dispatchEvent(new Event('online'))
  await vi.waitFor(() => expect(saved).toHaveBeenCalledTimes(1))
  expect(reset).toHaveBeenCalledTimes(1)
  expect((screen.getByLabelText('Label') as HTMLInputElement).value).toBe('')
})

test('a field changed after the network dropped cancels the automatic send, so an older copy never goes in place of what is on the screen', async () => {
  const { net, saved } = await savedOffline()
  type('Label', 'A10')
  expect(screen.queryByRole('alert')).toBeNull()   // the note that it will be sent again no longer holds
  window.dispatchEvent(new Event('online'))
  await Promise.resolve()
  expect(net.sent).toHaveLength(0)
  expect((screen.getByLabelText('Label') as HTMLInputElement).value).toBe('A10')
  fireEvent.click(screen.getByRole('button', { name: 'Save' }))
  await vi.waitFor(() => expect(saved).toHaveBeenCalledTimes(1))
  expect(net.sent).toMatchObject([{ label: 'A10' }])
})

test('"online" arriving while a pressed save is on its way sends nothing a second time', async () => {
  const { net, saved } = await savedOffline()
  let answer = () => {}
  net.hold = new Promise<void>((done) => { answer = done })
  fireEvent.click(screen.getByRole('button', { name: 'Save' }))
  await vi.waitFor(() => expect(net.sent).toHaveLength(1))
  window.dispatchEvent(new Event('online'))
  await Promise.resolve()
  expect(net.sent).toHaveLength(1)
  answer()
  await vi.waitFor(() => expect(saved).toHaveBeenCalledTimes(1))
})

/** A form with a field the app fills itself (dictation, a picked suggestion): its value changes without the field's own event. */
function Dictated({ saved }: { saved: () => void }) {
  const [words, setWords] = useState('first words')
  return (<>
    <button type="button" onClick={() => setWords('first words and more')}>dictate</button>
    <Form title="Record" submit={() => send('/x', 'POST', { words })} onSaved={saved}><TypingField label="Words" value={words} onChange={setWords} /></Form>
  </>)
}

test('words the app itself puts into a field after the network dropped cancel the automatic send too', async () => {
  const net = flaky()
  const saved = vi.fn()
  render(<Dictated saved={saved} />)
  fireEvent.click(screen.getByRole('button', { name: 'Save' }))
  await screen.findByRole('alert')
  net.down = false
  fireEvent.click(screen.getByRole('button', { name: 'dictate' }))
  expect(screen.queryByRole('alert')).toBeNull()
  window.dispatchEvent(new Event('online'))
  await Promise.resolve()
  expect(net.sent).toHaveLength(0)
})
