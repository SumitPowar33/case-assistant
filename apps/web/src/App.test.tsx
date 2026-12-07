// @vitest-environment jsdom
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { act, cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import App from './App'
import { setSession, type Session } from './api'
import { screensFor } from './screens'
import { translate } from './i18n'

const io: Session = { token: 'tok-io', user: { id: 'u1', username: 'si.fictional', full_name: 'SI Fictional Rao', rank: 'SI', role: 'io', station_id: 's1', permissions: ['fir.register', 'case.lead'], case_scope: 'none' } }

const fir = { id: 'f1', fir_year: 2026, fir_no: 7, registered_at: '2026-09-10T10:00:00Z', is_zero_fir: false, action_taken: 'registered', sexual_offence: false, contents_original: 'Fictional complaint text', sections: [{ act: 'BNS', section: '318' }], case_team: true }
const routes: Record<string, unknown> = {
  '/api/firs?limit=51&offset=0': [fir],
  '/api/firs/f1': fir,
  '/api/firs/f1/people': [{ id: 'p1', role: 'victim', label: 'V1', display_name: 'Victim 1', age_years: 30, identity_masked: true }],
  '/api/firs/f1/deadlines': [{ kind: 'chargesheet_60', due_on: '2026-11-10', basis: 'BNSS 187(3)' }],
  '/api/firs/f1/readiness': { playbook: null, charges: [], gaps: [], openGaps: 0 },
  '/api/playbooks': [],
  '/api/dashboard': { cases: 1, due_in_7_days: 1, notices_waiting: 0, deadlines: [{ fir_id: 'f1', fir_no: 7, fir_year: 2026, kind: 'chargesheet_custody', due_on: '2026-11-04', basis: 'BNSS 187(3)', days_left: 2 }] },
  '/api/firs/f1/evidence': [{ id: 'e1', label: 'Bank statement', kind: 'electronic', sha256: null, court_ready: false }],
  '/api/duty-roster?stationId=s1': { court_clashes: [] },   // the dashboard asks the station's roster for court dates to check
  '/api/calls-112?stationId=s1': { rows: [], can_handle: false },   // and its 112 events, for calls sent to this officer
  '/api/court': { cases: [], counts: { coming: 0, no_date: 0, summons_due: 0 } },   // and the court tracker, for summons due
}
function mockApi() {
  const fetch = vi.fn(async (url: string, init?: RequestInit) => {
    if (url === '/api/login') {
      const b = JSON.parse(init!.body as string)
      return b.password === 'fictional-pass-1'
        ? { ok: true, status: 200, json: async () => ({ token: 'tok-new', user: { ...io.user, full_name: 'SI New Login' } }) }
        : { ok: false, status: 401, json: async () => ({ error: 'Wrong username or password.' }) }
    }
    const body = routes[url]
    return { ok: body !== undefined, status: body === undefined ? 404 : 200, json: async () => body }
  })
  vi.stubGlobal('fetch', fetch)
  return fetch
}
beforeEach(() => setSession(io))
afterEach(() => { cleanup(); window.location.hash = ''; vi.unstubAllGlobals(); setSession(null) })

test('lists FIRs with a link to the detail page', async () => {
  mockApi()
  render(<App />)
  expect((await screen.findByRole('link', { name: '7/2026' })).getAttribute('href')).toBe('#/firs/f1')
})

test('a form panel closes on Escape and after a save, with the focus back on its opening line; other keys leave it open', async () => {
  mockApi()
  window.location.hash = '#/firs/f1/evidence'
  render(<App />)
  await screen.findByText(/not court-ready yet/)
  const panel = document.querySelector<HTMLDetailsElement>('.fir-part.shown details:has(> .record-form)')!
  panel.open = true
  fireEvent.keyDown(document, { key: 'Enter' })
  expect(panel.open).toBe(true)
  fireEvent.keyDown(document, { key: 'Escape' })
  expect(panel.open).toBe(false)
  expect(document.activeElement).toBe(panel.querySelector('summary'))
  fireEvent.keyDown(document, { key: 'Escape' })   // nothing open: nothing happens
  panel.open = true
  panel.querySelector('form')!.reset()   // a save that succeeded resets its form
  expect(panel.open).toBe(false)
  const other = document.createElement('form'); document.body.append(other); other.reset()   // a form outside a panel: nothing to close
  other.remove()
})

test('detail shows people with protected identity, deadlines and evidence', async () => {
  mockApi()
  window.location.hash = '#/firs/f1'
  render(<App />)
  expect(await screen.findByText(/identity protected/)).toBeTruthy()
  expect(await screen.findByText(/BNSS 187\(3\)/)).toBeTruthy()
  expect(await screen.findByText(/not court-ready yet/)).toBeTruthy()
})

test('detail withholds the complaint text when the API says so', async () => {
  routes['/api/firs/f1'] = { ...fir, contents_original: null, contents_withheld: true }
  mockApi()
  window.location.hash = '#/firs/f1'
  render(<App />)
  expect(await screen.findByText(/Complaint text withheld/)).toBeTruthy()
  expect(screen.queryByText('Fictional complaint text')).toBeNull()
  routes['/api/firs/f1'] = fir
})

test('language tool page converts a whole pasted text', async () => {
  mockApi()
  window.location.hash = '#/type'
  render(<App />)
  fireEvent.change(screen.getByLabelText('Typing language'), { target: { value: 'mr' } })
  fireEvent.change(screen.getByLabelText('Text'), { target: { value: 'police station, Pune.' } })
  fireEvent.click(screen.getByRole('button', { name: 'Convert all English-letter words' }))
  expect((screen.getByLabelText('Text') as HTMLTextAreaElement).value).toBe('पोलीस स्टेशन, पुणे.')
  // the typing box and its notes sit together in one card (board 17)
  expect(screen.getByLabelText('Text').closest('.card')?.textContent).toContain('Suggestions are spellings only')
})

test('shows an error when the server fails', async () => {
  vi.stubGlobal('fetch', vi.fn(async () => ({ ok: false, status: 500, json: async () => ({}) })))
  render(<App />)
  await waitFor(() => expect(screen.getAllByRole('alert')[0].textContent).toContain('500'))
})

test('without a session only the sign-in form shows; a wrong password says so; a good one opens the FIR list', async () => {
  setSession(null)
  const fetch = mockApi()
  render(<App />)
  expect(screen.queryByRole('navigation')).toBeNull()
  fireEvent.change(screen.getByLabelText('Username'), { target: { value: 'si.fictional' } })
  fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'wrong' } })
  fireEvent.click(screen.getByRole('button', { name: 'Sign in' }))
  expect((await screen.findByRole('alert')).textContent).toBe('Wrong username or password.')
  fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'fictional-pass-1' } })
  fireEvent.click(screen.getByRole('button', { name: 'Sign in' }))
  expect(await screen.findByRole('link', { name: '7/2026' })).toBeTruthy()
  expect(screen.getByRole('heading', { name: 'Welcome, SI New Login' })).toBeTruthy()   // the dashboard opens first
  const firCall = fetch.mock.calls.find(([url]) => url === '/api/firs?limit=51&offset=0')!
  expect((firCall[1] as RequestInit).headers).toEqual({ authorization: 'Bearer tok-new' })
  expect(screen.queryByRole('link', { name: 'AI settings' })).toBeNull() // only the state admin sees it
})

