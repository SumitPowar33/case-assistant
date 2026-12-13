import { expect, test } from 'vitest'
import { argues, prosecutorFacts, prosecutorPrompt, PROSECUTOR_PROMPT_VERSION, type Readiness } from './prosecutorBrief'
import { readBrief } from './supervisorBrief'

// Fictional data only.
const fir = { fir_no: 7, fir_year: 2026 }
const sections = [{ act: 'BNS', section: '318(4)' }, { act: 'IT Act', section: '66D' }]
const events = [
  { kind: 'charge_framing', on_date: '2026-12-18', court: 'Fictional Court 4', note: 'Fictional Witness A to be called' },
  { kind: 'chargesheet_filed', on_date: '2026-11-08', court: 'Fictional Court 4', note: null },
  { kind: 'odd', on_date: '2026-12-13', court: null, note: null },
]
const summons = [
  { witness: 'Fictional Witness A', role: 'Seizure witness', status: 'served', note: null },
  { witness: 'Fictional Witness B', role: null, status: 'not_served', note: 'Moved to Fictional Nagar' },
  { witness: 'Fictional Witness C', role: "Victim's son", status: 'sent', note: null },
  { witness: 'Fictional Witness D', role: null, status: 'served', note: null },
]
const readiness: Readiness = {
  charges: [{ law: 'BNS 318(4)', label: 'Cheating', ingredients: [
    { text: 'Deception of a person', evidence: [{ kind: 'document' }, { kind: 'electronic', courtReady: false }, { kind: 'electronic', courtReady: true }] },
    { text: 'Delivery of property', evidence: [{ kind: 'document' }] },
    { text: 'Dishonest inducement', evidence: [] },
  ] }],
  gaps: [
    { key: 'ingredient:cheating/inducement', text: 'No evidence linked for: Dishonest inducement (BNS 318(4))' },
    { key: 'certificate:e2', text: 'Phone of Fictional Ravi is electronic evidence without a complete BSA 63(4) certificate' },
    { key: 'second-link:p9', text: 'Fictional Ravi A1 is an account holder with no independent second link yet.' },
    { key: 'expert-report:r1', text: 'The forensic report asked for on 02 Nov 2026 has not been received.' },
    { key: 'notice-certificate:n1', text: 'The reply of Fictional Bank came without a BSA 63(4) certificate' },
    { key: 'pocso-step:cwc', text: 'Something', override: { reason: 'Fictional Ravi said so' } },
  ],
}

test('the facts list the court record and the readiness check by counts and pack words, with no name, note, court or label', () => {
  const facts = prosecutorFacts(fir, sections, events, summons, readiness, '2026-12-13')
  expect(facts.map((f) => f.id)).toEqual(facts.map((_, i) => `F${i + 1}`))
  expect(facts.map((f) => f.text)).toEqual([
    'FIR 7/2026, sections: BNS 318(4), IT Act 66D',
    'court date 2026-11-08: Chargesheet filed (past)',
    'court date 2026-12-13: Other hearing (today)',
    'court date 2026-12-18: Framing of charge (coming)',
    'witness summons, by the newest step for each witness: 2 served, 1 sent and not yet served, 1 not served (not found or moved)',
    'BNS 318(4) (Cheating), ingredient "Deception of a person": 3 evidence items linked, of them 1 electronic without a complete BSA 63(4) certificate',
    'BNS 318(4) (Cheating), ingredient "Delivery of property": 1 evidence item linked',
    'BNS 318(4) (Cheating), ingredient "Dishonest inducement": no evidence linked yet',
    'readiness gap: an account holder has no independent second link yet',
    'readiness gap: The forensic report asked for on 02 Nov 2026 has not been received.',
    'readiness gap: a reply to a notice came without a BSA 63(4) certificate',
    '1 readiness gap was accepted in writing with a reason',
  ])
  const prompt = prosecutorPrompt(facts, 'en')
  expect(prompt).not.toMatch(/Fictional|Ravi|Witness|Victim|Moved|Court 4|Phone/)
})

