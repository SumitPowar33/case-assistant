// AI brief for the prosecutor on the Court and trial tracker (design board 12, item 13i, gateway feature prosecutor_brief).
// Plain logic, no screen: the facts of one case in court, the prompt sent to the gateway and the extra check of its answer.
// Only numbered facts the records already state go to the gateway: the FIR number and its sections, the court dates by
// stage and day, the summons counted by their newest step, each charge ingredient of the case's playbook with how many
// evidence items are linked to it, and the other open readiness gaps in words without a name (`gapText`). Never a witness,
// an evidence label, a court's or lab's name, a note or any text of the file, so it is offered on a protected case too.
// The brief lists what the record holds and lacks; it never argues the case, says what the defence or the court will do,
// rates the evidence or predicts the outcome (the board's "likely defence point" is left out on purpose: decision 106).
// Change PROSECUTOR_PROMPT_VERSION whenever the prompt text changes (the gateway logs it).
import en from './i18n/en.json'
import { foldQuestion } from './askFile'
import { gapText, sectionWords, type Fact, type Gap } from './supervisorBrief'
import { LANGUAGE_NAMES } from './statementTranslate'

export const PROSECUTOR_PROMPT_VERSION = 'prosecutor_brief/court@1'
const MAX_DATES = 10
const MAX_INGREDIENTS = 14
const MAX_GAPS = 8

export type CourtEvent = { kind: string; on_date: string }
export type SummonsStep = { status: string }
export type Section = { act: string; section: string }
type Evidence = { kind: string; courtReady?: boolean | null }
export type Readiness = {
  charges?: { law: string; label: string; ingredients: { text: string; evidence: Evidence[] }[] }[]
  gaps: Gap[]
}

const english = (key: string, fallback: string) => (en as Record<string, string>)[key] ?? fallback
const SUMMONS_ORDER = ['served', 'appeared', 'sent', 'not_served', 'excused'] as const
const SUMMONS_WORDS: Record<string, string> = {
  served: 'served', appeared: 'appeared in court', sent: 'sent and not yet served', not_served: 'not served (not found or moved)', excused: 'excused by the court',
}
const plural = (n: number, one: string, many: string) => `${n} ${n === 1 ? one : many}`

/** The numbered facts of one case in court, built only from its sections, court record and readiness check. */
export function prosecutorFacts(fir: { fir_no: number; fir_year: number }, sections: Section[], events: CourtEvent[],
  summons: SummonsStep[], readiness: Readiness, today: string): Fact[] {
  const lines = [`FIR ${fir.fir_no}/${fir.fir_year}, sections: ${sectionWords(sections.map((s) => `${s.act} ${s.section}`))}`]
  const dated = [...events].sort((a, b) => a.on_date.localeCompare(b.on_date)).slice(-MAX_DATES)
  if (dated.length === 0) lines.push('no court date is recorded')
  if (events.length > MAX_DATES) lines.push(`${events.length - MAX_DATES} earlier court dates are not listed`)
  dated.forEach((e) => lines.push(`court date ${e.on_date}: ${english(`courtKind.${e.kind}`, 'Other hearing')} (${
    e.on_date < today ? 'past' : e.on_date === today ? 'today' : 'coming'})`))
  const count = new Map<string, number>()
  summons.forEach((s) => count.set(s.status, (count.get(s.status) ?? 0) + 1))
  lines.push(summons.length === 0 ? 'no witness summons is recorded'
    : `witness summons, by the newest step for each witness: ${SUMMONS_ORDER.filter((k) => count.has(k)).map((k) => `${count.get(k)} ${SUMMONS_WORDS[k]}`).join(', ')}`)
  const charges = readiness.charges ?? []
  if (charges.length === 0) lines.push('no playbook charge is chosen for this case, so its ingredients are not listed')
  const ingredients = charges.flatMap((c) => c.ingredients.map((i) => {
    const notReady = i.evidence.filter((e) => e.kind === 'electronic' && e.courtReady !== true).length
    const linked = i.evidence.length === 0 ? 'no evidence linked yet' : `${plural(i.evidence.length, 'evidence item', 'evidence items')} linked${
      notReady ? `, of them ${notReady} electronic without a complete BSA 63(4) certificate` : ''}`
    return `${c.law} (${c.label}), ingredient "${i.text}": ${linked}`
  }))
  ingredients.slice(0, MAX_INGREDIENTS).forEach((l) => lines.push(l))
  if (ingredients.length > MAX_INGREDIENTS) lines.push(`and ${ingredients.length - MAX_INGREDIENTS} more ingredients not listed`)
  // ingredients and certificates of linked items are in the lines above; the other open gaps in words without a name
  const open = readiness.gaps.filter((g) => g.override == null && !g.key.startsWith('ingredient:') && !g.key.startsWith('certificate:'))
  open.slice(0, MAX_GAPS).forEach((g) => lines.push(gapText(g)))
  if (open.length > MAX_GAPS) lines.push(`and ${open.length - MAX_GAPS} more open readiness gaps`)
  const accepted = readiness.gaps.filter((g) => g.override != null).length
  if (accepted) lines.push(`${plural(accepted, 'readiness gap was', 'readiness gaps were')} accepted in writing with a reason`)
  return lines.map((text, i) => ({ id: `F${i + 1}`, text }))
}