test('a 401 ends the session and shows the sign-in form; sign out does too', async () => {
  vi.stubGlobal('fetch', vi.fn(async () => ({ ok: false, status: 401, json: async () => ({}) })))
  render(<App />)
  expect(await screen.findByRole('heading', { name: 'Sign in' })).toBeTruthy()
  setSession(io)
  mockApi()
  cleanup()
  render(<App />)
  fireEvent.click(await screen.findByRole('button', { name: 'Sign out' }))
  expect(screen.getByRole('heading', { name: 'Sign in' })).toBeTruthy()
})

test('the Policies link opens the policies page for any signed-in user', async () => {
  mockApi()
  Object.assign(routes, { '/api/policies': [], '/api/policy-settings': [], '/api/stations': [], '/api/state-packs': [] })
  window.location.hash = '#/policies'
  render(<App />)
  expect(screen.getByRole('link', { name: 'Policies' }).getAttribute('href')).toBe('#/policies')
  expect(await screen.findByRole('heading', { name: 'Policies' })).toBeTruthy()
})

const admin: Session = { token: 'tok-admin', user: { id: 'u9', username: 'admin.fictional', full_name: 'Fictional Admin', rank: 'IG', role: 'state_admin', station_id: null, can_import: true, permissions: ['admin.manage', 'import.run'], case_scope: 'none' } }

