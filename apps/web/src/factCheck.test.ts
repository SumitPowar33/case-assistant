import { expect, test } from 'vitest'
import { FACT_KINDS, FACT_PROMPT_VERSION, factPrompt, jsonList, locate, readFacts } from './factCheck'

// Fictional data only.
const TEXT = 'On 28 October 2026 at about 10:40 a caller said he was from my bank.\nI shared a code. Rs 40,000 went out of my\naccount 004512349876 by UPI to fictional@okdemo, UTR 432109876543.'
const draft = (list: unknown) => JSON.stringify(list)

test('the prompt carries the text between markers, the kinds, and asks for exact quotes and no names', () => {
  const p = factPrompt(TEXT)
  expect(p).toContain(`<<<\n${TEXT}\n>>>`)
  for (const k of FACT_KINDS) expect(p).toContain(k)
  expect(p).toContain('copied exactly')
  expect(p).toContain('Do not list names of people')
  expect(p).toContain('never guess')
  expect(FACT_PROMPT_VERSION).toMatch(/^fir_extract\//)
})

test('a quote is found exactly, or across a line break or doubled space, and the stored quote is the text itself', () => {
  expect(locate(TEXT, 'Rs 40,000')).toEqual({ at: TEXT.indexOf('Rs 40,000'), quote: 'Rs 40,000' })
  expect(locate(TEXT, '  Rs 40,000  ')?.quote).toBe('Rs 40,000')
  expect(locate(TEXT, 'out of my account 004512349876')).toEqual({ at: TEXT.indexOf('out of my'), quote: 'out of my\naccount 004512349876' })
  expect(locate(TEXT, 'Rs  40,000')?.quote).toBe('Rs 40,000')
  expect(locate(TEXT, 'Rs 40,000 (approx.)')).toBeNull()
  expect(locate(TEXT, 'rs 40,000')).toBeNull()   // letter case counts, as in the database
  expect(locate(TEXT, '   ')).toBeNull()
  expect(locate('a (b) c', '(b)')?.quote).toBe('(b)')
  expect(locate('a [b]  c', '[b] c')?.quote).toBe('[b]  c')   // special characters are taken as they are
})

test('facts that point at the text are kept in text order; the rest are counted and the missing kinds listed', () => {
  const r = readFacts(draft([
    { kind: 'amount', value: 'Rs 40,000', quote: 'Rs 40,000 went out' },
    { kind: 'date', value: '28 October 2026', quote: 'On 28 October 2026' },
    { kind: 'Account', value: '004512349876', quote: 'account 004512349876' },
    { kind: 'upi', value: 'fictional@okdemo', quote: 'by UPI to fictional@okdemo' },
    { kind: 'utr', value: '432109876543', quote: 'UTR 432109876543' },
    { kind: 'phone', value: '9800000000', quote: 'a caller said' },           // the number is not in the quote
    { kind: 'amount', value: 'Rs 50,000', quote: 'Rs 50,000 went out' },      // not in the text
    { kind: 'name', value: 'the caller', quote: 'a caller' },                 // not a kind
    { kind: 'amount', value: 'Rs 40,000', quote: 'Rs 40,000' },               // the same fact again: shown once, not counted as wrong
    { kind: 'amount', value: 'forty thousand', quote: 'Rs 40,000' },          // a number kind without digits
    { kind: 'time', value: '', quote: 'at about 10:40' },                     // no value
    { kind: 'time', value: 'x'.repeat(201), quote: 'at about 10:40' },
    { kind: 'time', value: '10:40', quote: 'x'.repeat(501) },
    'not an object', null, { kind: 3, value: 4, quote: 5 },
  ]), TEXT)
  expect(r.kind).toBe('facts')
  if (r.kind !== 'facts') return
  expect(r.facts.map((f) => `${f.kind}:${f.value}`)).toEqual(['date:28 October 2026', 'amount:Rs 40,000', 'account:004512349876', 'upi:fictional@okdemo', 'utr:432109876543'])
  expect(r.facts[2].quote).toBe('account 004512349876')
  expect(r.dropped).toBe(10)
  expect(r.missing).toEqual(['time', 'place', 'phone'])
})

test('digits agree whatever the separators, so a corrected number in another format still counts', () => {
  const r = readFacts(draft([{ kind: 'amount', value: '40000', quote: 'Rs 40,000' }]), TEXT)
  expect(r.kind === 'facts' && r.facts.length).toBe(1)
})

test('the list is found inside fences or a sentence; anything else is unreadable', () => {
  const list = [{ kind: 'amount', value: 'Rs 40,000', quote: 'Rs 40,000' }]
  for (const d of ['```json\n' + draft(list) + '\n```', 'Here are the facts: ' + draft(list) + ' Check them.', '[demo draft] ' + draft(list), '[note] [x] ' + draft(list) + ' [end]']) {
    const r = readFacts(d, TEXT)
    expect(r.kind === 'facts' && r.facts.length, d).toBe(1)
  }
  const empty = readFacts('[]', TEXT)
  expect(empty).toEqual({ kind: 'facts', facts: [], dropped: 0, missing: [...FACT_KINDS] })
  for (const d of ['No facts.', '[demo draft] Read the FIR text below', '{"kind":"amount"}', '[{"kind": broken}]', '']) expect(readFacts(d, TEXT)).toEqual({ kind: 'unreadable' })
})

test('at most 40 facts are shown', () => {
  const text = Array.from({ length: 50 }, (_, i) => `Rs ${i + 1}00`).join(', ')
  const r = readFacts(draft(Array.from({ length: 50 }, (_, i) => ({ kind: 'amount', value: `Rs ${i + 1}00`, quote: `Rs ${i + 1}00` }))), text)
  expect(r.kind === 'facts' && r.facts.length).toBe(40)
  expect(r.kind === 'facts' && r.dropped).toBe(0)
})

test('a quote of 500 characters and a value of 200 are the most taken; a bracket in a sentence is not read as the list', () => {
  const text = `Place ${'x'.repeat(600)} end. ${'z '.repeat(250).trim().replace(/ /g, '   ')}`
  const one = (value: number, quote: string) => readFacts(draft([{ kind: 'place', value: 'x'.repeat(value), quote }]), text)
  expect(one(200, 'x'.repeat(500))).toMatchObject({ dropped: 0, facts: [{ kind: 'place' }] })
  expect(one(201, 'x'.repeat(500))).toMatchObject({ dropped: 1, facts: [] })
  expect(one(200, 'x'.repeat(501))).toMatchObject({ dropped: 1, facts: [] })
  // found only with the extra spaces counted as one, and then longer than 500 characters in the text itself
  expect(readFacts(draft([{ kind: 'place', value: 'z', quote: 'z '.repeat(200).trim() }]), text)).toMatchObject({ dropped: 1, facts: [] })
  expect(readFacts(`The list [see below] follows: ${draft([{ kind: ' Place ', value: ' x ', quote: 'Place x' }])}`, text)).toMatchObject({ kind: 'facts', facts: [{ kind: 'place', value: 'x' }] })
  expect(readFacts('Nothing to list [none].', text)).toEqual({ kind: 'unreadable' })
})

test('the prompt text is pinned to its version: change the version when the words change', () => {
  expect([FACT_PROMPT_VERSION, factPrompt('Fictional text.')]).toMatchInlineSnapshot(`
    [
      "fir_extract/facts@1",
      "Read the FIR text below and list the facts in it of these kinds:
    date (of the offence or of an event), time, place, amount (money), utr (bank transaction reference), phone (a phone number), account (a bank account number), upi (a UPI id).
    Answer with only a JSON list. Each entry is an object with three strings: "kind" (one of the kinds above), "value" (the fact, short) and "quote" (the words of the FIR text it comes from, copied exactly, character for character, at most 200 characters).
    Rules: list only what the text says; never guess or complete a number. Do not list names of people. If the text has no fact of a kind, leave that kind out. If the text gives two different values for the same thing, list both.
    FIR text:
    <<<
    Fictional text.
    >>>",
    ]
  `)
})

test('a UTR or account number must stand in its quote, and a value or kind that is not a string is dropped', () => {
  const r = readFacts(draft([
    { kind: 'utr', value: '999999999999', quote: 'UTR 432109876543' },
    { kind: 'account', value: '999999999999', quote: 'account 004512349876' },
    { kind: 'place', value: 5, quote: 'my bank' },
    { kind: 7, value: 'bank', quote: 'my bank' },
  ]), TEXT)
  expect(r).toMatchObject({ kind: 'facts', facts: [], dropped: 4 })
})

test('a quote longer than 500 characters is dropped even when the words it points at are short', () => {
  const r = readFacts(draft([{ kind: 'place', value: 'bank', quote: `my${' '.repeat(600)}bank` }]), TEXT)
  expect(r).toMatchObject({ facts: [], dropped: 1 })
})

test('the exact words win over an earlier piece that differs only in spacing', () => {
  expect(locate('Rs  40 first, then Rs 40.', 'Rs 40')).toEqual({ at: 19, quote: 'Rs 40' })
})

test('the list of facts is taken from the answer, not an earlier bracketed number, however it is spaced', () => {
  expect(jsonList('See note [1]: [{"a":1}]')).toEqual([{ a: 1 }])
  expect(jsonList('See note [1]:\n[\n  {"a":1}\n]')).toEqual([{ a: 1 }])
  expect(jsonList('Nothing found: [ ]')).toEqual([])
})

// weekly review 28 Nov: a value that was only a part of a longer number in its quote passed
test('a number must stand whole in its quote, not as a part of a longer number', () => {
  const r = readFacts(draft([
    { kind: 'amount', value: '0,000', quote: 'Rs 40,000' },
    { kind: 'account', value: '4512349876', quote: 'account 004512349876' },
    { kind: 'utr', value: '432109876543', quote: 'UTR 432109876543' },
  ]), TEXT)
  expect(r.kind === 'facts' && r.facts.map((f) => f.value)).toEqual(['432109876543'])
  expect(r.kind === 'facts' && r.dropped).toBe(2)
})

test('the whole-number and whole-word checks', async () => {
  const { numberIn, wordsIn } = await import('./factCheck')
  expect(numberIn('Rs 9,80,000 on 21/08', '980000')).toBe(true)
  expect(numberIn('Rs 9,80,000', '80000')).toBe(false)
  expect(numberIn('21/08 Rs 5,000', '1085')).toBe(false)
  expect(numberIn('phone +91 90000 11111', '919000011111')).toBe(true)
  expect(numberIn('phone +91 90000 11111', '9000011111')).toBe(false)
  expect(numberIn('phone +91 90000 11111', '9000011111', true)).toBe(true)
  expect(numberIn('phone 09000011111', '9000011111', true)).toBe(true)
  expect(numberIn('phone 19000011111', '9000011111', true)).toBe(false)
  expect(numberIn('no number', '')).toBe(false)
  expect(wordsIn('on 21 Aug 2026', '21 aug')).toBe(true)
  expect(wordsIn('on 21 Aug 2026', '1 Aug')).toBe(false)
  expect(wordsIn('on 21 Aug 2026', '  ')).toBe(false)
})
