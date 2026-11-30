// @vitest-environment jsdom
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { act, cleanup, fireEvent, render, screen, within } from '@testing-library/react'
import axe from 'axe-core'
import NoticeReplies from './NoticeReplies'
import { setSession } from './api'
import type { LateNotice } from './noticeTracker'

// Fictional data only.
const NOW = Date.parse('2026-11-28T12:00:00Z')
const late = (over: Partial<LateNotice> = {}): LateNotice => ({
  notice_id: 'n1', fir_id: 'f1', fir_no: 1, fir_year: 2026, station: 'Fictional North PS', kind: 'BNSS_94',
  addressee: 'Nodal Officer, Fictional Bank', status: 'sent', issued_at: '2026-11-10T05:00:00Z', reply_due_on: '2026-11-18', days_late: 10,
  replies: 0, last_reply_at: null, items_asked: 2, items_missing: 2, follow_up_id: null, follow_up_status: null, follow_up_sent_at: null, ...over,
})
const rows = [
  late(),
  late({ notice_id: 'n2', fir_id: 'f2', fir_no: 2, addressee: 'Nodal Officer, Fictional Telecom', status: 'reply_incomplete', days_late: 3,
    replies: 1, last_reply_at: '2026-11-26T06:00:00Z', items_missing: 1 }),
  late({ notice_id: 'n3', fir_id: 'f3', fir_no: 3, addressee: 'nodal officer, fictional bank', days_late: 2,
    follow_up_id: 'n9', follow_up_status: 'draft' }),
  late({ notice_id: 'n4', fir_id: 'f4', fir_no: 4, kind: 'CrPC_91', addressee: 'Nodal Officer, Fictional Telecom', days_late: 20, items_asked: 0, items_missing: 0,
    follow_up_id: 'n8', follow_up_status: 'sent', follow_up_sent_at: '2026-11-25T05:00:00Z' }),
]

function stub(answer: unknown = rows, post: { ok: boolean; status: number; body: unknown } = { ok: true, status: 201, body: { id: 'n10', fir_id: 'f1' } }) {
  const calls: { url: string; method: string }[] = []
  vi.stubGlobal('fetch', vi.fn(async (url: string, init?: { method?: string }) => {
    const method = init?.method ?? 'GET'
    calls.push({ url, method })
    if (method === 'POST') return { ok: post.ok, status: post.status, json: async () => post.body }
    return { ok: true, status: 200, json: async () => answer }
  }))
  return calls
}

beforeEach(() => {
  vi.useFakeTimers({ toFake: ['Date', 'setInterval', 'clearInterval'] })
  vi.setSystemTime(NOW)
  setSession({ token: 't', user: { id: 'u1', username: 'si.fictional', full_name: 'SI Fictional', rank: 'SI', role: 'io', station_id: 's1' } })
})
afterEach(() => { cleanup(); vi.useRealTimers(); vi.unstubAllGlobals(); setSession(null) })