test('the menu follows the account: station staff get the front desk, only the admin gets Admin and AI settings, import needs its permission', async () => {
  mockApi()
  const { unmount } = render(<App />)
  const nav = () => within(screen.getByRole('navigation', { name: 'Main' }))
  expect(nav().getByRole('link', { name: 'Front desk' })).toBeTruthy()
  expect(nav().queryByRole('link', { name: 'Admin' })).toBeNull()
  expect(nav().queryByRole('link', { name: 'Load data' })).toBeNull()
  unmount()
  setSession(admin)
  render(<App />)
  expect(nav().queryByRole('link', { name: 'Front desk' })).toBeNull()   // no station
  expect(nav().getByRole('link', { name: 'Admin' })).toBeTruthy()
  expect(nav().getByRole('link', { name: 'AI settings' })).toBeTruthy()
  expect(nav().getByRole('link', { name: 'Load data' })).toBeTruthy()
})

test('the Admin menu follows the permission admin.manage, not the role name', () => {
  mockApi()
  setSession({ ...admin, user: { ...admin.user, permissions: ['import.run'] } })
  const { unmount } = render(<App />)
  const nav = () => within(screen.getByRole('navigation', { name: 'Main' }))
  expect(nav().queryByRole('link', { name: 'Admin' })).toBeNull()
  unmount()
  setSession({ ...io, user: { ...io.user, role: 'state_security_cell', station_id: null, permissions: ['admin.manage'] } })
  render(<App />)
  expect(nav().getByRole('link', { name: 'Admin' })).toBeTruthy()
})

test('the Protected reads link follows the permission audit.read_protected, not the role name', async () => {
  mockApi()
  const { unmount } = render(<App />)
  const nav = () => within(screen.getByRole('navigation', { name: 'Main' }))
  expect(nav().queryByRole('link', { name: 'Protected reads' })).toBeNull()
  expect(nav().queryByRole('link', { name: 'Audit log' })).toBeNull()
  unmount()
  Object.assign(routes, { '/api/stations': [] })
  setSession({ ...io, user: { ...io.user, role: 'district_cell', permissions: ['audit.read_protected'] } })
  window.location.hash = '#/reads'
  render(<App />)
  expect(nav().getByRole('link', { name: 'Protected reads' }).getAttribute('href')).toBe('#/reads')
  expect(nav().getByRole('link', { name: 'Audit log' }).getAttribute('href')).toBe('#/audit')
  expect(await screen.findByRole('heading', { name: 'Who read protected victim details' })).toBeTruthy()
})

test('the State setup link follows the permissions pack.propose and pack.approve, not the role name', async () => {
  mockApi()
  Object.assign(routes, { '/api/pack-changes': { pack: { code: 'IN', name: 'National', version: '1', languages: ['en'], status: 'draft' }, changes: [], can_propose: false } })
  const nav = () => within(screen.getByRole('navigation', { name: 'Main' }))
  const { unmount } = render(<App />)
  expect(nav().queryByRole('link', { name: 'State setup' })).toBeNull()
  unmount()
  for (const permission of ['pack.propose', 'pack.approve']) {
    setSession({ ...io, user: { ...io.user, role: 'nodal_cell', permissions: [permission] } })
    window.location.hash = '#/state-setup'
    const shown = render(<App />)
    expect(nav().getByRole('link', { name: 'State setup' }).getAttribute('href')).toBe('#/state-setup')
    expect(await screen.findByRole('heading', { name: 'State setup and approvals' })).toBeTruthy()
    shown.unmount()
  }
})