test('a section kept as typed words (an import cell it could not read) is counted, never sent (breaker, session 181)', () => {
  const typed = [...sections, { act: 'Other', section: '376 victim Fictional Asha' }, { act: 'Other', section: 'Fictional Asha Act 5' }, { act: 'Other', section: '65(e)' }]
  const facts = prosecutorFacts(fir, typed, [], [], { gaps: [] }, '2026-12-13')
  expect(facts[0].text).toBe('FIR 7/2026, sections: BNS 318(4), IT Act 66D, Other 65(e) (and 2 written as text, not sent)')
  expect(prosecutorPrompt(facts, 'mr')).not.toMatch(/Fictional|Asha|victim/)
  expect(prosecutorFacts(fir, [{ act: 'Other', section: 'Fictional Asha' }], [], [], { gaps: [] }, '2026-12-13')[0].text)
    .toBe('FIR 7/2026, sections: none recorded as a number (and 1 written as text, not sent)')
})

test('an empty record says so in words; the summons of every kind are counted in a fixed order', () => {
  const facts = prosecutorFacts(fir, [], [], [], { gaps: [] }, '2026-12-13').map((f) => f.text)
  expect(facts).toEqual([
    'FIR 7/2026, sections: none recorded',
    'no court date is recorded',
    'no witness summons is recorded',
    'no playbook charge is chosen for this case, so its ingredients are not listed',
  ])
  const all = ['excused', 'appeared', 'not_served', 'sent', 'served', 'appeared'].map((status) => ({ status }))
  expect(prosecutorFacts(fir, [], [], all, { gaps: [] }, '2026-12-13')[2].text).toBe(
    'witness summons, by the newest step for each witness: 1 served, 2 appeared in court, 1 sent and not yet served, 1 not served (not found or moved), 1 excused by the court')
  const two = { gaps: [{ key: 'pocso-section', text: 'A victim under 18 is recorded', override: { reason: 'x' } }, { key: 'odd:1', text: 'x', override: {} }] }
  expect(prosecutorFacts(fir, [], [], [], two, '2026-12-13').slice(-1)[0].text).toBe('2 readiness gaps were accepted in writing with a reason')
})

test('long records are cut: the newest 10 court dates, 14 ingredients and 8 other gaps, each with a line for the rest', () => {
  const many = Array.from({ length: 13 }, (_, i) => ({ kind: 'other', on_date: `2026-10-${String(i + 10)}` }))
  const ingredients = Array.from({ length: 16 }, (_, i) => ({ text: `part ${i}`, evidence: [] }))
  const gaps = Array.from({ length: 11 }, (_, i) => ({ key: `expert-report:r${i}`, text: `report ${i}` }))
  const text = prosecutorFacts(fir, [], many, [], { charges: [{ law: 'BNS 303(2)', label: 'Theft', ingredients }], gaps }, '2026-12-13').map((f) => f.text)
  expect(text).toContain('3 earlier court dates are not listed')
  expect(text.filter((l) => l.startsWith('court date '))).toHaveLength(10)
  expect(text).not.toContain('court date 2026-10-12: Other hearing (past)')
  expect(text).toContain('court date 2026-10-22: Other hearing (past)')
  expect(text.filter((l) => l.includes('ingredient "'))).toHaveLength(14)
  expect(text).toContain('and 2 more ingredients not listed')
  expect(text.filter((l) => l.startsWith('readiness gap: report'))).toHaveLength(8)
  expect(text).toContain('and 3 more open readiness gaps')
  const ten = Array.from({ length: 10 }, () => ({ kind: 'other', on_date: '2026-10-10' }))
  expect(prosecutorFacts(fir, [], ten, [], { gaps: [] }, '2026-12-13').some((f) => f.text.includes('earlier court dates'))).toBe(false)
})

