import { expect, test } from 'vitest'
import { briefFacts, briefPrompt, gapText, rates, readBrief, type CaseRow, type Gap } from './supervisorBrief'

// Fictional data only.
const row = (over: Partial<CaseRow> = {}): CaseRow => ({
  fir_no: 7, fir_year: 2026, sections: 'BNS 318(4)', io_name: 'SI Fictional Asha',
  deadline_kind: 'chargesheet_custody', due_on: '2026-11-20', days_left: 6, report_status: 'submitted', ...over,
})
const gaps: Gap[] = [
  { key: 'ingredient:cheating/deception', text: 'No evidence linked for: Deception of a person (BNS 318(4))', override: null },
  { key: 'second-link:p9', text: 'Fictional Ravi A1 is an account holder with no independent second link yet (kyc).' },
  { key: 'certificate:e3', text: 'Phone dump of Fictional Ravi is electronic evidence without a complete BSA 63(4) certificate' },
  { key: 'ingredient:cheating/inducement', text: 'No evidence linked for: Inducement (BNS 318(4))', override: { reason: 'accepted in writing' } },
  { key: 'odd:x', text: 'Something with Fictional Name' },
]

test('the facts carry the table and the open gaps, but no name: not the IO, an account holder, an evidence label or a notice addressee', () => {
  const facts = briefFacts(row(), gaps, false)
  expect(facts.map((f) => f.id)).toEqual(['F1', 'F2', 'F3', 'F4', 'F5', 'F6', 'F7', 'F8'])
  expect(facts.map((f) => f.text)).toEqual([
    'FIR 7/2026, sections: BNS 318(4)',
    'nearest deadline: Chargesheet for an accused in custody, due on 2026-11-20 (6 days left)',
    'readiness gap: no evidence linked yet for the ingredient "Deception of a person" (BNS 318(4))',
    'readiness gap: an account holder has no independent second link yet',
    'readiness gap: an electronic item has no complete BSA 63(4) certificate',
    'readiness gap of another kind',
    "the final report was submitted and waits for the supervisor's decision",
    'an investigating officer is assigned',
  ])
  const all = briefPrompt(facts, 'en')
  expect(all).not.toMatch(/Fictional|Asha|Ravi|Inducement|Phone dump/)
  const notice = briefFacts(row({ deadline_kind: 'notice_reply:Fictional Bank', days_left: -2 }), [], false)
  expect(notice[1].text).toBe('nearest deadline: Reply to a notice, due on 2026-11-20 (overdue by 2 days)')
  expect(notice[2].text).toBe('the readiness check has no open gap')
})

test('a section kept as typed words is counted, never sent; the state acts and Other with a number go (breaker, session 181)', () => {
  const facts = briefFacts(row({ sections: 'BNS 318(4), MPID Act 3, Other 376 victim Fictional Asha, Other Fictional Ravi Act 5, SC/ST Act 3(1)(r)' }), [], false)
  expect(facts[0].text).toBe('FIR 7/2026, sections: BNS 318(4), MPID Act 3, SC/ST Act 3(1)(r) (and 2 written as text, not sent)')
  expect(briefPrompt(facts, 'en')).not.toMatch(/Fictional|Ravi|Asha/)
  expect(briefFacts(row({ sections: '' }), [], false)[0].text).toBe('FIR 7/2026, sections: none recorded')
})