test('the late notices by addressee, red group first, with the reply and the follow-up of each', async () => {
  stub()
  render(<NoticeReplies />)
  const bank = await screen.findByRole('table', { name: 'Late notices to Nodal Officer, Fictional Bank: 2' })
  const telecom = screen.getByRole('table', { name: 'Late notices to Nodal Officer, Fictional Telecom: 2' })
  expect(screen.getAllByRole('heading', { level: 2 }).map((h) => h.textContent)).toEqual(['Nodal Officer, Fictional Bank', 'Nodal Officer, Fictional Telecom'])
  expect(screen.getByText('2 notice(s) late, the oldest 10 day(s)')).toBeTruthy()
  expect(screen.getByText('2 notice(s) late, the oldest 20 day(s)')).toBeTruthy()

  const [one, three] = within(bank).getAllByRole('row').slice(1)
  expect(within(one).getByRole('link', { name: 'FIR 1/2026' }).getAttribute('href')).toBe('#/firs/f1/notices')
  expect(one.textContent).toContain('Fictional North PS')
  expect(one.textContent).toContain('BNSS 94: produce documents or data')
  expect(one.textContent).toMatch(/sent 10 Nov 2026/)
  expect(one.textContent).toContain('Reply was due 2026-11-18')
  expect(one.textContent).toContain('Critical')
  expect(one.textContent).toContain('10 day(s) late')
  expect(one.textContent).toContain('sent, waiting for reply')
  expect(one.textContent).toContain('2 of 2 item(s) still missing')
  expect(within(one).getByRole('button', { name: 'Draft a follow-up' })).toBeTruthy()

  expect(three.textContent).toContain('Action')
  expect(three.textContent).toContain('A follow-up draft is waiting to be signed.')
  expect(within(three).getByRole('link', { name: 'Open the Notices part' }).getAttribute('href')).toBe('#/firs/f3/notices')
  expect(within(three).queryByRole('button')).toBeNull()

  const [four, two] = within(telecom).getAllByRole('row').slice(1).sort((a, b) => (a.textContent!.includes('FIR 4') ? -1 : b.textContent!.includes('FIR 4') ? 1 : 0))
  expect(four.textContent).toContain('CrPC 91 (old law): produce documents')
  expect(four.textContent).toContain('Action')                        // 20 days late, but followed up
  expect(four.textContent).toMatch(/Follow-up sent 25 Nov 2026/)
  expect(four.textContent).not.toContain('still missing')             // no items listed on the notice
  expect(two.textContent).toContain('reply incomplete')
  expect(two.textContent).toMatch(/1 reply\(ies\), the last 26 Nov 2026/)
  expect(two.textContent).toContain('1 of 2 item(s) still missing')
})

test('one click drafts a follow-up, says where to sign it and reads the list again', async () => {
  const calls = stub()
  render(<NoticeReplies />)
  await screen.findAllByRole('table')
  await act(async () => { fireEvent.click(screen.getAllByRole('button', { name: 'Draft a follow-up' })[0]) })
  expect(calls.filter((c) => c.method === 'POST').map((c) => c.url)).toEqual(['/api/notice-replies/n1/follow-up'])
  expect((await screen.findByRole('status')).textContent).toBe("Follow-up drafted. Read, sign and send it on the case's Notices part.")
  expect(calls.filter((c) => c.method === 'GET')).toHaveLength(2)
})

test('a refused follow-up shows the server reason on its row', async () => {
  stub(rows, { ok: false, status: 409, body: { message: 'A follow-up to this addressee is already drafted or sent; open the Notices part.' } })
  render(<NoticeReplies />)
  await screen.findAllByRole('table')
  await act(async () => { fireEvent.click(screen.getAllByRole('button', { name: 'Draft a follow-up' })[0]) })
  expect((await screen.findByRole('alert')).textContent).toContain('already drafted or sent')
  expect(screen.getAllByRole('button', { name: 'Draft a follow-up' })[0]).toHaveProperty('disabled', false)
})

test('read again every minute; empty and refused answers', async () => {
  const calls = stub([])
  render(<NoticeReplies />)
  expect(await screen.findByText('No notice of yours is past its reply date.')).toBeTruthy()
  expect(calls).toHaveLength(1)
  expect(calls[0].url).toContain('/api/notice-replies')
  await act(async () => { vi.advanceTimersByTime(60_000) })
  expect(calls).toHaveLength(2)
  cleanup()
  vi.stubGlobal('fetch', vi.fn(async () => ({ ok: false, status: 500, json: async () => ({ message: 'Fictional failure' }) })))
  render(<NoticeReplies />)
  expect(await screen.findByRole('alert')).toBeTruthy()
})

test('the tracker has no accessibility faults axe can see', async () => {
  vi.useRealTimers()
  stub()
  render(<NoticeReplies />)
  await screen.findAllByRole('table')
  const result = await axe.run(document.body, { rules: { 'color-contrast': { enabled: false }, region: { enabled: false } } })
  expect(result.violations.map((v) => v.id)).toEqual([])
})