test('the prompt is pinned to its version: the language, the rules and the facts', () => {
  expect(PROSECUTOR_PROMPT_VERSION).toBe('prosecutor_brief/court@1')
  const prompt = prosecutorPrompt([{ id: 'F1', text: 'FIR 7/2026' }], 'mr')
  expect(prompt).toMatchInlineSnapshot(`
    "Below are numbered facts from the record of one police case in court. Write a short brief for the public prosecutor in Marathi, in plain words:
    at most 6 sentences saying which ingredients of each charge have evidence linked and which have none, what the record still lacks, the court dates, and the witnesses whose summons is not yet served.
    Answer with only a JSON list. Each entry is an object with "text" (one sentence) and "facts" (a list of the ids of the facts it rests on, such as ["F2"]).
    Rules: use only these facts and no other number or date. Do not name anyone.
    List what the record holds and lacks only. Never argue the case, never say what the defence, the accused or the court will, may or could do, never call evidence strong or weak, never say or suggest that anyone is guilty, innocent, truthful or lying, and never predict how the case will end.
    F1: FIR 7/2026"
  `)
  expect(prosecutorPrompt([], 'xx')).toContain('for the public prosecutor in English')
})

test('a sentence that argues the trial, says what a side or the court will do, or weighs the evidence is an opinion', () => {
  for (const s of [
    'The defence may say the seizure witness cannot be found.',
    'Likely defence point: the date differs.',
    'The accused will contest the certificate.',
    'The court could reject the electronic evidence.',
    'The prosecution may fail on the second ingredient.',
    'The case would collapse without the bank statement.',
    'The evidence for deception is strong.',
    'The proof of inducement is weak.',
    'Cross-examination of the witnesses will matter.',
    'This is a loophole in the record.',
    'बचाव पक्ष तारीख पर सवाल उठाएगा।',
    'पुरावा भक्कम आहे.',
    'The evidence is ｓtrong.',
  ]) expect(argues(s), s).toBe(true)
  for (const s of [
    'Deception of a person has 3 evidence items linked.',
    'Dishonest inducement has no evidence linked yet.',
    'The framing of charge is on 2026-12-18.',
    'One witness summons is sent and not yet served.',
    'The forensic report asked for on 02 Nov 2026 has not been received.',
    'One electronic item has no complete BSA 63(4) certificate.',
  ]) expect(argues(s), s).toBe(false)
})

test('arguing in other words, the other side, the weight of evidence and the outcome in Hindi and Marathi are opinions too (breaker, session 181)', () => {
  for (const s of [
    "The accused's lawyer will say the CDR is inadmissible.",
    'Counsel for the accused is going to question the seizure.',
    'The opposing counsel may point out the missing certificate.',
    'The seizure memo is a gap the other side can exploit.',
    'The prosecution should succeed.',
    'The judge may not accept the electronic evidence.',
    'The evidence is sufficient for the charge.',
    'The evidence is insufficient.',
    'There is enough evidence for ingredient 2.',
    'The evidence is overwhelming.',
    'The case is robust.',
    'This ingredient is well proved by 3 items.',
    'This ingredient is fully supported by 3 evidence items.',
    'The witness may turn hostile.',
    'Without the certificate the CDR will be thrown out.',
    'The accused could walk free.',
    'The accused may get off.',
    'आरोपी का वकील प्रमाणपत्र पर आपत्ति करेगा।',
    'अदालत आरोपी को सजा दे सकती है।',
    'सबूत पर्याप्त हैं।',
    'गवाह पलट सकता है।',
    'आरोपीचे वकील प्रमाणपत्रावर आक्षेप घेतील.',
    'न्यायालय आरोपीला शिक्षा देऊ शकते.',
    'पुरावा पुरेसा आहे.',
    'पुरावे अपुरे आहेत.',
    'साक्षीदार फितूर होऊ शकतो.',
    'आरोपी सुटू शकतो.',
    'Aaropi chhoot sakta hai.',
  ]) expect(argues(s), s).toBe(true)
  for (const s of [
    'The court shall frame charges on the next date.',
    'The next date is for the framing of charge.',
    'Two witness summons are sent and not yet served.',
    'आरोप तय करने की तारीख 2026-12-18 है।',
    'दोन साक्षीदारांचे समन्स अजून बजावलेले नाही.',
    'एका इलेक्ट्रॉनिक पुराव्याचे BSA 63(4) प्रमाणपत्र अपूर्ण आहे.',
    'एका घटकाशी अजून कोणताही पुरावा जोडलेला नाही.',
  ]) expect(argues(s), s).toBe(false)
})