test('each state of the report, the IO and the deadline is said in plain words', () => {
  const text = (r: Partial<CaseRow>, ioLeft = false) => briefFacts(row(r), [], ioLeft).map((f) => f.text).join(' | ')
  expect(text({ report_status: null })).toContain('the final report is not started; the investigating officer writes it')
  expect(text({ report_status: 'weird' })).toContain('not started')
  expect(text({ report_status: 'draft' })).toContain('a draft with the investigating officer')
  expect(text({ report_status: 'returned' })).toContain('returned to the investigating officer')
  expect(text({ report_status: 'approved' })).toContain('approved and waits to be signed')
  expect(text({ io_name: null })).toContain('no investigating officer is assigned; the supervisor assigns one')
  expect(text({}, true)).toContain('has left the station; the supervisor assigns a new one')
  expect(text({ days_left: 0 })).toContain('(due today)')
  expect(text({ deadline_kind: 'unknown_kind' })).toContain('nearest deadline: A deadline')
  expect(text({ deadline_kind: null, due_on: null, days_left: null, sections: '' })).toContain('no deadline is due')
  expect(text({ sections: '' })).toContain('sections: none recorded')
})

test('more than twelve open gaps are counted, not listed', () => {
  const many = Array.from({ length: 15 }, (_, i) => ({ key: `ingredient:c/i${i}`, text: `No evidence linked for: part ${i}` }))
  const facts = briefFacts(row(), many, false)
  expect(facts.filter((f) => f.text.startsWith('readiness gap:'))).toHaveLength(12)
  expect(facts.some((f) => f.text === 'and 3 more open readiness gaps')).toBe(true)
})

test('the prompt is in English with the language asked, and forbids rating, judging and predicting', () => {
  const p = briefPrompt(briefFacts(row(), [], false), 'mr')
  expect(p).toContain('in Marathi')
  expect(p).toContain('F1: FIR 7/2026')
  expect(p).toMatch(/Never rate, praise or blame an officer/)
  expect(p).toMatch(/never predict how the case will end/)
  expect(briefPrompt([], 'xx')).toContain('in English')
})

test('a sentence is shown only when it names known facts and holds only their numbers', () => {
  const facts = briefFacts(row(), gaps.slice(0, 1), false)
  const answer = JSON.stringify([
    { text: 'The chargesheet for FIR 7/2026 is due on 20 November 2026, in 6 days.', facts: ['F1', 'F2'] },
    { text: 'Evidence of deception is still to be linked (F3).', facts: ['F3', 'F3'] },
    { text: 'It is due in 9 days.', facts: ['F2'] },               // a number not in its facts
    { text: 'The report waits for your decision.', facts: ['F99'] }, // an unknown fact
    { text: 'No fact named.', facts: [] },
    { text: 'Facts not a list.', facts: 'F1' },
    { text: '', facts: ['F1'] },
    { text: 'x'.repeat(401), facts: ['F1'] },
    { text: 'The IO has been negligent.', facts: ['F5'] },
    { text: 'The accused is guilty.', facts: ['F1'] },
    { text: 'The case is likely to end in conviction.', facts: ['F1'] },
    { text: 'The chargesheet for FIR 7/2026 is due on 20 November 2026, in 6 days.', facts: ['F1', 'F2'] }, // repeated
    'not an object',
  ])
  const read = readBrief(`Here it is: ${answer}`, facts)
  expect(read.kind).toBe('brief')
  if (read.kind !== 'brief') return
  expect(read.lines.map((l) => l.text)).toEqual([
    'The chargesheet for FIR 7/2026 is due on 20 November 2026, in 6 days.',
    'Evidence of deception is still to be linked (F3).',
  ])
  expect(read.lines[1].facts.map((f) => f.id)).toEqual(['F3'])
  expect(read.dropped).toBe(7)
  expect(read.opinions).toBe(3)
})

test('numbers in Indian digits count as their value; an answer without a list is unreadable; at most eight sentences', () => {
  const facts = briefFacts(row(), [], false)
  const read = readBrief(JSON.stringify([{ text: 'आरोपपत्र ६ दिवसांत देय आहे.', facts: ['F2'] }]), facts)
  expect(read.kind === 'brief' && read.lines.length).toBe(1)
  expect(readBrief('The case is due soon.', facts)).toEqual({ kind: 'unreadable' })
  const ten = Array.from({ length: 10 }, (_, i) => ({ text: `Sentence ${'abcdefghij'[i]} on the report.`, facts: ['F4'] }))
  const capped = readBrief(JSON.stringify(ten), facts)
  expect(capped.kind === 'brief' && capped.lines.length).toBe(8)
})