test.each(['#/front-desk', '#/policies', '#/password', '#/import', '#/admin', '#/settings', '#/complaints/c1'])('the page at %s opens and a sign-out leaves the login screen', async (hash) => {
  mockApi()
  setSession(admin)
  window.location.hash = hash
  render(<App />)
  await waitFor(() => expect(screen.getByRole('main').textContent).not.toBe(''))
  expect(screen.queryByLabelText('Username')).toBeNull()
  fireEvent.click(screen.getByRole('button', { name: 'Sign out' }))
  expect(await screen.findByLabelText('Username')).toBeTruthy()
})

test('the screen language is chosen in the header, kept on the server, and the menu follows it; a refusal is shown', async () => {
  const fetch = mockApi()
  routes['/api/me/language'] = null
  const { unmount } = render(<App />)
  const nav = () => within(screen.getByRole('navigation'))
  fireEvent.change(screen.getByLabelText('Screen language'), { target: { value: 'mr' } })
  expect(await nav().findByRole('link', { name: 'एफआयआर' })).toBeTruthy()
  expect(fetch).toHaveBeenCalledWith('/api/me/language', expect.objectContaining({ method: 'PUT', body: JSON.stringify({ language: 'mr' }) }))
  expect(document.documentElement.lang).toBe('mr')
  expect(screen.getByRole('option', { name: /मराठी \(Marathi\) – भाषांतराचा मसुदा/ })).toBeTruthy()
  expect(screen.getByRole('button', { name: 'साइन आउट' })).toBeTruthy()
  unmount()
  // the next sign-in starts in the kept language; a refused change leaves it and says why
  delete routes['/api/me/language']
  render(<App />)
  fireEvent.change(screen.getByLabelText('स्क्रीनची भाषा'), { target: { value: 'ta' } })
  expect((await screen.findByRole('alert')).textContent).toBe('सर्व्हरने 404 उत्तर दिले')   // the server's answer in the screen language
  expect(nav().getByRole('link', { name: 'एफआयआर' })).toBeTruthy()
})

test('before sign-in the chosen screen language is used on the sign-in page', () => {
  setSession(null)
  mockApi()
  render(<App />)
  fireEvent.change(screen.getByLabelText('Screen language'), { target: { value: 'hi' } })
  expect(screen.getByRole('heading', { name: 'साइन इन' })).toBeTruthy()
  expect(screen.getByLabelText('यूज़रनेम')).toBeTruthy()
  fireEvent.change(screen.getByLabelText('यूज़रनेम'), { target: { value: 'si.fictional' } })
  fireEvent.change(screen.getByLabelText('पासवर्ड'), { target: { value: 'wrong-pass' } })
  fireEvent.click(screen.getByRole('button', { name: 'साइन इन करें' }))
  return screen.findByText('गलत यूज़रनेम या पासवर्ड।')
})

test('on a phone the menu folds behind one button, which says whether it is open and closes when a screen is chosen', async () => {
  mockApi()
  render(<App />)
  const toggle = screen.getByRole('button', { name: 'Menu' })
  expect(toggle.getAttribute('aria-expanded')).toBe('false')
  expect(document.getElementById(toggle.getAttribute('aria-controls')!)!.className).toBe('header-menu')
  fireEvent.click(toggle)
  expect(toggle.getAttribute('aria-expanded')).toBe('true')
  expect(document.getElementById('header-menu')!.className).toBe('header-menu open')
  window.location.hash = '#/type'
  window.dispatchEvent(new HashChangeEvent('hashchange'))
  await waitFor(() => expect(toggle.getAttribute('aria-expanded')).toBe('false'))
  fireEvent.click(toggle)
  fireEvent.click(screen.getByRole('link', { name: 'Type' }))   // the screen already shown: no hash change, the menu still folds
  expect(toggle.getAttribute('aria-expanded')).toBe('false')
})