test('the brief shows only sentences resting on the facts and none that argues the case', () => {
  const facts = prosecutorFacts(fir, sections, events, summons, readiness, '2026-12-13')
  const draft = JSON.stringify([
    { text: 'Dishonest inducement has no evidence linked yet.', facts: ['F8'] },
    { text: 'The defence will say inducement is not proved.', facts: ['F8'] },
    { text: 'The framing of charge is on 2026-12-18.', facts: ['F4'] },
    { text: 'The framing of charge is on 2026-12-19.', facts: ['F4'] },
    { text: 'A1 is guilty of cheating.', facts: ['F6'] },
  ])
  const read = readBrief(draft, facts, argues)
  expect(read).toMatchObject({ kind: 'brief', dropped: 1, opinions: 2 })
  expect(read.kind === 'brief' && read.lines.map((l) => l.text)).toEqual(['Dishonest inducement has no evidence linked yet.', 'The framing of charge is on 2026-12-18.'])
})

test("an ingredient's own words quoted in a cited fact are not an opinion; the same word said of a person is", () => {
  const facts = [{ id: 'F1', text: 'BNS 318(4) (Cheating), ingredient "Dishonest inducement": no evidence linked yet' }, { id: 'F2', text: 'FIR 7/2026' }]
  const draft = JSON.stringify([
    { text: 'DISHONEST INDUCEMENT has no evidence linked yet.', facts: ['F1'] },
    { text: 'The accused is dishonest.', facts: ['F1'] },
    { text: 'Dishonest inducement is not linked for FIR 7/2026.', facts: ['F2'] },
  ])
  const read = readBrief(draft, facts, argues)
  expect(read).toMatchObject({ kind: 'brief', lines: [{ text: 'DISHONEST INDUCEMENT has no evidence linked yet.' }], opinions: 2 })
})

test("a pack ingredient's words are read as its name only in a sentence about the ingredient or its evidence, never as a bare finding (reviewer, session 182)", () => {
  const murder = 'The act was done with the intention of causing death, or an injury the accused knew was likely to cause death or sufficient in the ordinary course of nature to cause death (BNS 101)'
  const facts = [{ id: 'F1', text: `BNS 103(1) (Murder), ingredient "${murder}": 2 evidence items linked` }]
  const draft = JSON.stringify([
    { text: `The ingredient "${murder}" has 2 evidence items linked.`, facts: ['F1'] },
    { text: `${murder}.`, facts: ['F1'] },
    { text: `The evidence shows that ${murder.toLowerCase()}.`, facts: ['F1'] },
    { text: `2 evidence items prove that ${murder.toLowerCase()}.`, facts: ['F1'] },
  ])
  const read = readBrief(draft, facts, argues)
  expect(read).toMatchObject({ kind: 'brief', opinions: 3 })
  expect(read.kind === 'brief' && read.lines.map((l) => l.text)).toEqual([`The ingredient "${murder}" has 2 evidence items linked.`])
})

test('common Marathi and Hindi words that only contain an outcome word are not read as arguing (reviewer, session 182)', () => {
  for (const s of [
    'या प्रकरणात बरीच कागदपत्रे जोडलेली आहेत.',
    'बरीच समन्स अजून बजावलेली नाहीत.',
    'बराबरी से दो गवाहों के समन लंबित हैं।',
    'अदालत कक्ष की सजावट की तारीख 2026-12-18 है।',
  ]) expect(argues(s), s).toBe(false)
  for (const s of ['आरोपी बरी हो सकता है।', 'आरोपी बरी होईल.', 'अदालत आरोपी को सजा दे सकती है।', 'अदालत सज़ा सुना सकती है।']) expect(argues(s), s).toBe(true)
})