/** The text sent to the gateway. Written in English whatever the screen language; the brief is in `language`. */
export function prosecutorPrompt(facts: Fact[], language: string): string {
  const into = LANGUAGE_NAMES[language] ?? 'English'
  return [
    `Below are numbered facts from the record of one police case in court. Write a short brief for the public prosecutor in ${into}, in plain words:`,
    'at most 6 sentences saying which ingredients of each charge have evidence linked and which have none, what the record still lacks, the court dates, and the witnesses whose summons is not yet served.',
    'Answer with only a JSON list. Each entry is an object with "text" (one sentence) and "facts" (a list of the ids of the facts it rests on, such as ["F2"]).',
    'Rules: use only these facts and no other number or date. Do not name anyone.',
    'List what the record holds and lacks only. Never argue the case, never say what the defence, the accused or the court will, may or could do, never call evidence strong or weak, never say or suggest that anyone is guilty, innocent, truthful or lying, and never predict how the case will end.',
    ...facts.map((f) => `${f.id}: ${f.text}`),
  ].join('\n')
}

// A sentence that argues the trial instead of listing the record: the defence, what the court or a side will or may do,
// or a judgment of the evidence's weight. Not shown (counted with the opinions). Hindi and Marathi words are drafts.
const ARGUES = /\bdefen[cs]e\b|\b(defending|rebut\w*|cross[- ]examin\w*|loophole\w*|lacuna\w*|lawyers?|counsel|advocates?|other side|opposing|opponents?)\b|\b(will|would|may|might|could|can|should|shall|must|likely|unlikely|expected to|bound to|going to|set to|able to)\b[^.;]{0,40}?\b(argue\w*|contest\w*|challeng\w*|object\w*|disput\w*|attack\w*|win\w*|lose|losing|convict\w*|acquit\w*|sentenc\w*|discharg\w*|reject\w*|believ\w*|succeed\w*|fail\w*|collapse\w*|say|says|claim\w*|question\w*|raise\w*|point\w* out|exploit\w*|accept\w*|doubt\w*|exclud\w*|rule\w* out)\b|\b(strong|stronger|strongest|weak|weaker|weakest|solid|shaky|watertight|airtight|compelling|convincing|conclusive|flimsy|hostile|inadmissib\w*|admissib\w*|sufficien\w*|insufficien\w*|enough|overwhelming|robust|adequate\w*|inadequate\w*|ample|(well|fully)[- ](proved|proven|supported|established|founded)|walk\w* free|get(s|ting)? off|thrown? out|chhoo?t\w*|sazaa?|bari (ho|kar)\w*)\b|बचाव|मजबूत|मज़बूत|कमजोर|कमज़ोर|कमकुवत|भक्कम|दोषसिद्ध|सिद्ध होगा|सिद्ध होईल|वकील|आपत्ति|आपत्ती|आक्षेप|हरकत|पर्याप्त|पुरेस|(पुराव|सबूत|साक्ष्य)[^.।]{0,30}अपुर|अपुर[^.।]{0,30}(पुराव|सबूत|साक्ष्य)|पलट|मुकर|फितूर|सजा(?!व)|सज़ा|शिक्षा दे|शिक्षा हो|शिक्षा सुना|छूट सक|छूट जा|(?<![\u0900-\u097F])बरी(?![\u0900-\u097F])|सुटू|सुटेल/i

/** True when a sentence argues the case, says what a side or the court will do, or weighs the evidence. */
export const argues = (sentence: string) => ARGUES.test(foldQuestion(sentence))