test('the dashboard opens first: the deadlines of the officer\'s cases, most urgent first, each a link to its part of the case', async () => {
  mockApi()
  await new Promise((r) => setTimeout(r, 50))   // a link clicked in the test before may still be navigating
  window.location.hash = '#/'
  render(<App />)
  expect(await screen.findByRole('heading', { name: 'Welcome, SI Fictional Rao' })).toBeTruthy()
  const attention = within(await screen.findByRole('region', { name: 'Needs your attention' }))
  expect(attention.getByText('Critical')).toBeTruthy()                     // 2 days left: a word, not only a colour
  expect(attention.getByRole('link', { name: 'Open' }).getAttribute('href')).toBe('#/firs/f1/deadlines')
  expect(screen.getByRole('link', { name: 'Dashboard' }).getAttribute('aria-current')).toBe('page')
})

test('a part of the case opens as its own page from the sidebar; the whole case file is one link away', async () => {
  mockApi()
  window.location.hash = '#/firs/f1/evidence'
  render(<App />)
  expect(await screen.findByText(/not court-ready yet/)).toBeTruthy()
  const parts = within(screen.getByRole('navigation', { name: 'This case' }))   // its own group inside the sidebar
  expect(within(screen.getByRole('navigation', { name: 'Main' })).getByRole('link', { name: 'Evidence' })).toBeTruthy()
  expect(parts.getByRole('link', { name: 'Evidence' }).getAttribute('aria-current')).toBe('page')
  expect(parts.getAllByRole('link')).toHaveLength(17)
  expect(parts.getByRole('link', { name: 'Whole case file' }).getAttribute('href')).toBe('#/firs/f1')
  expect(document.querySelector('.fir-body')!.className).toBe('fir-body one-part')
})

test('the Case property link is for accounts of a station and opens the register at #/property', async () => {
  mockApi()
  Object.assign(routes, { '/api/property': { items: [], counts: {}, truncated: false } })
  const nav = () => within(screen.getByRole('navigation', { name: 'Main' }))
  const { unmount } = render(<App />)
  expect(nav().getByRole('link', { name: 'Case property' }).getAttribute('href')).toBe('#/property')
  unmount()
  setSession({ ...io, user: { ...io.user, station_id: null } })
  const second = render(<App />)
  expect(nav().queryByRole('link', { name: 'Case property' })).toBeNull()
  second.unmount()
  setSession(io)
  window.location.hash = '#/property'
  render(<App />)
  expect(await screen.findByRole('heading', { name: 'Case property (malkhana)' })).toBeTruthy()
})

test('the Forensic and medical link is for accounts of a station and opens the requests at #/expert', async () => {
  mockApi()
  Object.assign(routes, { '/api/expert-requests': { requests: [], counts: {} } })
  const nav = () => within(screen.getByRole('navigation', { name: 'Main' }))
  const { unmount } = render(<App />)
  expect(nav().getByRole('link', { name: 'Forensic and medical' }).getAttribute('href')).toBe('#/expert')
  unmount()
  setSession({ ...io, user: { ...io.user, station_id: null } })
  const second = render(<App />)
  expect(nav().queryByRole('link', { name: 'Forensic and medical' })).toBeNull()
  second.unmount()
  setSession(io)
  window.location.hash = '#/expert'
  render(<App />)
  expect(await screen.findByRole('heading', { name: 'Forensic and medical requests' })).toBeTruthy()
})

test('the Court and trial link is for accounts of a station and opens the tracker at #/court', async () => {
  mockApi()
  Object.assign(routes, { '/api/court': { cases: [], counts: {} } })
  const nav = () => within(screen.getByRole('navigation', { name: 'Main' }))
  const { unmount } = render(<App />)
  expect(nav().getByRole('link', { name: 'Court and trial' }).getAttribute('href')).toBe('#/court')
  unmount()
  setSession({ ...io, user: { ...io.user, station_id: null } })
  const second = render(<App />)
  expect(nav().queryByRole('link', { name: 'Court and trial' })).toBeNull()
  second.unmount()
  setSession(io)
  window.location.hash = '#/court'
  render(<App />)
  expect(await screen.findByRole('heading', { name: 'Court and trial tracker' })).toBeTruthy()
})

