// @vitest-environment jsdom
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, within } from '@testing-library/react'
import AuditPage from './AuditPage'
import { setSession } from './api'
import { ScreenLangContext } from './i18n'

// Fictional data only.
beforeEach(() => setSession({ token: 't', user: { id: 'u1', username: 'sho.one', full_name: 'SHO One', rank: 'Insp', role: 'sho', station_id: 's1', permissions: ['audit.read_protected'] } }))
afterEach(() => { cleanup(); vi.unstubAllGlobals(); setSession(null) })

const stations = [{ id: 's1', state_code: 'IN', district: 'Demo District', name: 'Demo Cyber PS' }, { id: 's2', state_code: 'IN', district: 'Other District', name: 'Demo Far PS' }]
const entry = (kind: string, what: string, extra = {}) => ({ kind, at: '2026-11-01T10:00:00Z', who_name: 'SI Fictional Asha', who_rank: 'SI', what, reason: null, about: null, fir_id: null, fir_ref: null, ...extra })

function stub(answer: (url: string) => { status: number; body: unknown }) {
  const urls: string[] = []
  vi.stubGlobal('fetch', vi.fn(async (url: string) => {
    urls.push(url)
    if (url === '/api/stations') return { ok: true, status: 200, json: async () => stations }
    // the cases, the AI entries and the state's counts have their own tests (AuditAi.test.tsx); here they are empty
    if (url.startsWith('/api/audit-log/cases') && !url.includes('s2')) return { ok: true, status: 200, json: async () => [] }
    if (url.startsWith('/ai/v1/ai-events')) return { ok: true, status: 200, json: async () => ({ events: [] }) }
    const a = answer(url)
    return { ok: a.status < 300, status: a.status, json: async () => a.body }
  }))
  return urls
}

test('one table shows reads, accepted gaps and admin changes with kind, reason and a link to the case', async () => {
  const urls = stub(() => ({ status: 200, body: [
    entry('protected_read', 'fir_text', { fir_id: 'f1', fir_ref: '2026/7' }),
    entry('override', 'ingredient:cheating/delivery', { reason: 'Fictional reason to accept', about: 'Property was delivered (BNS 318(4))', fir_id: 'f1', fir_ref: '2026/7' }),
    entry('override_withdrawn', 'ingredient:cheating/delivery', { reason: 'Fictional withdrawal' }),
    entry('admin_action', 'user_disabled', { reason: 'Fictional reason: left the force' }),
    entry('audit_export', 'case', { reason: 'Fictional court asked', fir_id: 'f1', fir_ref: '2026/7' }),
  ] }))
  render(<AuditPage />)
  const rows = within(await screen.findByRole('table', { name: 'Audit log of this police station, newest first' })).getAllByRole('row')
  expect(rows).toHaveLength(6)
  expect(rows[1].textContent).toContain('Protected details read')
  expect(rows[1].textContent).toContain('FIR text')
  expect(within(rows[1]).getByRole('link', { name: 'FIR 2026/7' }).getAttribute('href')).toBe('#/firs/f1')
  expect(rows[2].textContent).toContain('Gap accepted')
  // the gap is named in words, not by its stored key
  expect(rows[2].textContent).toContain('No evidence linked for an ingredient: Property was delivered (BNS 318(4))')
  expect(rows[2].textContent).not.toContain('ingredient:cheating')
  expect(rows[3].textContent).toContain('No evidence linked for an ingredient (ingredient:cheating/delivery)')
  expect(rows[2].textContent).toContain('Fictional reason to accept')
  expect(rows[3].textContent).toContain('Acceptance withdrawn')
  expect(rows[4].textContent).toContain('Admin change')
  expect(rows[4].textContent).toContain('Account disabled')
  expect(rows[5].textContent).toContain('Case audit exported')
  expect(rows[5].textContent).toContain('Audit entries of one case')
  expect(rows[5].textContent).toContain('Fictional court asked')
  expect(urls).toContain('/api/audit-log?stationId=s1&limit=100&offset=0')
  expect(screen.queryByRole('button', { name: 'Older' })).toBeNull()
})

test('a written reason withheld by the server says why it is missing', async () => {
  stub(() => ({ status: 200, body: [entry('override', 'certificate:x', { reason: null, reason_withheld: true, fir_id: 'f1', fir_ref: '2026/7' })] }))
  render(<AuditPage />)
  const rows = within(await screen.findByRole('table', { name: 'Audit log of this police station, newest first' })).getAllByRole('row')
  expect(rows[1].textContent).toContain('Reason: The officers\' written reasons are left out')
})