test('rating, blaming, disciplining and predicting words are caught; plain briefing words are not', () => {
  for (const s of ['The IO was careless.', 'Poor work on this case.', 'The SHO should discipline the IO.', 'The officer failed in his duty.',
    'The IO performed well.', 'There is a good chance of success.', 'The accused will be acquitted.', 'A diligent officer.', 'Blame lies with the IO.'])
    expect(rates(s), s).toBe(true)
  for (const s of ['The chargesheet is due in 6 days.', 'The supervisor decides on the submitted report.', 'Evidence of deception is still to be linked.',
    'A new IO must be assigned.'])
    expect(rates(s), s).toBe(false)
})

// Found by Stryker (session 100): every word stem is caught with its endings, and the edges of the checks hold.
test('the rating words are caught in their other forms', () => {
  for (const s of ['He acted negligently.', 'Carelessness was seen.', 'Incompetence of staff.', 'Inefficiency in the work.', 'It was done efficiently.',
    'She worked diligently.', 'Slackness at the station.', 'He is blamed.', 'A faulty enquiry.', 'The IO is at fault.', 'Disciplinary action is due.', 'The IO was reprimanded.',
    'The IO is suspended.', 'A punishment is needed.', 'Warn the IO.', 'His performance.', 'The case scored low.', 'An acquittal is likely.',
    'It will probably fail.', 'The officers fail in their duty.', 'He failed his duty.'])
    expect(rates(s), s).toBe(true)
})

test('a deadline needs its kind, its day and its count; exactly twelve gaps are all listed', () => {
  const text = (r: Partial<CaseRow>) => briefFacts(row(r), [], false)[1].text
  expect(text({ due_on: null })).toBe('no deadline is due')
  expect(text({ deadline_kind: null })).toBe('no deadline is due')
  expect(text({ days_left: null })).toBe('no deadline is due')
  const twelve = Array.from({ length: 12 }, (_, i) => ({ key: `ingredient:c/i${i}`, text: `part ${i}` }))
  expect(briefFacts(row(), twelve, false).some((f) => f.text.includes('more open readiness gaps'))).toBe(false)
  const p = briefPrompt(briefFacts(row(), [], false), 'en').split('\n')
  expect(p[1]).toMatch(/^at most 5 sentences/)
  expect(p[2]).toMatch(/^Answer with only a JSON list/)
  expect(p[3]).toBe('Rules: use only these facts and no other number or date. Do not name anyone.')
})

test('the edges of a sentence: spaces tidied, 400 characters kept, odd ids dropped, a fact id of two digits is not a number', () => {
  const facts = briefFacts(row(), Array.from({ length: 12 }, (_, i) => ({ key: `ingredient:c/i${i}`, text: `No evidence linked for: part` })), false)
  expect(facts.map((f) => f.id)).toContain('F12')
  const read = readBrief(JSON.stringify([
    { text: '  The report   waits.  ', facts: [' F15 '] },
    { text: 'y'.repeat(400), facts: ['F1'] },
    { text: 'A gap is open (F12).', facts: ['F12'] },
    { text: 'Half known.', facts: ['F1', 'F99'] },
    { text: 'A number id.', facts: [2] },
    { text: 'No list.', facts: 'F1' },
  ]), facts)
  expect(read.kind === 'brief' && read.lines.map((l) => l.text)).toEqual(['The report waits.', 'y'.repeat(400), 'A gap is open (F12).'])
  expect(read.kind === 'brief' && read.dropped).toBe(3)
})