test('the Duty roster link is for accounts of a station and opens the roster at #/roster', async () => {
  mockApi()
  Object.assign(routes, { ['/api/duty-roster?stationId=' + io.user.station_id]: { from: '2026-11-24', rows: [], now: { shift: 'morning', on_duty: [] }, can_manage: false } })
  const nav = () => within(screen.getByRole('navigation', { name: 'Main' }))
  const { unmount } = render(<App />)
  expect(nav().getByRole('link', { name: 'Duty roster' }).getAttribute('href')).toBe('#/roster')
  unmount()
  setSession({ ...io, user: { ...io.user, station_id: null } })
  const second = render(<App />)
  expect(nav().queryByRole('link', { name: 'Duty roster' })).toBeNull()
  second.unmount()
  setSession(io)
  window.location.hash = '#/roster'
  render(<App />)
  expect(await screen.findByRole('heading', { name: 'Duty roster' })).toBeTruthy()
})

test('the 112 events link is for accounts of a station and opens the list at #/calls-112', async () => {
  mockApi()
  Object.assign(routes, { ['/api/calls-112?stationId=' + io.user.station_id]: { rows: [], can_handle: false } })
  const nav = () => within(screen.getByRole('navigation', { name: 'Main' }))
  const { unmount } = render(<App />)
  expect(nav().getByRole('link', { name: '112 events' }).getAttribute('href')).toBe('#/calls-112')
  unmount()
  setSession({ ...io, user: { ...io.user, station_id: null } })
  const second = render(<App />)
  expect(nav().queryByRole('link', { name: '112 events' })).toBeNull()
  second.unmount()
  setSession(io)
  window.location.hash = '#/calls-112'
  render(<App />)
  expect(await screen.findByRole('heading', { name: 'Incoming 112 events' })).toBeTruthy()
})

test('the Old to new law link is for every signed-in account and opens the finder at #/laws', async () => {
  mockApi()
  Object.assign(routes, { '/api/law-finder': { status: 'draft', note: '', entries: [] } })
  setSession({ ...io, user: { ...io.user, station_id: null } })
  window.location.hash = '#/'
  const { unmount } = render(<App />)
  expect(within(screen.getByRole('navigation', { name: 'Main' })).getByRole('link', { name: 'Old to new law' }).getAttribute('href')).toBe('#/laws')
  unmount()
  window.location.hash = '#/laws'
  render(<App />)
  expect(await screen.findByRole('heading', { name: 'Old law to new law' })).toBeTruthy()
})

test('an acting charge shows as a banner with the role and the last moment, in the screen language; none shows nothing', async () => {
  mockApi()
  setSession({ ...io, user: { ...io.user, acting: [{ role: 'sho', ends_at: '2026-11-20T18:29:59Z' }] } })
  const { unmount } = render(<App />)
  expect((await screen.findByRole('status')).textContent).toBe('Acting as SHO until 20 Nov 2026, 11:59 pm IST')
  unmount(); cleanup()
  setSession(io)
  render(<App />)
  await screen.findByRole('link', { name: '7/2026' })
  expect(screen.queryByRole('status')).toBeNull()
})

test('the Acting charge link shows only to a holder of the acting.grant permission', async () => {
  mockApi()
  setSession({ ...io, user: { ...io.user, permissions: [...(io.user.permissions ?? []), 'acting.grant'] } })
  const { unmount } = render(<App />)
  expect(await screen.findByRole('link', { name: 'Acting charge' })).toBeTruthy()
  unmount(); cleanup()
  setSession(io)
  render(<App />)
  await screen.findByRole('link', { name: '7/2026' })
  expect(screen.queryByRole('link', { name: 'Acting charge' })).toBeNull()
})