test('an empty log says so; another station shows the server refusal, not the rows before; pages walk older and newer', async () => {
  const full = Array.from({ length: 100 }, (_, i) => entry('protected_read', 'people', { at: `2026-11-01T10:${String(i % 60).padStart(2, '0')}:00Z` }))
  const urls = stub((url) => url.includes('s2') ? { status: 403, body: {} } : url.includes('offset=100') ? { status: 200, body: [] } : { status: 200, body: full })
  render(<AuditPage />)
  await screen.findByRole('table')
  fireEvent.click(screen.getByRole('button', { name: 'Older' }))
  expect(await screen.findByText('Nothing in the audit log of this police station.')).toBeTruthy()
  fireEvent.click(screen.getByRole('button', { name: 'Newer' }))
  await screen.findByRole('table')
  expect(urls.some((u) => u.endsWith('offset=0'))).toBe(true)
  fireEvent.change(screen.getByLabelText('Police station'), { target: { value: 's2' } })
  expect((await screen.findByRole('alert')).textContent).toContain('403')
  expect(screen.queryByRole('table')).toBeNull()
  // without the station's cases there is no export, and the screen says so
  expect(await screen.findByText(/One case cannot be exported here: .*403/)).toBeTruthy()
  expect(screen.queryByRole('button', { name: 'Save the file' })).toBeNull()
})

test('an account without a station starts on the first station; no station at all says so; a refused station list is shown', async () => {
  setSession({ token: 't', user: { id: 'u0', username: 'platform', full_name: 'Platform Admin', rank: 'Admin', role: 'state_admin', station_id: null, permissions: ['audit.read_protected'] } })
  const urls = stub(() => ({ status: 200, body: [entry('protected_read', 'people', { fir_id: 'f9', fir_ref: null })] }))
  render(<AuditPage />)
  expect(screen.getByText('Loading…')).toBeTruthy()
  const table = await screen.findByRole('table')
  expect(urls).toContain('/api/audit-log?stationId=s1&limit=100&offset=0')
  expect(within(table).getByRole('link', { name: 'FIR' }).getAttribute('href')).toBe('#/firs/f9')
  cleanup()

  vi.stubGlobal('fetch', vi.fn(async () => ({ ok: true, status: 200, json: async () => [] })))
  render(<AuditPage />)
  expect(await screen.findByText('Nothing in the audit log of this police station.')).toBeTruthy()
  expect(screen.queryByRole('table')).toBeNull()
  cleanup()

  vi.stubGlobal('fetch', vi.fn(async () => ({ ok: false, status: 403, json: async () => ({}) })))
  render(<AuditPage />)
  expect((await screen.findByRole('alert')).textContent).toContain('403')
})

test('the AI counts of the state are on the same screen, under the log', async () => {
  stub((url) => url.startsWith('/ai/v1/ai-use/summary')
    ? { status: 200, body: { days: 30, features: [{ feature: 'case_qa', label: 'Answer questions about the case file', asked: 4, accepted: 2, edited: 0, rejected: 1, refused: 1, failed: 0, embedded: 0 }] } }
    : { status: 200, body: [] })
  render(<AuditPage />)
  const table = await screen.findByRole('table', { name: 'AI use, by feature' })
  expect(table.textContent).toContain('Answer questions about the case file')
  expect(screen.getByText('Nothing in the audit log of this police station.')).toBeTruthy()
})

test('in Marathi an accepted gap of an ingredient carries the playbook\'s draft text under it (item 3)', async () => {
  stub((url) => url === '/api/playbooks/texts?language=mr' ? { status: 200, body: { status: 'draft', texts: { 'Property was delivered': 'मालमत्ता दिली गेली' } } }
    : { status: 200, body: [entry('override', 'ingredient:cheating/delivery', { reason: 'Fictional reason', about: 'Property was delivered', fir_id: 'f1', fir_ref: '2026/7' }),
      entry('override', 'certificate:x', { about: 'E1' })] })
  render(<ScreenLangContext.Provider value="mr"><AuditPage /></ScreenLangContext.Provider>)
  expect((await screen.findByText('मालमत्ता दिली गेली')).getAttribute('lang')).toBe('mr')
  expect(screen.getAllByRole('note').length).toBeGreaterThan(0)
})