test('rating, blaming and predicting words are caught in Hindi and Marathi; plain briefing words are not (session 107)', () => {
  for (const s of ['जांच अधिकारी लापरवाह था।', 'तपास अधिकारी निष्काळजी होता.', 'यह खराब काम है।', 'आरोपी बरी होईल.', 'सजा होगी।', 'अधिकारी निलंबित किया जाए।'])
    expect(rates(s), s).toBe(true)
  for (const s of ['आरोपपत्र ६ दिन में देय है।', 'आरोपपत्र ६ दिवसांत द्यायचे आहे.', 'नया जांच अधिकारी नियुक्त करना है।'])
    expect(rates(s), s).toBe(false)
})

test('a rating word is caught through invisible characters and look-alike letters, as a judging word is', () => {
  // zero-width space and soft hyphen inside the word; a Cyrillic "а" in place of the Latin one
  for (const s of ['The officer was neg​ligent.', 'The work is care­less.', 'The officer is lаzy.']) {
    expect(rates(s), s).toBe(true)
  }
})

test('gaps the core words from the pack, a law, a kind and a day keep their text; a reply without its certificate names no addressee', () => {
  // the readiness answer's field is `text` (it was read as `message`, so every ingredient gap went as "undefined")
  const words = [
    { key: 'section-report:BNS 61(2)', text: 'BNS 61(2) was added on 2026-11-02 and the Magistrate has not been sent a report of it yet' },
    { key: 'pocso-step:cwc_report', text: 'The report to the Child Welfare Committee is not recorded yet (POCSO 19(6))' },
    { key: 'expert-report:r1', text: 'The forensic report asked for on 02 Nov 2026 has not been received.' },
    { key: 'notice-certificate:n1', text: 'The reply of Fictional Bank came without a BSA 63(4) certificate' },
  ].map((g) => gapText(g))
  expect(words).toEqual([
    'readiness gap: BNS 61(2) was added on 2026-11-02 and the Magistrate has not been sent a report of it yet',
    'readiness gap: The report to the Child Welfare Committee is not recorded yet (POCSO 19(6))',
    'readiness gap: The forensic report asked for on 02 Nov 2026 has not been received.',
    'readiness gap: a reply to a notice came without a BSA 63(4) certificate',
  ])
  expect(briefFacts(row(), [gaps[0]], false)[2].text).not.toContain('undefined')
})

test('a feature may add its own opinion test: such a sentence is counted with the opinions, not shown', () => {
  const facts = [{ id: 'F1', text: 'FIR 7/2026' }]
  const draft = JSON.stringify([{ text: 'FIR 7/2026 is in court.', facts: ['F1'] }, { text: 'The defence will attack FIR 7/2026.', facts: ['F1'] }])
  expect(readBrief(draft, facts)).toMatchObject({ lines: [{}, {}], opinions: 0 })
  expect(readBrief(draft, facts, (s) => s.includes('defence'))).toMatchObject({ lines: [{ text: 'FIR 7/2026 is in court.' }], opinions: 1 })
})

test("an ingredient gap quotes the pack's words, so a sentence naming the ingredient is shown and the same words said bare are not (reviewer, session 182)", () => {
  const murder = 'The act was done with the intention of causing death, or an injury the accused knew was likely to cause death (BNS 101)'
  const gap = { key: 'ingredient:murder/intention', text: `No evidence linked for: ${murder} (BNS 103(1))` }
  expect(gapText(gap)).toBe(`readiness gap: no evidence linked yet for the ingredient "${murder}" (BNS 103(1))`)
  expect(gapText({ key: 'ingredient:x/y', text: 'Some other wording' })).toBe('readiness gap: Some other wording')
  const facts = briefFacts(row(), [gap], false)
  const draft = JSON.stringify([
    { text: `The ingredient "${murder}" has no evidence linked yet.`, facts: ['F3'] },
    { text: `${murder}.`, facts: ['F3'] },
  ])
  const read = readBrief(draft, facts)
  expect(read).toMatchObject({ kind: 'brief', opinions: 1 })
  expect(read.kind === 'brief' && read.lines.map((l) => l.text)).toEqual([`The ingredient "${murder}" has no evidence linked yet.`])
})