test('the tour starts by itself once per user on this browser; the top bar starts it again and opens the help chat', async () => {
  mockApi()
  const kept = new Map<string, string>()
  vi.stubGlobal('localStorage', { getItem: (k: string) => kept.get(k) ?? null, setItem: (k: string, v: string) => { kept.set(k, v) } })
  const { unmount } = render(<App />)
  expect(await screen.findByRole('dialog', { name: 'Welcome to Case Assistant' })).toBeTruthy()
  fireEvent.click(screen.getByRole('button', { name: 'End the tour' }))
  expect(screen.queryByRole('dialog')).toBeNull()
  unmount()
  render(<App />)
  await screen.findByRole('link', { name: '7/2026' })
  expect(screen.queryByRole('dialog')).toBeNull()   // seen: not again by itself
  fireEvent.click(screen.getByRole('button', { name: 'Help' }))
  expect(screen.getByRole('dialog', { name: 'Ask how to use the app' })).toBeTruthy()
  fireEvent.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Take the tour' }))
  expect(screen.getByRole('dialog', { name: 'Welcome to Case Assistant' })).toBeTruthy()
})

test('without browser storage the tour is only offered, never forced', async () => {
  mockApi()
  vi.stubGlobal('localStorage', { getItem: () => { throw new Error('blocked') }, setItem: () => { throw new Error('blocked') } })
  render(<App />)
  await screen.findByRole('link', { name: '7/2026' })
  expect(screen.queryByRole('dialog')).toBeNull()
  fireEvent.click(screen.getAllByRole('button', { name: 'Take the tour' })[0])
  fireEvent.click(screen.getByRole('button', { name: 'End the tour' }))
  expect(screen.queryByRole('dialog')).toBeNull()
})

// A screen added to the menu (screens.ts) but not routed in App.tsx would silently show the dashboard.
test('every screen in the menu opens its own page, none the dashboard in its place', async () => {
  const all: Session = { token: 'tok-all', user: { ...io.user, can_import: true,
    permissions: ['district.view', 'chargesheet.approve', 'audit.read_protected', 'pack.propose', 'acting.grant', 'admin.manage'] } }
  setSession(all)
  mockApi()
  const menu = screensFor(all.user)
  window.location.hash = '#/'
  render(<App />)
  // what a screen shows (a screen with no data yet may show only the server's refusal, which names what it asked for)
  const shown = () => document.querySelector('main')!.textContent ?? ''
  const welcome = 'Welcome, SI Fictional Rao'
  await waitFor(() => expect(shown()).toContain(welcome))
  const seen = new Set([shown()])
  for (const s of menu.filter((m) => m.href !== '#/')) {
    act(() => { window.location.hash = s.href; window.dispatchEvent(new HashChangeEvent('hashchange')) })
    await waitFor(() => expect(shown() !== '' && !shown().includes(welcome) && !seen.has(shown()), `${s.href} (${translate('en', s.label)}) shows “${shown()}”`).toBe(true))
    seen.add(shown())
  }
  expect(seen.size).toBe(menu.length)
})

test('the Help button opens and closes the chat, and the chat starts the tour', async () => {
  mockApi()
  render(<App />)
  await screen.findByRole('heading', { name: 'Welcome, SI Fictional Rao' })
  fireEvent.click(screen.queryByRole('button', { name: 'End the tour' }) ?? document.body)   // a first visit starts with the tour
  const help = screen.getByRole('button', { name: 'Help' })
  fireEvent.click(help)
  expect(help.getAttribute('aria-expanded')).toBe('true')
  fireEvent.click(help)
  expect(screen.queryByRole('dialog')).toBeNull()
  fireEvent.click(help)
  fireEvent.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Take the tour' }))
  expect(within(screen.getByRole('dialog')).getByRole('button', { name: 'Next' })).toBeTruthy()
  expect(help.getAttribute('aria-expanded')).toBe('false')
})
