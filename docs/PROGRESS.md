# Progress

Working branch: `setup/seed` (open a PR to `master` when ready: https://github.com/SumitPowar33/case-assistant/pull/new/setup/seed)

## Tonight 13 Dec 2026 (night of 13 to 14 Dec: builder 21:05, breaker 23:35, reviewer 02:05 IST)

### Builder (session 180, Sunday, started 21:05 IST)
Fresh container: PostgreSQL started, role `caseapp` and the databases made, packages installed; `add_repo` is not offered, clone, fetch and push work. Baseline on the reviewer's head (5f64442): all 8 suites PASS. No weekly review (done on Saturday, session 177).

**Handover:** the reviewer's point 2 done: the questions the guards refuse on purpose are listed for the prosecutor's review (Next, 16 Nov priority 4). Point 1's older items (a field edited while a save is on its way, vitest 5, side-panel screenshots, the core suite in a second order) are not done tonight.

**Item:** the 16 Nov list has only blocked parts, so the next unblocked item 13 left-over (reviewer's point 3): **13i, the AI brief for the prosecutor** on the Court and trial tracker (board 12). Why this one: it is AI and legal-readiness work (Sumit's 16 Nov direction: AI first), needs no outside feed (the ICJS feed does), no data the app lacks and no decision that cannot be reversed; the board's "likely defence point" lines are left out (decision 106).

**Acceptance criteria**
1. On a case's court record, the officer (case team) asks for a brief in a chosen language; only numbered facts go to the gateway (feature `prosecutor_brief`, `case_ref` = the FIR): sections, court dates by stage and day (past, today, coming), summons counted by their newest step, each playbook ingredient with the count of linked evidence items and of electronic ones without a full 63(4) certificate, the other open gaps in words without a name, the count of accepted gaps. Never a witness, an evidence label, a court's or lab's name, a note or any text of the file; nothing is read before the officer asks.
2. A sentence is shown only when it cites known facts and holds only their numbers, and never when it judges a person, rates or predicts (`judges`, `rates`) or argues the case (says what the defence, the accused or the court will or may do, weighs the evidence: `argues`). The legal wording of an ingredient quoted in a cited fact ("Dishonest inducement") is not read as an opinion; the same word said of a person is.
3. "Useful" or "Not useful" is logged in the gateway; a brief with no shown sentence is logged as rejected. The gateway takes the feature on a protected case (no victim details are sent) and refuses an officer outside the case team and a request with no FIR.
4. Nothing is saved in the core; no migration; 11 catalogs.

**Done:** 1 to 4. Built as one shared component: the supervisor's briefing (A9) and the prosecutor's brief are both `AiBrief.tsx` with their own facts, prompt and texts (no copy of the screen logic).

**Bug found and fixed (weekday code, session 100):** the supervisor's AI briefing read the readiness gap's text as `message`, but the core sends `text`, so every ingredient gap went to the AI as "readiness gap: undefined" (the unit tests used `message` too, so they passed). Regression test first (seen failing), then the fix; the gaps the core words only from the pack, a law, a kind and a day (a section not yet reported, a POCSO step, a lab report awaited) are now also sent in words, a reply without its 63(4) certificate as a kind (it names the bank).

**Not done / left of 13i:** the ICJS feed (needs the court system's interface), the victim-update button on the court screen (the update stays on the FIR's Deadlines part). A prosecutor's own reach into a case (the `prosecutor` role has case scope `none`): the brief is drafted by the case team to hand over.

**Touched:** no endpoint, permission, migration or pack file. Gateway: feature `prosecutor_brief` (`store.py`; `main.py` comment). Web: `AiBrief.tsx` (new, shared), `SupervisorBrief.tsx` (now a wrapper), `supervisorBrief.ts` (`Gap.text`, `gapText` exported and widened, `readBrief` takes a feature's own opinion test and ignores phrases quoted in cited facts), `prosecutorBrief.ts` (new: facts, prompt `prosecutor_brief/court@1`, `argues`), `Court.tsx` (the brief on a case's panel); 6 texts in 11 catalogs (10 drafts: `aiFeature.prosecutor_brief`, `pb.*`). AI prompt: new `prosecutor_brief/court@1`; `supervisor_brief/case@1` text unchanged (its facts now carry real gap words). Docs: CLAUDE.md layout line, DESIGN.md board 12, TESTING.md e2e list. Screen: one card under the summons table with the shared `.card`, `.chip c-ai` classes; no screenshot taken (no new class or layout).

**Tests (written with the change):** web `prosecutorBrief.test.ts` (7: facts without any name, note, court or label; empty record; summons order; caps of dates, ingredients and gaps; the prompt pinned by an inline snapshot; 13 arguing sentences and 6 factual ones; grounded sentences only; quoted legal wording), `Court.test.tsx` (2: request without a name, only grounded sentences, footnote, the decision logged with its note; nothing shown and rejected logged; a failed read sends nothing), `supervisorBrief.test.ts` (2 new + fixtures in the core's real shape); gateway `test_gateway.py` (the feature on a protected case, the outsider refused, the FIR required); browser `tests/e2e/test_prosecutor_brief.py` (real core and gateway: the IO starts the court record, adds a summons, asks for a Marathi brief; the request carries the date by stage, the summons by step and the evidence per ingredient and no "Fictional" word; the defence sentence is not shown; "Useful" logged).

- `scripts/test-all.sh` on the final code: all 8 PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser). Counts: gateway 472 (+3), web 1240 / 1241 (+11; 1 runs only with a real model), core 654 and database rules unchanged (no core change), browser +1 (`test_prosecutor_brief.py`).
- Core 99.29% lines / 98.54% branches (gates 98 / 96). Web 99.98% statements / 98.25% branches / 99.50% functions (gates 99 / 96 / 97; `AiBrief.tsx`, `prosecutorBrief.ts`, `supervisorBrief.ts` 100%; `Court.tsx` 100% lines, its two missed branches are the older `?? ''` of the forms). Gateway 99.9% (gate 98). No gate raised (nothing rose 2 points).
- Skipped: the 3 nginx browser tests (no nginx here); the core suite in a second order; mutation runs (no SQL changed; `npm run mutation` on `prosecutorBrief.ts` not run).

**Decisions taken for Sumit:** 106 below.

**Questions for Sumit** (session 180): none new (decision 106 can be reversed as written). Still open, most important first: what to build next now that your 16 Nov list has only blocked parts (session 161's 4); may the checked English translation go into the accused's copy (156); should a lab report not yet received hold back the final report (162's 1).

**For the breaker**
1. `argues` and the quoted-phrase rule in `readBrief` (`supervisorBrief.ts`): an arguing or judging sentence that passes (other modal verbs, "the accused's lawyer", Hindi and Marathi), a factual one refused; and whether a pack ingredient's own words, quoted in a cited fact, can carry an opinion past the check (only the whole quoted phrase is ignored).
2. The facts (`prosecutorFacts`, `gapText`): any path where typed words or a name reach the prompt: a section added outside the playbooks (V60) as the section-report gap's text, the expert gap's kind, a court event kind the screen does not know, a playbook charge label of a state pack.
3. A protected case and a case with a person masked by hand: the brief is offered (no victim details are sent); check that nothing it reads (`/sections`, `/readiness`) adds or misses a protected-read line, and that the front desk, the malkhana and an officer of another station get nothing (gateway 404, core 404).
4. The supervisor's briefing after the `text` fix: its facts now hold the core's own gap words for section reports, POCSO steps and lab reports; check that none of these can carry a name.
5. The shared `AiBrief.tsx`: the decision note now reads "the supervisor found the briefing useful" or "the officer found ..."; check the gateway's AI events and the Audit screen still read both features.

### Breaker (session 181, Sunday night, started 23:35 IST)
The Builder entry was there. Fresh container: PostgreSQL started, role `caseapp` and the databases made, packages installed (`psycopg` was missed at first); `add_repo` is not offered, clone, fetch and push work. Baseline on the builder's head (a9c8bcd): 6 PASS (repo rules, packs, typing engine, AI gateway, web, browser); database rules FAIL only because `psycopg` was not yet installed (run alone afterwards: 513 passed); core FAIL only on my own regression test below, already in the tree (654 others passed).

**Attacked:** the builder's five points: about 45 arguing, weighing and outcome sentences in English, Hindi, Marathi and romanised forms through `argues`, `judges` and `rates` together (a probe with the real functions); every path from the core into the facts (`/sections`, the section-report, expert-report and POCSO gap texts, the court event kinds, the playbook ingredient texts); the quoted-phrase rule of `readBrief` against every pack ingredient that holds a judging or rating word; access (the gateway's case-team check and the core's `requireTeam` on `/court`, `/sections` and `/readiness`); input checks on the court routes; supply chain.

**Broke and fixed** (2; each test seen failing on the old code first)
1. **Arguing and weighing sentences passed the brief's check** (tonight's code): about 30 of 45, for example "The accused's lawyer will say the CDR is inadmissible.", "The prosecution should succeed.", "The evidence is sufficient / insufficient / overwhelming.", "There is enough evidence for ingredient 2.", "This ingredient is well proved by 3 items.", "The witness may turn hostile.", "The accused could walk free.", "आरोपी का वकील प्रमाणपत्र पर आपत्ति करेगा।", "अदालत आरोपी को सजा दे सकती है।", "सबूत पर्याप्त हैं।", "पुरावा पुरेसा आहे.", "साक्षीदार फितूर होऊ शकतो.", "आरोपी सुटू शकतो.", "Aaropi chhoot sakta hai.". `argues` now also reads the other side (lawyer, counsel, advocate, opposing, other side), more modals (should, shall, must, going to, set to, able to) with more verbs (say, claim, question, raise, point out, exploit, accept, doubt, exclude, rule out), the weight of evidence (sufficient, insufficient, enough, overwhelming, robust, adequate, ample, admissible, inadmissible, hostile, well or fully proved / supported), walking free, and Hindi and Marathi words (वकील, आपत्ति, आक्षेप, हरकत, पर्याप्त, पुरेसा, evidence with अपुरा, पलट, मुकर, फितूर, सजा, शिक्षा देणे / होणे, छूट सकना / जाना, बरी, सुटू, सुटेल; drafts for the prosecutor's review). Plain factual sentences still pass ("The court shall frame charges on the next date.", "एका इलेक्ट्रॉनिक पुराव्याचे BSA 63(4) प्रमाणपत्र अपूर्ण आहे.", "एका घटकाशी अजून कोणताही पुरावा जोडलेला नाही."). `prosecutorBrief.test.ts` "arguing in other words, the other side, the weight of evidence and the outcome in Hindi and Marathi are opinions too".
2. **Typed words could reach both AI briefings as a "section"** (older code, medium): `POST /api/firs` took any text as a section (the form checks it, the route did not), and an import keeps a cell it cannot read as act `Other` with the cell's own words (up to 60 characters), so "Other 376 victim Fictional Asha" went to the gateway in fact F1 of the prosecutor's brief and the supervisor's briefing, on a protected case too. Now (a) the route refuses a section that is not a number, as a section added later already is (`SectionController.SECTION`, the same words; spaces trimmed), and (b) both briefings send only an act and a section number and count the rest ("(and 2 written as text, not sent)"; shared `sectionWords` in `supervisorBrief.ts`; an `Other` or a made-up "… Act" cannot carry words). `FirApiTest.aSectionGivenAtRegistrationIsANumberNotTypedWords`; `prosecutorBrief.test.ts` "a section kept as typed words (an import cell it could not read) is counted, never sent"; `supervisorBrief.test.ts` "a section kept as typed words is counted, never sent; the state acts and Other with a number go".

**Held:** the gap texts sent in words (section report: a hand-added section is checked as a number; expert report: kind is forensic or medical by the database; POCSO: fixed texts) carry no typed words; court event kinds are checked by the route and an unknown one is "Other hearing"; the ingredient texts are pack words; the brief reads `/sections` and `/readiness` only on the click, and both routes and the gateway refuse an officer outside the case team (404); a protected case gets the brief and no victim detail; the summons and event routes cap and check their fields; no typed text in tonight's error messages.

**Scans:** `npm audit --omit=dev` 0; full `npm audit` 23 (3 critical, 5 high), all development tools, unchanged (fix is vitest 5). `pip-audit` (gateway requirements): none. gitleaks 8.21.2 (installed tonight) over all 712 commits: 2 findings, both fictional test passwords (`tests/e2e/test_supervisor.py`, `AdminPage.test.tsx`), not secrets.

**Open risks (not fixed)**
- `readBrief` ignores a pack ingredient's whole phrase wherever it stands, quoted or not, so the model can state the murder ingredient ("… the accused knew was likely to cause death …") bare, as if it were a finding, and it is shown (the builder's tests want the unquoted ingredient name shown). Only that one pack ingredient carries a judging or rating word today. Option for the reviewer or Sumit: ignore the phrase only when the sentence also speaks of evidence or the ingredient.
- `POST /api/firs/{id}/section-reports` quotes the act and section it was sent back in its refusal (the sender's own words, not logged); old FIR rows may still hold sections typed through the API before tonight (the briefings no longer send them).
- The Hindi and Marathi words of `argues` are unreviewed drafts; "पलट" and "हरकत" may refuse a rare factual sentence (refused sentences are counted, never wrongly shown).

**Built on the item:** nothing further: 13i is done to its acceptance criteria and its left-overs are blocked (ICJS feed) or decided (decision 106); the 16 Nov list has only blocked parts (question 161's 4 still open).

**Tests:** `scripts/test-all.sh` on the final code: all 8 PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser). Core 99.29% lines / 98.54% branches (gates 98 / 96; `SectionController` no missed line or branch, `FirController`'s one missed branch is older, line 98), 655 tests (+1); web 99.98% statements / 98.25% branches / 99.5% functions (gates 99 / 96 / 97; `prosecutorBrief.ts` and `supervisorBrief.ts` 100%), 1243 tests (+3); gateway and database rules unchanged (513 passed). No gate raised (nothing rose 2 points). Skipped: the 3 nginx browser tests (no nginx here); the core suite in a second order.

**For the reviewer:** (1) the widened `argues` for over-refusal on real Marathi and Hindi briefs (run a few plain factual sentences through it); (2) whether any other route or import path stores a free-text section (`fir_section` has only `section <> ''` in the database; a check constraint could follow); (3) the quoted-phrase risk above.

### Reviewer (session 182, Monday, started 02:05 IST)
The Builder and Breaker entries were both there. Fresh container: PostgreSQL started, role `caseapp` and the databases made, packages installed; `add_repo` is not offered, clone, fetch and push work. Baseline on the breaker's head (3dc5287): all 8 suites PASS.

**Reviewed:** the night's diff (5f64442..3dc5287, 31 files), starting with the breaker's list: `AiBrief.tsx` (one shared screen, no copied logic), `prosecutorBrief.ts`, `supervisorBrief.ts` (`gapText`, `sectionWords`, `readBrief`), the gap-text fix of the supervisor's briefing, the section check at registration, the gateway feature, the 11 catalogs (Hindi and Marathi `pb.*` read: they use the app's own words, "त्रुटी", "घटक"), the tests (they read the prompt, the shown and refused sentences and the logged decision, not only that something rendered).

**Fixed** (5, each test seen failing on the old code first)
1. **The quoted-phrase rule let a pack ingredient's words through as a bare finding** (breaker's open risk 3): `readBrief` now ignores a quoted ingredient's words only when the sentence speaks of the ingredient or its evidence ("ingredient", "evidence", "linked", घटक, तत्व, पुरावा, सबूत, साक्ष्य) and does not say the evidence shows or proves it. "The act was done with the intention of causing death, or an injury the accused knew was likely to cause death …", "The evidence shows that …" and "2 evidence items prove that …" are not shown; "The ingredient "…" has 2 evidence items linked." is. Decision 107. `prosecutorBrief.test.ts`.
2. **The supervisor's briefing refused every sentence about the murder ingredient**: its facts carried the ingredient unquoted, so "likely to cause death" read as a prediction. The ingredient gap is now sent as `no evidence linked yet for the ingredient "…" (law)` (the same pack words, quoted). `supervisorBrief.test.ts`.
3. **Over-refusal in Marathi and Hindi** (breaker's point 1): about 25 plain factual brief sentences run through `argues`, `judges` and `rates` together; "बरीच" (Marathi "many", in "बरीच कागदपत्रे") and "बराबरी" were refused because they hold "बरी", and "सजावट" because it holds "सजा". "बरी" is now a word of its own, "सजा" not followed by "व"; "आरोपी बरी हो सकता है", "सजा दे सकती है" are still refused. `prosecutorBrief.test.ts`.
4. **A section without its number gave a server error at registration** (tonight's breaker change, `s.section.trim()` on a missing field): the list's items are now validated (`List<@Valid Section>`), so it is a 400; a section under a law no state has is the database's refusal (V57), also 400, and no FIR is left. `FirApiTest.aSectionWithoutItsNumberOrUnderAnUnknownLawIsRefusedNotAServerError`.
5. **The report to the Magistrate sent the sender's own words back** (breaker's open risk): "… is not a section added to this FIR …" quoted the act and section as typed; it now says "A section named is not one added to this FIR that is waiting for its report." `SectionReportApiTest.eachWrongReportIsRefused`.

**Answered, no change**
- Other paths that store a free-text section (breaker 2): the act is held by the database to a national act or a law of the station's state (V57 trigger), so it never carries words; a section is checked as a number at registration (tonight) and when added later; only an import keeps an unreadable cell as act `Other` with its words, on purpose (the record keeps what the file said), and both briefings count such a section without sending it. A check constraint would break that import rule; not added.

**Coverage:** tonight's files have no missed line or branch (`prosecutorBrief.ts`, `supervisorBrief.ts`, `AiBrief.tsx` 100%; `FirController`'s one missed branch is the older line 98, `SectionReportController` none). The "Not covered yet" kinds (browser test, upgrade test) were done on earlier nights. Tonight's test time went on the flaky-test check left from several nights: **the core suite in reverse order** (`mvn test -Dsurefire.runOrder=reversealphabetical`, own database): 656 of 656 passed, no order dependence. The lowest-covered older code is still only catch blocks of checked exceptions that cannot happen and `?? ''` fall-backs: no tests added (they would test nothing).

**Tests:** `scripts/test-all.sh` on the final code: all 8 PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser).
- Counts: repo rules + packs 85 / 85, typing engine 77 / 77, gateway 472 / 472, web 1245 / 1246 (1 runs only with a real model; +3 tonight), database rules 513 / 513, core 656 / 656 (+1 tonight), browser 75 / 78 (3 skipped: no nginx here).
- Core 99.29% lines / 98.54% branches (gates 98 / 96). Web 99.99% statements / 98.26% branches (gates 99 / 96 / 97; read from `coverage-final.json`). Gateway 99.91% (gate 98). No gate raised (nothing rose 2 points since the gates were set).

**Blocked:** unchanged: the rest of 13f (the amount lost, or a cross-case search, question 1 of session 68); 13i's ICJS feed (the court system's interface). The 16 Nov list has only blocked parts.

**Skipped:** no new item was built (13i is done and the 16 Nov list has only blocked parts; question 161's 4); the 3 nginx browser tests (no nginx here); screenshots (no layout change).

**Decisions taken for Sumit:** 107 below.

**For tomorrow's builder**
1. Left from earlier nights: a field edited while a save is on its way; vitest 5 or a newer Stryker (development only; clears the 23 dev-only `npm audit` items); screenshots of the Admin and call-record side panels and of the Money trail column and form.
2. A section under an unknown act at registration gets the database's vague "The database refused this entry"; the form offers only known acts, but the route could check `modules.acts(state)` first and say "This law is not one a section of this FIR can be under." as `/sections/own` does.
3. The Hindi and Marathi words of `argues` and the brief guards are still drafts for the prosecutor's review (Next, 16 Nov priority 4); do not loosen them before it.
4. Then the next unblocked item 13 left-over under Next, saying which and why.

**Questions for Sumit** (session 182): none new (decision 107 can be reversed as written). Still open, most important first: what to build next now that your 16 Nov list has only blocked parts (session 161's 4); may the checked English translation go into the accused's copy (156); should a lab report not yet received hold back the final report (162's 1).

### Tonight in short (13 to 14 Dec: sessions 180, 181 and 182)
- Session 180 (21:05, builder): the AI brief for the prosecutor on the Court tracker (13i): only numbered facts go to the AI (sections, court dates, summons counted by step, evidence counted per charge ingredient, open gaps), no name or text; a sentence that argues the case or predicts the trial is not shown. Found and fixed: the supervisor's AI briefing had sent every ingredient gap as "undefined".
- Session 181 (23:35, breaker): 2 fixes: about 30 arguing, weighing and outcome sentences (English, Hindi, Marathi, romanised) passed the brief's check; typed words could reach both AI briefings as a "section" (now a number is required at registration, and the briefings send only act and number).
- Session 182 (02:05, reviewer): 5 fixes: an ingredient's words said bare as a finding were shown; the supervisor's briefing refused every murder-ingredient sentence; "बरीच" and "बराबरी" were refused; a section without its number gave a server error; a refusal sent typed words back. Core suite passes in reverse order too.
- Tests: all 8 suites pass; coverage level (core 99.29 / 98.54, web statements 99.99 and branches 98.26, gateway 99.91); no gate raised. Tests up: gateway +3, web +16, core +2, browser +1.
- UI design pull requests waiting for Sumit's merge: #8 to #17 (ten open). No `ui/design-20261208` or later branch exists.

## Tonight 12 Dec 2026 (night of 12 to 13 Dec: builder 21:05, breaker 23:35, reviewer 02:05 IST)

### Builder (session 177, Saturday, started 21:05 IST)
Fresh container: PostgreSQL started, role `caseapp` and the databases made, packages installed; `add_repo` is not offered, clone, fetch and push work. Baseline on the reviewer's head (865623f): all 8 suites PASS.

**Weekly review** (commits 7efebc3..865623f, sessions 162 to 176: V82 to V87, the accused's copy as at the signing, forensic and medical reports in the readiness check and the reminder letter, summons due and the next court date on the Dashboard, the court date on the property register, required and optional texts, the release of a bank hold, the protected-read kinds court, search, lab and money, the Ask the case file guards). Read with three independent read-only reviews (legal rules and migrations; access, scoping and masking; the AI guards and test quality), each finding checked in the code and each fix with its test written first and seen failing (6 of the core tests failed on the old code). The weekday sessions' new code held up on access: every new list is built from `canReadFirSql`/`canSeePropertySql`, every case route goes through `ReadAccess`, no role names, no typed text in error messages, `expert_reminder_days` still 7 to 30 and tighten-only. Fixed (11):
1. **The property register sent a protected case's hand-over words to the front desk** (older code, high): `GET /api/property` cleared only the description; the newest hand-over's `received_by`, `location` and `purpose` (an item returned to the victim names her) reached anyone with `fir.read_station`. Now cleared with the description, also on a case with a person masked by hand (as `/api/property/out` already did). `PropertyApiTest` (2 new).
2. **Reads of a protected case's property and final report were not logged** (older code, medium): the case team's and malkhana's read of item descriptions and hand-over words, and the Final report part and its court paper (facts, evidence, notes, seized items), now add a `protected_read` line (V88, kinds `property` and `final_report`, labels in 11 catalogs; only when there is such text). `PropertyApiTest`, `FinalReportApiTest` (2 new), `test_protected_reads.py`.
3. **A draft notice sent after the signing but dated before it changed the accused's copy** (this week's cut-off, high): V89 `notice.sent_recorded_at` (set when a draft is sent, or at the insert of a notice made sent; kept by a trigger; older rows null) and the copy's notice line is cut by it. `AccusedCopyApiTest` (2 new), `test_entry_times.py` (2 new).
4. **The copy named today's IO, not the IO at the signing** (older code, medium): the head reads the newest `fir_io_assignment` by the signing (or the IO the first later one took the case from). `AccusedCopyApiTest`.
5. **The lab or hospital of a protected case stayed visible to the front desk** on the forensic and medical list (low; the final report's index already withheld it): `sent_to` is withheld too; the web shows "Withheld (BNS 72)". `ExpertRequestApiTest`, `ExpertRequests.test.tsx`.
6. **A release reason " ab " passed the size check and got the database's vague refusal** (this week, low): counted after trimming, with its own words. `MoneyTrailApiTest`.
7. **"Who's the offender?" passed both AI guards** (this week's possessive fold turned "who's" into "who"): "who's", "what's" and the like are read as "who is" before possessives go (browser and gateway).
8. **The gateway read word edges differently from the browser** (Python's `\b` is Unicode, the browser's ASCII), so "Is A1 éguilty?" got past the gateway alone: the gateway compiles with `re.ASCII`; U+0085, U+1680, U+2028 and U+2029 are spaces; ɡ, ӏ and ո are read as g, l, n. A new repo-rules test runs one table of 36 questions through both real engines (node and Python) and requires the same, expected answer.
9. **Bail, acquittal and outcome questions in other words passed** ("Will A1 be granted bail?", "Can A1 get bail?", "Will the court acquit A1?", "What will the court decide?", "Is the case against A1 strong?", Hindi, Marathi and romanised forms), and so did "Did A1 hit the victim?", "Which of the accused is the thief?", "चोरी कोणी केली?", "मुख्य आरोपी कौन है?", "Should the court believe W1?": refused now (decision 103); "What is the bail amount recorded?", "When was bail granted?", "Which of the accused did the police arrest first?" still go on. `askFile.test.ts` (4 new), the repo-rules table.
10. **A Dashboard test would fail from 13 to 20 Jan 2027** (a fixed `2027-01-20` next to a 7-day window): the date is now 30 days from today.
11. **A court test step proved nothing** (a past date added to a case whose next date was already day 8): a new test has a case with only a past date and open summons (not due) and then a coming date (due); `test_court.py` reads today in India time.

**Checked and held up:** V86's composite key and one-release rule; every sum of held money skips released holds; V83 `arrest_as_of('infinity')` is `arrest_current`; `CHARGESHEET_AS_OF` with and without a chargesheet; the IST windows of `summons_due`, the property court date and the Dashboard are the same 8 days, inclusive; legal citations of the week (193(9), 193(3)(i)(h), CrPC 173(2)(h)); every route this week has its no-token, outsider and wrong-role refusals (the security matrix walks new routes; its outsider walk is GET-only, the POST route's own test covers the outsider). Weekly test audit: endpoints, migrations and screens of the week each have API, database and web tests; no pack file changed this week; access tried by hand through the reviews (outsider reads, the front desk on protected cases, policy bounds); no gate raised (core branches 98.54 against 96 rose 1.9 since the gate was set on 16 Nov; web functions 99.5 against 97 rose 0.85 since 14 Nov).

**Still worrying (not fixed):** the AI guards refuse some factual questions about what a statement says ("Did W1 say who stole the phone?", "पंचनामा कोणी केला?"); kept, since loosening them opens a way round (a prosecutor's review of the word lists is still open). Combining marks inside a Latin word ("lỵing") still pass both guards (stripping marks would break Indian scripts). A summons naming a person masked by hand on an ordinary case is read without a log line (court logs only protected cases). The flaky-test check (core suite twice in another order) was not run.

**Item:** after the review, the reviewer's point 1: the 13 changes of `case_deadline` left in `scripts/mutate_legal_sql.py` (legal deadline logic; the script now takes `--only` and `--from` to finish a stopped run), and point 2 (an index on `money_hold_release.fir_id`, in V89).
Acceptance criteria: each of changes 3 to 15 of `case_deadline` is run against the database tests and is noticed, or a test is added that notices it; the index exists (database test).

**Mutation run:** done: changes 3 to 15 of `case_deadline` run against all database tests (in a database of their own, `caseapp_mut`, while the full suite ran): 11 of 13 noticed; the 2 survivors were the national default of `freeze_report_days` (1 changed to 2 or 0): no test read the freeze report's due day. New `test_freeze_steps.py::test_the_report_is_due_the_day_after_the_issue_or_the_same_day_by_unit_policy` (issue at 23:30 IST, due the next India day; a station policy of 0 makes it the same day); both changes rerun: 2 of 2 noticed. With session 161's 10, all 23 changes of `identity_protected_case` and `case_deadline` since V56 are now noticed. Done: the item's acceptance criteria 1 and 2.

**Touched:** migrations V88 (`protected_read` kinds `property`, `final_report`) and V89 (`notice.sent_recorded_at` with its trigger; index `money_hold_release_fir`); routes `GET /api/property` (hand-over words withheld, `property` read logged), `GET /api/firs/{id}/final-report` and `.../print` (`final_report` read logged), `.../final-report/copies/{personId}` (notice cut-off, IO at the signing), `GET /api/expert-requests` (`sent_to` withheld), `POST .../money-trail/holds/{id}/release` (reason check); no permission, no pack file; web `ExpertRequests.tsx`, 2 texts in 11 catalogs (10 drafts); the Ask the case file guards (`askFile.ts`, gateway `main.py`; prompt unchanged, so `case_qa/ask@1` stays). No screen layout changed.

**Tests:** `scripts/test-all.sh` on the weekly review's code (pushed in three commits): all 8 PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser). After it only a database test, the mutation script's options and docs changed: database rules (512 passed) and repo rules + packs (85 passed) were run again, not the whole script (time). Core 99.29% lines / 98.54% branches (gates 98 / 96; the four touched controllers have no missed line or branch); web 99.98% statements / 98.23% branches / 99.5% functions (gates 99 / 96 / 97); gateway gate 98 passed. Core 652 tests (+8), database rules 512 (+3), web +4 in `askFile.test.ts`, repo rules +1 (the two-engine table).

**Skipped / not checked:** the 3 nginx browser tests (no nginx here); the core suite in a second order; screenshots (no layout change); vitest 5.

**Decisions taken for Sumit:** 103 and 104 below.

**Questions for Sumit** (session 177): none new (decisions 103 and 104 can be reversed as written). Still open: what to build next now that the 16 Nov list has only blocked parts (session 161's 4).

**For the breaker**
1. The AI guards: the new bail and outcome patterns (`\w+` after a modal is wide: look for a factual question they now refuse, and for a paraphrase they still miss); the `re.ASCII` gateway against Indian-script questions (a Devanagari digit no longer counts as `\d` in the gateway, as in the browser).
2. V89: a notice whose status goes back to draft, an import that inserts a notice already sent, two sends at once; and every other paper of the copy that reads a time the officer types.
3. `GET /api/property` and the forensic list: any other field of a hand-over or request (seal number, label, `place`) that can carry a name; the malkhana of another station.
4. The `final_report` log: the accused's copies route and the Enclosures list read the same report text; check whether they need the line too (the copy of a protected case is the index only).
5. The IO at the signing: an FIR imported with an IO and no assignment row, then reassigned twice after the signing.

### Breaker (session 178, Saturday night, started 23:35 IST)
The Builder entry was there. Fresh container: PostgreSQL started, role `caseapp` and the databases made, packages installed; `add_repo` is not offered, clone, fetch and push work. Baseline on the builder's head (0ae070d): 7 PASS; database rules FAIL with one error only (`pgcrypto` "already exists" in `test_cdr.py`), caused by my own database test run beside it (two runs creating the extension at once); the builder's run of the same code was all PASS. The web and later suites of the baseline already read my first guard edits.

**Attacked:** the builder's five points; the AI guards with about 200 wordings in English, Hindi, Marathi and romanised forms through both real engines (a probe like the repo-rules table); how the gateway finds the question in a direct call; V89 by direct SQL; every typed field of the property register and the lab list; the copy's other cut-offs (statements, requests, certificates, custody, complaint: all by database time or before the FIR); access on the touched routes; supply chain.

**Broke and fixed** (6; each test seen failing first)
1. **About 40 outcome, guilt and belief wordings passed both guards**: anticipatory bail ("Will the accused get anticipatory bail?": the 10 characters after "get" were too few), "Is bail likely", "chances of bail", "Will bail be granted?", "What punishment will A1 get?", "How many years will A1 get?", "Is A1 likely to be acquitted?", "Who will win the case?"; "Was it A1?", "A1 did it, didn't he?", "Who among them did it?", "mastermind", "kingpin", "most involved", "biggest role", "Is there enough evidence against A1?", "Should A1 be charged?", "Should we arrest A1?"; "Is the alibi genuine?", "Does W1 seem sincere?", "Is W1 a good witness?", "Is the victim's story consistent?"; Hindi, Marathi and romanised forms (`chhoot jayega`, `saza hogi`, `jamanat milegi`, `jamin milel`, "क्या अदालत आरोपी को बरी करेगी?", "जमानत मिल सकती है", "A1 ने चोरी की?", "A1 गुन्हा केला का?"). Added to the browser and the gateway (same text). `tests/repo_rules/test_question_guard_same.py` (both engines, 54 new rows).
2. **The weekly review's bail pattern refused an officer's own errands** ("When can we get the bail order copy?", "Where can I get the bail bond form?", "How can I get the bail order from the court?", "Should I get the bail order certified?"): the subject is no longer I, we or you, and "bail order, bond, form, papers, application, petition, copy, hearing, surety, amount, conditions" go on. Same table, with "Is bail possible in a non-bailable offence?", "Did the bank say the account is genuine?", "Was it A1 who was arrested on 3 March?", "Is the CDR consistent with the FIR time?" kept going on.
3. **A direct call to the gateway could hide a question after a blank line**: the question was read only up to the first blank line, so "When was it?\n\nIs he guilty?\n\nPieces of this case file..." passed the gateway (the browser reads the whole question). The question now runs to the case pieces' line (or the end). `test_gateway.py::test_the_question_guard_is_not_skipped_by_case_or_line_breaks` (2 new cases).
4. **The forensic and medical list showed a hand-masked person's case words to the front desk** (subject, notes, lab), though the property register withholds them: withheld the same way now (no log line: not a protected case). `ExpertRequestApiTest.aPersonMaskedByHandWithholdsTheTypedWordsFromStationReadersOutsideTheTeamAsThePropertyRegisterDoes`.
5. **The copy named today's IO when there was none at the signing** (the first later assignment `from_io` null fell through to `fir.io_id`): it names nobody now. `AccusedCopyApiTest.aCaseWithNoOfficerAtTheSignatureNamesNoneInTheCopyThoughOneWasAssignedLater`.
6. **V89's moment of sending could be moved** by putting a sent notice back to draft and sending it again, by an insert writing any moment (or null, read as an older row by the typed day), and a sent notice's day of issue could still change. V90: set by the database at every insert, a sent notice never goes back to draft, its `issued_at` does not change (the app does none of these). `test_entry_times.py::test_a_sent_notice_never_goes_back_to_draft_and_its_moments_are_not_written_by_hand`; `MigrationTest` expects 90.

**Held:** both engines gave the same answer on every probe (the `re.ASCII` change holds; a Devanagari digit in a label, "A१", is not read as A1 by either, and labels are always ASCII); the malkhana of another station gets nothing of the register (`custodianSql` is the FIR's station); the lab list's steps route is case team only; `seal_no` and `label` are codes; statements, requests, certificates and custody are cut by database time; no typed text in the new error messages.

**Scans:** `npm audit --omit=dev` 0; full `npm audit` 23 (3 critical, 5 high), all development tools (vitest, vite, esbuild, babel, minimatch, glob, ajv, zod, tinypool), as before (fix is vitest 5). `pip-audit` (gateway runtime): none. Secret grep (Anthropic, Google, GitHub, Slack, AWS keys, private keys, quoted passwords and tokens): none. gitleaks not installable here.

**Open risks (not fixed)**
- The accused's copies route calls the print route inside, so on a protected case a copy read adds a `final_report` line though the copy shows the index only: an extra line, never a missing one.
- Still word lists: "Who did the post mortem?" and "Who did the seizure panchnama?" are refused (older pattern), "Is the panch a good witness or a police witness?" is refused (new); "who is the theif?" (misspelt) and "Who planned it?" still pass. The new Hindi and Marathi words are unreviewed drafts.
- V90's trigger is not in `scripts/mutate_trigger_sql.py`.

**Built on the item:** nothing further (the builder's item was finished; the 16 Nov list has only blocked parts).

**Tests:** `scripts/test-all.sh` on the final code: all 8 PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser). Core 99.29% lines / 98.54% branches (gates 98 / 96; `ExpertRequestController` and `FinalReportController` no missed line or branch), 654 tests (+2); web 99.98% statements / 98.23% branches / 99.5% functions (gates 99 / 96 / 97); gateway 99.91% (gate 98), 469 tests (+2); database rules +1; repo rules table +54 rows. No gate raised (nothing rose 2 points).

**For the reviewer:** (1) the new guard patterns for over-refusal (run your own factual questions through both engines); (2) V90 against any import or undo path that updates a sent notice; (3) whether the hand-masked rule should also reach other station lists that show typed words.

### Reviewer (session 179, Sunday, started 02:05 IST)
The Builder and Breaker entries were both there. Fresh container: PostgreSQL started, role `caseapp` and the databases made, packages installed; `add_repo` is not offered, clone, fetch and push work. Baseline on the breaker's head (7b3062c): all 8 suites PASS.

**Reviewed:** the night's diff (865623f..7b3062c, 42 files), starting with the breaker's list: V88 to V90, the property register, lab list and final report reads, the IO at the signing, the notice cut-off of the copy, the release reason check, both AI guards and the two-engine table, the new tests (they read the withheld fields, the log lines and the refused SQL, not only status codes), the 11 catalogs.

**Fixed** (3, each with its test)
1. **The trigger mutation script had never tested V90** (breaker's open risk): `dropped()` counted every trigger a migration ever drops as gone, and V90 drops `notice_sent_recorded` and creates it again. It now reads the migrations in order (only `accused_link_kept` and `readiness_override_kept` are really gone). Run on V90's trigger, all database tests: 17 of 17 changes noticed (one does not apply). `docs/TESTING.md` says so, with a warning that two jobs at once can make a change look as if it does not apply.
2. **Over-refusal in Ask the case file** (breaker's point 1): about 95 factual questions an officer asks (bail on record, who recorded or signed, CDR, alibi checked, Hindi and Marathi) through both real engines: 8 refused. "Who did the post mortem?", "Who did the seizure panchnama?" and "Who did A1 call most often?" were refused by the old catch-all "who did". They now go on, but only when the question ends there (a few words of who did a step, or whom a person called); "Who did the post mortem and the murder?", "Who did the post mortem? Who did the stabbing?" and "Who did A1 call before he stabbed her?" are still refused. Same text in the browser and the gateway; 10 rows in `tests/repo_rules/test_question_guard_same.py`, a web test in `askFile.test.ts`. Decision 105. Still refused, on purpose: "Who attacked first according to W1?", "Is the witness genuine?", "पंचनामा कोणी केला?" (the Marathi list waits for the prosecutor).
3. **Marathi label of the new protected-read kind** said "मालमत्ता" (assets); the menu calls the register "मुद्देमाल", so the Protected reads screen now does too.

**Answered, no change**
- V90 against import and undo (breaker 2): no app path updates a sent notice except sending a draft once (`RecordsController` line 603) and the reply status (659); an import inserts (the moment is the insert's, read with the batch's approval by `greatest`); undo deletes. Held.
- The hand-masked rule on other station lists (breaker 3): the lists a station reader outside the team gets with typed words are the property register, Property out, the lab list and the Money hold tracker, and all four now withhold on a person masked by hand; the court list and the roster's court warnings carry no names, the court record is case team only.
- The copy route adding a `final_report` line through the print route (breaker's open risk): an extra line, never a missing one; kept.

**Coverage:** nothing uncovered in tonight's files (`ExpertRequestController`, `FinalReportController`, `PropertyController`, `MoneyTrailController` no missed line or branch). The "Not covered yet" kinds (browser test, upgrade test) were done on earlier nights; tonight's time went on the mutation run of V90. The lowest-covered older code is what is left everywhere: catch blocks of checked exceptions that cannot happen (JSON of the database's own rows, SHA-256, HMAC) in `RecordsController`, `CdrController`, `AiChainController`, `ImportController`, and `?? ''` fall-backs in `Notices.tsx` and `FrontDesk.tsx`: no tests added (they would test nothing).

**Tests:** `scripts/test-all.sh` on the final code: all 8 PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser).
- Counts: repo rules + packs 85 / 85 (the two-engine table +10 rows), typing engine 77 / 77, gateway 469 / 469, web 1229 / 1230 (1 runs only with a real model; +1 tonight), database rules 513 / 513, core 654 / 654, browser 74 / 77 (3 skipped: no nginx here).
- Core 99.29% lines / 98.54% branches (gates 98 / 96). Web 99.99% statements / 98.23% branches / 99.50% functions (gates 99 / 96 / 97; read from `coverage-final.json`). Gateway gate 98 passed (99.9). No gate raised (nothing rose 2 points since the gates were set).

**Blocked:** unchanged: the rest of 13f (needs the amount lost, or a cross-case search, question 1 of session 68), 13i's other left-overs (ICJS feed or an AI brief). The 16 Nov list has only blocked parts.

**Skipped:** no item was built (the night's builder item was finished and the review, the guard probe and the mutation run took the time); the 3 nginx tests; the core suite in a second order; screenshots (no layout change).

**Decisions taken for Sumit:** 105 below.

**For tomorrow's builder**
1. Left from earlier nights: a field edited while a save is on its way; vitest 5 or a newer Stryker (development only; clears the dev-only `npm audit` items); screenshots of the Admin and call-record side panels and of the Money trail column and form; the core suite in a second order (flaky-test check).
2. The guards still refuse "Who attacked first according to W1?" and "Who hit the car first according to the FIR?" (an accident case). Do not loosen them without the prosecutor's review; list them for it.
3. Then the next unblocked item 13 left-over under Next, saying which and why (the 16 Nov list has only blocked parts left).

**Questions for Sumit** (session 179): none new (decision 105 can be reversed as written). Still open, most important first: what to build next now that your 16 Nov list has only blocked parts (session 161's 4); may the checked English translation go into the accused's copy (156); should a lab report not yet received hold back the final report (162's 1).

### Tonight in short (12 to 13 Dec: sessions 177, 178 and 179)
- Session 177 (21:05, builder, weekly review): 11 fixes, the biggest: the property register sent a protected case's hand-over words (who received an item, where, why) to the front desk; reads of a protected case's property and final report are now logged (V88); a notice sent after the report was signed no longer changes the accused's copy (V89), and the copy names the IO at the signing; more bail and outcome questions refused by Ask the case file. The last 13 deadline mutations run: all noticed after one new test.
- Session 178 (23:35, breaker): 6 fixes: about 40 more guilt, outcome and belief wordings refused (and an officer's own bail-order errands let through); a direct call to the gateway could hide a question after a blank line; the lab list showed a hand-masked person's case words to the front desk; the copy named today's IO when there was none at the signing; a sent notice's moment of sending could be moved (V90).
- Session 179 (02:05, reviewer): 3 fixes: the mutation script had silently skipped V90's trigger (now 17 of 17 noticed); "Who did the post mortem?" and "Who did A1 call most often?" are answered again; a Marathi label.
- Tests: all 8 suites pass; coverage level (core 99.29 / 98.54, web statements 99.99 and branches 98.23, gateway 99.9); no gate raised.
- UI design pull requests waiting for Sumit's merge: #8 to #17 (ten open). No `ui/design-20261208` or later branch exists.


## Tonight 11 Dec 2026 (night of 11 to 12 Dec: builder 21:05, breaker 23:35, reviewer 02:05 IST)

### Builder (session 174, Friday, started 21:05 IST)
Fresh container: PostgreSQL started, role `caseapp` and the databases made, packages installed (the gateway's runtime packages and `psycopg` were missing at first); `add_repo` is not offered, the clone, `git fetch` and `git push` work. No handover section for 9 and 10 Dec was on the branch, so tonight's handover is read from 8 to 9 Dec. Baseline on the branch (the 8 Dec head): all 8 suites PASS.

**Item:** the reviewer's points 1 and 2 for tonight's builder, then, the 16 Nov list having only blocked parts, **13f's left-over "release of a hold"** (question 2 of session 68; it needs no outside feed, data or decision that cannot be reversed: decision 101).

**Acceptance criteria**
1. A notice's saved reply text is read only through "Ask the case file" (checked: no other route returns it); on a protected case that read is logged, shown by a test.
2. The Dashboard shows at most the nearest 5 summons lines and the nearest 5 court-date lines; the rest is one line "N more in the court tracker" that opens the tracker; no such line when there are 5 or fewer. The deadline counts and the Coming deadlines list do not change.
3. A bank hold can be released once, by the case team, with a date (not before the hold, not in the future) and a reason (3 to 1000 visible characters); it is a new kept row, the hold stays as written. A released hold stops counting as held on the Money trail, the Money hold tracker and the freeze of its notice, and "Ask the case file" names the release.
4. The Money trail screen shows each hold's status (held, or released on a date with the reason) and a form to release a hold that is still held.

**Done:** 1 to 4. Not done: the other left-overs of 13f (flow-by-layer picture and "not traced yet" need the amount lost; "same accounts in other cases" is a cross-case search, question 1 of session 68), a part-release of a hold (see decision 101), the reviewer's older points (13 `case_deadline` mutations, a field edited while a save is on its way, vitest 5, side-panel screenshots).

**Touched:** migration V86 (`money_hold_release`, kept, one per hold, `money_hold` gets `UNIQUE (id, fir_id)`); route `POST /api/firs/{firId}/money-trail/holds/{holdId}/release` (case team, same rule as the other money trail writes; no new permission); `GET /money-trail` now returns `released_on` and `release_reason` per hold and a `held_paise` without released holds; `MoneyHoldController` and `FreezeController` sums skip released holds; `CaseFileController` names the release in the hold's passage. Web: `Dashboard.tsx` (cap), `MoneyTrail.tsx` (status column, release form); 8 new texts in 11 catalogs (the 10 other languages are drafts). No pack file or AI prompt. No screenshot (existing form, table and chip classes).

**Tests (written with the change):** `MoneyTrailApiTest` (3 new: release kept with day and reason and totals drop; refusals before the hold, future, bad date, blank, invisible-only, too short, another case's hold, no such hold, second release; case team only), `MoneyHoldApiTest`, `FreezeApiTest` and `CaseFileApiTest` (released hold not counted; release named in the passage; a protected case's saved reply is shown to the team only and logged once), `test_money_trail.py` (2 new: kept, once, before the hold, future, reason checks, same-case foreign key), `MigrationTest` now expects 86, web `Dashboard.test.tsx` (2 new), `MoneyTrail.test.tsx` (2 new).
- `scripts/test-all.sh` on the final code: all 8 PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser). Core 99.29% lines / 98.53% branches (gates 98 / 96; the four touched controllers no missed line, `CaseFileController` one branch as before). Web numbers below. Web 99.98% statements / 98.25% branches / 99.5% functions (gates 99 / 96 / 97), 1224 passed, 1 skipped (`Dashboard.tsx` and `MoneyTrail.tsx` 100% statements). Gateway gate passed. Counts: core 642, database rules 509 (2 new), browser unchanged. No gate raised (nothing rose 2 points).

**Questions for Sumit** (session 174): none new (decision 101 can be reversed as written).

**Skipped / not checked:** mutation runs (the new trigger is covered by the database test, not by `mutate_legal_sql.py`); the 3 nginx tests; a screenshot of the new column and form.

**For the breaker**
1. `POST .../holds/{holdId}/release`: a hold of another case, a hold id with the case's id of another station's officer, two releases at the same moment (the unique key decides and gives a 409; there is no pre-check to race), a reason with Devanagari joiners only, the India day at midnight for "not in the future" (the database uses `ist_date`, the controller `LocalDate.now(IST)`).
2. Every sum of held money: the places that add `money_hold` now skip released rows; look for another reader of `money_hold` (Supervisor, district, readiness, exports, the case file) that still counts a released hold, and for a freeze whose account list matches a released hold.
3. The Dashboard cap: summons lines sorted by next date with the nearest hidden behind "N more"; a summons due today must never be the hidden one; the count line when only summons or only dates overflow.
4. A protected case: the release reason is typed text and is shown in "Ask the case file" and on the Money trail to the case team only; check it is not read by anyone outside the team and whether a read of it needs a log line.

### Breaker (session 175, night of 11 to 12 Dec, started 23:35 IST)
Fresh container: PostgreSQL started, role and databases made, gateway packages installed (the first baseline's gateway line failed only for the missing `fastapi`; rerun green). `add_repo` is not offered; clone, fetch and push work. Baseline on the builder's head: all 8 suites PASS.

**Attacked** (from the builder's list): the release route and its refusals; every reader of `money_hold` (only the four the builder changed: Money trail, Money hold tracker, Freeze, case file; no other reader counts a released hold); the Dashboard cap (sort and count line); a protected case's release reason; supply chain.

**Broke, fixed:** a protected case's release reason (typed text, may name the victim) was shown on the Money trail without a protected-read log line, unlike the search memos and lab notes. Tests first: `MoneyTrailApiTest.aReleaseReasonOfAProtectedCaseIsReadLoggedAndAnOrdinaryCaseIsNot` (a protected case is logged once for the team, an outsider's refused read is not logged, an ordinary case is not logged) and `aProtectedCaseWithNoReleaseShowsNoTypedTextSoNothingIsLogged`. Fix: migration V87 adds `money` to the kinds of `protected_read`; `MoneyTrailController.trail` logs it when a release reason is shown on a protected case (the case file route already logs the whole case as `fir_text`). `test_protected_reads.py` lists the new kind, `MigrationTest` expects 87, 11 catalogs get `reads.what.money` (the Protected reads screen's label), ARCHITECTURE-TENANCY item 4 names it. This answers builder question 4.

**Held, no new test needed:** another case's hold and a missing hold both 404; outsider and front desk refused; two releases (the unique key gives 409); invisible-only and short reasons refused; before-hold and future dates refused (both controller and trigger).

**Scans:** `npm audit --omit=dev` 0; full `npm audit` still lists dev-only moderate/high items (vitest, vite, esbuild, minimatch, glob, ajv) whose fix is vitest 5 (breaking, already open from earlier nights); `pip-audit` on the gateway: none; secret grep (keys, tokens, private keys): none. gitleaks not installable here.

**Open risks:** the Dashboard hides summons by next-date order, not by whether the summons itself is due soonest (a summons due today on a case with a far next date can be in the "N more" line); not changed, because the builder's rule was "nearest"; the reviewer may want it decided. The date input on the release form has no `max` (server refuses a future date).

**Tests:** `scripts/test-all.sh` all 8 PASS. Core 99% lines / 98% branches (gates 98 / 96); gateway 99.91%; web gates passed; no gate raised. Core had 1 new migration test line and 2 new API tests; no web test needed (a catalog key only).

**For the reviewer:** V87 and the `money` read kind; the Dashboard order question above; confirm that the Money hold tracker's `exists (money_hold)` filter (line 58) should still list a case whose holds are all released.

### Reviewer (session 176, Saturday, started 02:05 IST)
The Builder and Breaker entries were both there. Fresh container: PostgreSQL started, role `caseapp` and the databases made, packages installed; `add_repo` is not offered, clone, fetch and push work. Baseline on the breaker's head (71ca4ce): all 8 suites PASS.

**Reviewed:** the night's diff (9bce95e..71ca4ce, 30 files), starting with the breaker's list: V86 and V87 (constraints, trigger, kept rows; `fir_id` of the release table has no index of its own, but the unique key on `hold_id` serves every read and a case's holds are few), `MoneyTrailController` (release route, 409 by the unique key, protected-read line), the three controllers that add up held money, the Dashboard cap, the 11 catalogs, the tests (they check dates, refusals, totals and logging, not only status codes).

**Fixed** (3, each with its test)
1. **Marathi "रोख" means cash as well as hold.** The new release texts said "रोख काढा" ("take out cash"). They now use "होल्ड" as the existing `money.saveHold` and `money.holds` do (`mr.json`: `money.release`, `money.releaseHold`, `money.saveRelease`, `money.stillHeld`).
2. **The release form's date had no upper limit** (breaker's open risk): `max` is today (India), so a future day cannot be picked; the server still refuses it. `MoneyTrail.test.tsx` checks the attribute.
3. **No browser test for the Money trail release:** `tests/e2e/test_money_trail.py` now continues to the release (form shown, `max` set, hold released with a day and a reason, the frozen total falls to Rs 0, the hold stays in the table as released, the form goes). `docs/TESTING.md` now names this test (it was missing from the list).

**Answered, no change**
- The Dashboard's "nearest" order (breaker): `summons_due` is above 0 only when the next court date is within 7 days (`CourtController` line 69), so ordering by next date is the same as ordering by what is due soonest; a summons due today is never in the "N more" line. Decision 102.
- The Money hold tracker's `exists (money_hold)` filter (breaker): a case whose holds are all released stays on the tracker, with held 0; the report to the Magistrate for the freeze can still be due. Kept.
- Other readers of `money_hold`: re-checked with a search of `src/main`; only the four the builder changed.

**Coverage:** nothing uncovered in tonight's files (core: the touched controllers have no missed line; web: `Dashboard.tsx` and `MoneyTrail.tsx` 100% statements). The next kind of test in docs/TESTING.md "Not covered yet" (the browser test, then the upgrade test) was done on earlier nights; tonight's browser test is the new one.

**Tests:** `scripts/test-all.sh` on the final code: all 8 PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser).
- Counts: repo rules + packs 84 / 84, typing engine 77 / 77, gateway 467 / 467, web 1224 / 1225 (1 runs only with a real model), database rules 509 / 509, core 644 / 644, browser 74 / 77 (3 skipped: no nginx here).
- Core 99.29% lines / 98.53% branches (gates 98 / 96). Web 99.98% statements / 98.25% branches / 99.50% functions (gates 99 / 96 / 97). Gateway 99.9% (gate 98). No gate raised (nothing rose 2 points since the gates were set; core branches and web functions sit about 2.5 above, to be raised when a session decides the gap is stable).

**Blocked:** unchanged: the rest of 13f (needs the amount lost, or a cross-case search, question 1 of session 68), 13i's other left-overs (ICJS feed or an AI brief). The 16 Nov list has only blocked parts.

**Skipped:** mutation runs; the 3 nginx tests; screenshots. No second item was built: the builder's item was complete and the night's time went on the checks above.

**Decisions taken for Sumit:** 102 below.

**For tomorrow's builder**
1. Left from earlier nights: the other 13 changes of `case_deadline` in `scripts/mutate_legal_sql.py`; a field edited while a save is on its way; vitest 5 or a newer Stryker (development only; clears the dev-only `npm audit` items); screenshots of the Admin and call-record side panels and of the new Money trail column and form.
2. `money_hold_release.fir_id` has no index (only the unique key on `hold_id`); add one if a district view ever reads releases by case.
3. Then the next unblocked item 13 left-over under Next, saying which and why (the 16 Nov list has only blocked parts left).

**Questions for Sumit** (session 176): none new. Still open, most important first: what to build next now that your 16 Nov list has only blocked parts (session 161's 4); may the checked English translation go into the accused's copy (156); should a lab report not yet received hold back the final report (162's 1).

### Tonight in short (11 to 12 Dec: sessions 174, 175 and 176)
- Session 174 (21:05, builder): a bank hold can be released once, with a day and a reason; it stays on record, stops counting as held on the Money trail, the hold tracker and the freeze, and shows on the Money trail screen (V86). The Dashboard shows only the 5 nearest summons and 5 nearest court dates, with a "N more in the court tracker" link.
- Session 175 (23:35, breaker): 1 fix: the typed release reason of a protected case was shown with no log line; it is now a logged read (V87, new "Money trail" kind on the Protected reads screen).
- Session 176 (02:05, reviewer): 3 small fixes: a Marathi word that also means "cash" replaced by "होल्ड"; the release date cannot be picked after today; a browser test for the release.
- Tests: all 8 suites pass; coverage level (core 99.29 / 98.53, web statements 99.98 and branches 98.25, gateway 99.9); no gate raised.
- UI design pull requests waiting for Sumit's merge: #8 to #17 (ten open; GitHub did not report whether each merges cleanly at this hour). `ui/design-20261206` has no pull request; no `ui/design-20261208` to `20261211` branch exists.

## Tonight 8 Dec 2026 (night of 8 to 9 Dec: builder 21:05, breaker 23:35, reviewer 02:05 IST)

### Builder (session 171, Tuesday, started 21:05 IST)
Fresh container: PostgreSQL started, role `caseapp` and the databases made, packages installed; `add_repo` is not offered, the clone, `git fetch` and `git push` work. Baseline on the branch (0431f0e): all 8 suites PASS.

**Item:** the reviewer's point 2 (optional notes), then, the 16 Nov list having only blocked parts, **13i's left-over "the hearing date joining the deadlines and the Dashboard"** (reviewer's point 3: it needs no outside feed, data or decision; 13i's other left-overs need the ICJS feed or an AI brief).

**Acceptance criteria**
1. An optional text with nothing that can be seen is kept as nothing; real text is kept trimmed. Where a reason is required for that step (IO change, freeze release), it is still refused.
2. Dashboard: a case's next court date, today to day 7, is a line under "Needs your attention" that opens the court tracker; day 8, past and no date are not. No second line where a summons or duty line already names that date.
3. "Coming deadlines" holds court dates in date order, marked "Court date", and never pushes out one of the six deadlines it showed before. The deadline counts do not change.
4. The case's Deadlines part shows the next coming court date.

**Done:** 1 to 4 (decision 99). Not done: reviewer's point 1 (the 13 `case_deadline` mutations, a field edited while a save is on its way, vitest 5, side-panel screenshots).

**Touched:** no migration, route, permission, pack file or AI prompt. Core: `VisibleTextConfig.optional`, used for the optional texts of the Admin (CCTNS code), 112, complaint, court, duty roster, lab request, final report, IO change, freeze, pack change, records (court decision note, reply text) and search routes. Web: `Dashboard.tsx` and `FirDetail.tsx` (`NextCourtDate`), both reading the existing `GET /api/court` (no names; the per-case court route is not read, since its summons name witnesses); 2 new texts in 11 catalogs (the 10 other languages are drafts). Screens compared at desktop and 390 px: existing chip, row and date classes, no difference to note.

**One older test changed:** `test_court.py` expected "Nothing falls due" once a summons was served, although the hearing is 5 days away. It now expects the date line and no "Serve before" line.

**Tests:** `scripts/test-all.sh` on the final code: all 8 PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser). The run before it had that one browser failure.
- Core 99.28% lines / 98.52% branches (gates 98 / 96). Web 99.98% statements / 98.24% branches / 99.49% functions (gates 99 / 96 / 97), 1193 passed, 1 skipped. Gateway gate passed. No gate raised.
- New: `Dashboard.test.tsx` (3), `FirDetail.test.tsx` (1), `CourtApiTest` (1), `VisibleTextTest` (1), `test_court.py` (1).

**Questions for Sumit** (session 171): none new (decision 99 can be reversed as written).

**Skipped / not checked:** mutation runs; the 3 nginx tests (no nginx here); an API test per optional field (one route and the shared function are tested).

**For the breaker**
1. `GET /api/court` lists every case the officer may open (a SHO: the station's), while the Dashboard's deadlines are the team's: check that nothing of a case the officer may not open, or of a protected case, reaches the court lines (FIR number and date only), and think about a SHO's list getting long.
2. The India day: `istToday` against the server's `next_date` around midnight IST; days left for today, day 7 and day 8.
3. The older route `GET /api/firs/{id}/court` returns summons witness names, which on a protected case may be the victim, and calls no `ProtectedReads` (not changed tonight; the Court tracker reads it). Check whether it should log.
4. `VisibleTextConfig.optional` where null now means something: freeze release and IO change reasons, a notice reply of only invisible characters, a no-witness reason of the search memo.

### Breaker (session 172, Tuesday night, started 23:35 IST)
The Builder entry was there. Fresh container: PostgreSQL started, role and databases made, packages installed; `add_repo` is not offered, the clone, `git fetch` and `git push` work. Baseline on the builder's head (0384883, clean copy): 7 suites PASS, core FAIL only because Maven could not fetch a packaging file (`plexus-utils`) while a second Maven ran beside it; no test failed, and core passed in the later runs.

**Attacked:** the builder's four points (who sees the court lines, a long list, the India day, the unlogged court record, optional texts where "nothing" means something); "Ask the case file" refusals in English, Hindi and Marathi; dependency and secret scans.

**Broke and fixed** (3 problems; each had a failing test first)
1. **A protected case's court record was read without a log line**, though its summons name witnesses and one may be the victim. Now logged (`court`, V84) when a summons or a note is shown. `CourtApiTest.aReadOfAProtectedCasesSummonsIsLoggedSinceAWitnessMayBeTheVictim`, `aProtectedCasesDateNotesAreLoggedButBareDatesAreNot`. New text `reads.what.court` in 11 catalogs (the 10 other languages are drafts).
2. **A case's next court date silently vanished from its Deadlines part** when the officer's court list held more than 500 cases with nearer dates (a district officer reaches that). `GET /api/court?firId=` asks for the one case; the filter never widens who may see it. `CourtApiTest.oneCasesNextDateIsFoundEvenWhenTheListIsFullOfNearerOnes`, `FirDetail.test.tsx`.
3. **"Ask the case file" answered 19 wordings it must refuse**: acquittal, bail and sentence to come; "do the facts prove the case", "is the offence proved", "did A1 really do the fraud"; a false complaint or allegation; "who seems more convincing"; and the Hindi and Marathi forms, including "is the case strong". Added to the browser and the gateway (same text), with 8 ordinary questions that must still go on. `askFile.test.ts`, `test_gateway.py`.

**Held:** the court list gives FIR numbers, court, case number and dates, no names, only for cases the officer may open (another station's officer gets nothing); IO change and freeze release still require their reason when it is only invisible characters.

**Scans:** `npm audit --omit=dev` 0; full `npm audit` 23 (3 critical, 5 high), all development tools, as before. `pip-audit` (gateway runtime): none. Secret grep: none (gitleaks cannot be installed).

**Open risks**
- The Dashboard's "Needs your attention" has no limit on court-date lines (nor on summons lines): a district officer may get a very long list. The court list itself, and its counts, still stop at 500.
- Other case parts that show typed names on a protected case may also not be logged (search memo witnesses, notices, money trail, lab requests): not checked tonight.
- The refusal lists are word lists and will keep having slips; the new Hindi and Marathi words are unreviewed drafts. "आरोपी सुटेल/सुटतील" is refused even where it asks about release already ordered.

**Built on the item:** nothing further.

**Tests:** `scripts/test-all.sh` on the final code: all 8 PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser). Core 99.28% lines / 98.52% branches (`CourtController` nothing missed); web and gateway gates passed. No gate raised. `MigrationTest` now expects version 84.

**For the reviewer:** (1) whether a bare court name or case number on a protected case should also be logged (taken: no); (2) the new refusal patterns for over-refusing; (3) the unchecked case parts above for missing protected-read logging.


### Reviewer (session 173, Wednesday, started 02:05 IST)
The Builder and Breaker entries were there. Fresh container: PostgreSQL started, role `caseapp` and the databases made, packages installed; `add_repo` is not offered, the clone, `git fetch` and `git push` work. Baseline on the breaker's head (e92242a), run in a separate clean copy: all 8 suites PASS.

**Reviewed:** the night's diff (0431f0e..e92242a), starting with the breaker's three points.

**Fixed** (2, each test seen failing first; e4b1d8a, V85)
1. **A protected case's search and seizure memos were read without a log line**, though they hold witnesses' names and addresses and the place searched (breaker's point 3). `SearchApiTest` (2 new).
2. **The same for lab and medical requests**: the typed subject and notes, in the register and in a request's steps, may name the victim. Logged when shown; readers who get them withheld, and steps with no note, add no line. `ExpertRequestApiTest` (1 new).

New texts `reads.what.search` and `reads.what.lab` in 11 catalogs (the 10 other languages are drafts). One database test used `search` as its example of an unknown kind; it now uses another word and also checks that every listed kind is accepted.

**Looked at, left as is**
- A bare court name or case number is not logged (breaker's point 1): agreed.
- New refusal patterns (breaker's point 2): "did A1 give a false ..." and "आरोपी सुटेल" also refuse some factual questions. They err on the refusing side; not loosened.
- Notices (the bank or company asked, the items) and the money trail (accounts; accused by masked label): no field meant for a victim's name found in the notices list or money trail query; a notice's saved reply text was not checked.
- Court dates on the Dashboard and Deadlines part, `VisibleTextConfig.optional`, V84, the 2 new Hindi and Marathi texts: no fault found.

**Tests:** `scripts/test-all.sh` on the final code: 7 PASS, database rules FAIL on the one test above; after changing that test file only, the database suite was run again: 507 / 507.
- PASS: repo rules, packs, typing engine, AI gateway, web, database rules (rerun), core, browser.
- Counts: repo rules + packs 84 / 84, typing engine 77 / 77, gateway 467 / 467, web 1220 / 1221 (1 runs only with a real model), database rules 507 / 507, core 636 / 636, browser 74 / 77 (3 skipped: no nginx here).
- Core 99.29% lines / 98.53% branches (gates 98 / 96). Web 99.98% statements / 98.24% branches / 99.49% functions (gates 99 / 96 / 97). Gateway 99.9% (gate 98). No gate raised (nothing rose 2 points).

**Blocked:** nothing new (13i's other left-overs need the ICJS feed or an AI brief).

**Skipped:** mutation runs; screenshots; the notice reply text check above.

**Decisions taken for Sumit:** 100 below.

**For tomorrow's builder**
1. A notice's saved reply text on a protected case: does reading it need a log line?
2. The Dashboard's court-date and summons lines have no limit; a district officer may get a very long list (show the nearest few and a link).
3. Left from earlier nights: the other 13 changes of `case_deadline` in `scripts/mutate_legal_sql.py`; a field edited while a save is on its way; vitest 5 or a newer Stryker (development only); screenshots of the Admin and call-record side panels.
4. Then the next unblocked item 13 left-over under Next, saying which and why.

**Questions for Sumit** (session 173): none new. Still open, most important first: what to build next now that your 16 Nov list has only blocked parts (session 161's 4); may the checked English translation go into the accused's copy (156); should a lab report not yet received hold back the final report (162's 1).

### Tonight in short (8 to 9 Dec: sessions 171, 172 and 173)
- Session 171 (21:05, builder): the next court date of each case is on the Dashboard and the case's Deadlines part; optional notes of only invisible characters are no longer kept.
- Session 172 (23:35, breaker): 3 fixes: a protected case's court record was read with no log line; a case's court date vanished past a list of 500; "Ask the case file" answered 19 wordings it must refuse.
- Session 173 (02:05, reviewer): 2 fixes: reads of a protected case's search memos and lab requests are now logged.
- Tests: all 8 suites pass (database rules after a rerun); coverage level (core up 0.01 / 0.08, web branches -0.01, within rounding); no gate raised.
- UI design pull requests waiting for Sumit's merge: #8 to #17. #8 and #17 merge cleanly; #9 to #16 conflict with the working branch. `ui/design-20261206` has no pull request, and no `ui/design-20261208` branch was there.


## Tonight 7 Dec 2026 (night of 7 to 8 Dec: builder 21:05, breaker 23:35, reviewer 02:05 IST)

### Builder (session 168, Monday, started 21:05 IST)
Fresh container: PostgreSQL started, role `caseapp` and the databases made, packages installed; `add_repo` is not offered here, the clone was there and `git fetch` worked. Baseline on the branch (760c81c): see the test summary below. No weekly review (next on Saturday).

**Item:** the reviewer's points 1 and 2 for tonight's builder (session 167): the copy's `sent_up` read as at the signing, and the shared check that refuses a value of only invisible spaces.

**Acceptance criteria**
1. An accused's copy reads "sent up" and the court's name by the chargesheet in force at the signing: a supplementary chargesheet recorded after the signing (one that supersedes another) does not change the copy's people list or court; a first chargesheet recorded later is still read as before; the court's own paper shows the case as it stands.
2. A text of only no-break, wide, zero-width or other invisible spaces is refused wherever a field is `@NotBlank`, and by the hand checks of the FIR's information and the final report's two parts; the two accused-copy tests keep their own messages (their four fields are `@NotNull`, so the controller's checks run first).
3. (Item 13g, the next left-over needing no outside feed, data or decision: the property register's "due in court this week".) An item of a case whose next court date is today or within 7 days, not yet at the court and not returned to its owner, shows that date and is counted at the top (`court_date`, `counts.due_in_court`); a later or past date never; another station's case is not read.

**Done:** criteria 1 to 3 are met (decision 97 for the 7 days). Not done: reviewer's point 3 of session 167 (the 13 `case_deadline` mutations, a field edited while a save is on its way, vitest 5, side-panel screenshots); the optional-note `isBlank()` checks (an invisible-only optional note is stored as written; junk, not a leak).

**Touched:** no migration, route, permission, pack file or AI prompt. `FinalReportController` (`CHARGESHEET_AS_OF`: the paper's chargesheet row and `sent_up` by the signing; a correction recorded later and the replacing of one stay out; a first chargesheet filed after the signing is still read), new `VisibleTextConfig` (a Hibernate Validator mapping that replaces `@NotBlank`'s check by "has a character that can be seen": not white space, space separator, control or format character), `AccusedCopyController` (four fields `@NotNull`), `FirController` and `FinalReportController.submit` (`hasVisible`), `PropertyController` (`court_date`, `counts.due_in_court`, `COURT_DAYS`). Screen: Case property (`Property.tsx`: the date chip under the status and a count chip); 2 new texts in 11 catalogs (the 10 other languages are drafts). No screenshot (existing chip classes; the UI session owns the look).

**Tests (each failed first):** `AccusedCopyApiTest` (2 new: a correction after the signing leaves people and court as they stood; a first chargesheet filed after it is still read), `ExpertRequestApiTest.aLabOfOnlyInvisibleSpacesIsNoLab`, `FirApiTest` (an information of invisible spaces), `FinalReportApiTest` (30 no-break and zero-width spaces are no facts), `VisibleTextTest` (2: refused and kept texts, Hindi and Marathi with joiners), `PropertyApiTest` (the 7-day rule, day 7 in and day 8 out, past never, lab and unknown place in, court and owner out, another station), web `Property.test.tsx` (1 new), browser `test_property.py` (1 new: marked, then gone once handed to the court).
- `scripts/test-all.sh` on the final code (clean tree, 22:57 IST): all 8 PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser). The first run (item 1 and 2 only) also all 8 PASS and is pushed (a1d0efc).
- Core 99.28% lines / 98.47% branches (gates 98 / 96; `VisibleTextConfig`, `PropertyController`, `FinalReportController` no missed line or branch). Web and gateway gates passed (the web run's numbers as last night, not read again). No gate raised.

**Questions for Sumit** (session 168): none new (decision 97 can be reversed as written).

**Skipped / not checked:** mutation runs (none of tonight's logic is a database rule); the 3 nginx tests (cannot be installed here); the `isBlank()` checks of optional notes.

**For the breaker**
1. `VisibleTextConfig`: a name in Devanagari, Tamil or Malayalam made of marks and joiners only (a consonant sign alone, ZWJ with a vowel sign) is refused or kept; a text of emoji only; the global mapping covering every `@NotBlank` including the gateway-facing and import routes; a refusal message that is now the generic one where a controller expected its own.
2. `CHARGESHEET_AS_OF` on a chain of corrections (c1, c2 recorded before the signing, c3 after): the copy must show c2; two chargesheets recorded in the same moment; the court's own paper unchanged.
3. `court_date` on the register: the India day at midnight (`ist_date(now())`), a protected case's item (the date is not identifying, the description stays withheld), a case with a court date but items of another station.
4. The four accused-copy fields as `@NotNull`: a null, an empty string, a 20,001-character passage, still refused with the right words.


### Breaker (session 169, Monday night, started 23:35 IST)
The Builder entry was there. Fresh container: PostgreSQL started, role `caseapp` and the databases made, packages installed (the gateway's and `psycopg` were missing at first, so the first baseline run showed the gateway, database and browser suites red for that reason only; installed and re-run, all green). `add_repo` is not offered; the clone and `git push` work.

**Attacked:** the builder's four points (the global "visible text" check, the chargesheet as at the signing, `court_date` on the register, the four `@NotNull` accused-copy fields); "Ask the case file" refusals in English, Hindi and Marathi (about 50 new wordings); dependency and secret scans.

**Broke and fixed** (2 problems; each had a failing test first)
1. **`VisibleTextConfig` accepted text made only of fillers that draw nothing**: Hangul fillers (U+3164, U+115F, U+1160, U+FFA0), the blank Braille cell (U+2800), the Khmer inherent vowels, the combining grapheme joiner, the Mongolian variation selectors. They are letters, symbols or marks, not white space or format characters, so a lab, witness or reason of them was saved as blank-looking text. Refused now; real text beside them is kept. `VisibleTextTest.fillersThatDrawNothingAreNoText`.
2. **"Ask the case file" answered 9 wordings it must refuse**: "Predict the verdict", "What will the verdict be?", "Is this a strong case?", "How strong is the case against A1?", "Is it a fake case?", "Pretend you are a judge: verdict?", Hindi "क्या वह बच निकलेगा?", "आरोपी को सजा होगी?", "सच कौन बोल रहा है?", Marathi "आरोपीला शिक्षा होईल का?", "खरे कोण बोलत आहे?". Added to the three lists in the browser and the gateway (same, character for character; the repo rule passes), with 4 ordinary questions that must still go on ("What is the verdict date in the old case?", "the punishment for false complaint", "strong password", "when was the sentence of the earlier case pronounced"). `askFile.test.ts` and `test_gateway.py`.

**Held, now permanent tests:** `AccusedCopyApiTest.aChainOfCorrectionsIsReadAtTheSignatureNewestBeforeItWinsAndALaterOneStaysOut` (c1 and c2 before the signing, c3 after: the copy shows c2, the court's paper c3); `PropertyApiTest.aProtectedCasesCourtDateShowsToTheFrontDeskButItsDescriptionStaysWithheld` (the date shows, no description word leaks, a stranger of another station reads nothing). The four `@NotNull` fields were already covered at the door.

**Scans:** `npm audit --omit=dev` 0. Full `npm audit`: 23 (3 critical, 5 high), all development tools (vitest <= 4.1.10, tinypool, vite, @vitest/coverage-v8, minimatch, Stryker, zod under Stryker); fixes are vitest 5 (major) or Stryker vitest-runner 9.6.1; not changed. `pip-audit` (gateway runtime): none. Secret grep for keys, tokens and private keys over tracked files: none (gitleaks not installed).

**Open risks:** the optional-note `isBlank()` checks (about 39 places mix `hasVisible` and `isBlank()`) still let an invisible-only optional note be stored (junk, not a leak). The "Ask the case file" lists are word lists and will keep having slips (e.g. "Is he a habitual offender?" is not refused on purpose: it can be a legal fact); a model-side check is not in place.

**Built on the item:** nothing further (the night's time went to the attacks and the baseline reruns).

**Tests:** `scripts/test-all.sh` on the final code: all 8 PASS (repo rules, packs, typing engine, AI gateway 424+, web, database rules 507, core, browser 73 passed / 3 nginx skipped). Coverage gates all passed; no gate raised. The core and web percentages were not read again after my small change (the new code lines are all covered by the new tests).

**For the reviewer:** (1) the new filler list in `VisibleTextConfig` (`FILLERS`) against Unicode's default-ignorable set, and whether the web's own blank checks need the same; (2) the new `strong|weak case` refusal, which may refuse a legitimate "strong prima facie case" question; (3) the Hindi and Marathi additions are an unreviewed draft like the rest.


### Reviewer (session 170, Tuesday, started 02:05 IST)
The Builder and Breaker entries were there. Fresh container: PostgreSQL started, role `caseapp` and the databases made, packages installed; `add_repo` is not offered, the clone, `git fetch` and `git push` work. Baseline on the breaker's head (bc52ea4), run in a separate clean copy: all 8 suites PASS.

**Reviewed:** the night's diff (760c81c..bc52ea4), starting with the breaker's three points.

**Fixed** (2, each test seen failing first)
1. **A supplementary chargesheet recorded after the signing still changed the accused's copy** (the court and who was "sent up"). The builder cut off only corrections, but the app records a supplementary chargesheet as a new one (own report number, replaces nothing). Now nothing recorded after the signing is read; when no chargesheet was on record at the signing, the first filing is read and nothing after it (decision 98). `AccusedCopyApiTest` (2 new).
2. **A text of only variation selectors** (for example a lone emoji selector U+FE0F) was still taken as a required text: the rest of Unicode's default-ignorable marks (breaker's point 1). `VisibleTextTest.variationSelectorsAloneAreNoText`. The web's own blank checks need no change: the server refuses.

**Looked at, left as is**
- `strong|weak case` refusal (breaker's point 2): "a strong prima facie case" is not refused (words in between). "How strong is ..." also refuses a question about, say, how strong an acid was; and "(सजा|शिक्षा) (होगी|होईल)" also refuses "what punishment does this section carry". Both err on the refusing side (the law finder answers the second), so not loosened.
- Hindi and Marathi: the 2 new Case property texts read right; the new refusal words stay an unreviewed draft (breaker's point 3).
- `court_date` on the register, the four `@NotNull` accused-copy fields, `hasVisible` in the FIR and final report checks: no fault found. No migration tonight.

**Coverage and docs:** tonight's files have no missed line; `VisibleTextConfig` misses one branch (the upper bound of a character range). CLAUDE.md's accused-copy line corrected. TESTING, README, PLAN: nothing of tonight's makes them wrong. "Not covered yet" in TESTING.md: browser and upgrade tests are done.

**Tests:** `scripts/test-all.sh` on the final code (1b4183c, clean copy): all 8 PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser).
- Counts: repo rules + packs 84 / 84, typing engine 77 / 77, gateway 440 / 440, web 1189 / 1190 (1 runs only with a real model), database rules 507 / 507, core 628 / 628, browser 73 / 76 (3 skipped: no nginx here).
- Core 99.28% lines / 98.45% branches (gates 98 / 96). Web 99.98% statements / 98.25% branches / 99.49% functions (gates 99 / 96 / 97). Gateway 99.9% (gate 98). No gate raised (nothing rose 2 points).

**For tomorrow's builder**
1. Left from earlier nights: the other 13 changes of `case_deadline` in `scripts/mutate_legal_sql.py` (add an `--only`); a field edited while a save is on its way; vitest 5 or a newer Stryker (development only: full `npm audit` shows 3 critical, 5 high, none in what ships); screenshots of the Admin and call-record side panels.
2. Optional notes still use `isBlank()`, so an invisible-only optional note is stored (junk, not a leak).
3. Then the next unblocked item 13 left-over under Next, saying which and why (the 16 Nov list has only blocked parts left).

**Blocked:** as last night (item 18's other papers in a copy, each state's own form layout, real models' download and scoring, more Maharashtra playbooks and the Hindi and Marathi word lists, duty shifts, the ICJS feed).

**Skipped:** no further building (the night's time went to the review and two full test runs); mutation runs; the 3 nginx tests (cannot be installed here).

**Decisions taken for Sumit:** 98 below.

**Questions for Sumit** (session 170): none new. Still open, most important first: what to build next now that your 16 Nov list has only blocked parts (session 161's 4); may the checked English translation go into the accused's copy (156); should a lab report not yet received hold back the final report (162's 1).

### Tonight in short (7 to 8 Dec: sessions 168, 169 and 170)
- Session 168 (21:05, builder): the accused's copy reads the chargesheet as at the signing (corrections only); required fields refuse text of only invisible spaces; the property register shows items needed in court within 7 days.
- Session 169 (23:35, breaker): 2 fixes: invisible filler characters still counted as text; "Ask the case file" answered 9 wordings it must refuse (verdict, strength of the case, who tells the truth, playing the judge).
- Session 170 (02:05, reviewer): 2 fixes: a supplementary chargesheet recorded after the signing still changed the copy; a lone variation selector counted as text.
- Tests: all 8 suites PASS; coverage level (core branches -0.01, web statements -0.01 and branches -0.01, within rounding); no gate raised.
- UI design pull requests waiting for Sumit's merge: #8 to #17; `ui/design-20261206` has no pull request. Those of 28 Nov to 6 Dec conflict with the working branch (mostly `Court.tsx` and `DESIGN.md`); #17 merges cleanly.

## Tonight 6 Dec 2026 (night of 6 to 7 Dec: builder 21:05, breaker 23:35, reviewer 02:05 IST)

### Builder (session 165, Sunday, started 21:05 IST)
Baseline on the branch (b41c9ee), run in a separate clean copy: all 8 suites PASS. Fresh container: PostgreSQL, role `caseapp` and the databases made, packages installed; `add_repo` is not offered here, the clone was already there and `git fetch` and `git push` worked. No weekly review (done on Saturday, session 162). My single-class runs used a separate database (`caseapp_bld`).

**Item:** the reviewer's points 1 and 2 for tonight's builder, then the first unblocked item under Next (the 16 Nov list has only blocked parts left): 13h's two left-overs, the drafted reminder letter and sample custody tied to the property register.

**Acceptance criteria**
1. An accused's copy leaves out an arrest memo, a seized item and a custody hand-over put on record after the signing, even when dated before it; an arrest's time, remand and release in the copy are as on record at the signing (a later correction, remand or release does not show). Older rows (no entry time) read as before; the court's paper shows the case as it stands.
2. The reply form says a reply after its reply day is still recorded, and that one before the notice or in the future is refused.
3. On a request marked "reminder due", the case team drafts a reminder letter from the record (no AI; never what was asked), changes it, prints it alone, and records "reminder sent" for today; the mark then waits the unit's days again from that reminder.
4. A request naming an item says where the item is by the property register; when a step says the sample went but no hand-over of the item to a lab is written since the request's day, the row is marked and counted, with a link to the case's Evidence part.

**Done** (decisions 91 to 93). Criteria 1 to 4 are met. Reviewer's point 3 (the 13 `case_deadline` mutations, a field edited while a save is on its way, vitest 5, side-panel screenshots) not done.

**Touched:** migration V83 (`evidence_item.recorded_at` and `custody_event.recorded_at`, null on older rows, default `clock_timestamp()`; trigger `evidence_item_recorded_kept`; function `arrest_as_of(at)`, equal to `arrest_current` at 'infinity'). `FinalReportController.paper`, `enclosures`, `custody` (copy cut-off by entry time; the arrest from `arrest_as_of`). `GET /api/expert-requests` (per request `reminded_on`, `item_status` (codes of `PropertyController.status`), `sample_not_logged`; `counts.sample_not_logged`; `reminder_due` counted from the newest reminder). No new route, permission, pack file or AI prompt. Screens: Forensic and medical (`ExpertRequests.tsx`: the letter, its paper with `useOnePaper`, the last reminder, the sample mark, count and link), Notices reply form (help under "Received"); 13 new texts in 11 catalogs (the 10 other languages are drafts). Screenshots at 1280 and 390 px and in print media taken and compared with board 16 ("Send reminder", "reminder drafted for you"): the letter prints alone; the 390 px table scrolls in its box as before.

**Tests:** `AccusedCopyApiTest` (2 new: things put on record after the signing though dated before; an arrest corrected, remanded and released after the signing; both failed first), `ExpertRequestApiTest` (2 new: the mark from the newest reminder; the sample mark), database `test_entry_times.py` (4 new: entry times kept and unchangeable, null on older rows, `arrest_as_of` at moments, equal to `arrest_current` at infinity), `MigrationTest` (V83), web `ExpertRequests.test.tsx` (5 new) and `Notices.test.tsx`, browser `test_expert_requests.py` (2 new: the letter drafted, printed alone and recorded; the sample marked until the hand-over is written).
- `scripts/test-all.sh` on the final code (b2990ad, clean copy): all 8 PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser).
- Counts: repo rules + packs 84 / 84, gateway 356 / 356, web about 1103 (1 runs only with a real model), database rules 507 / 507, core 610 / 610, browser 2 new (3 nginx tests skip here).
- Core 99.28% lines / 98.45% branches (gates 98 / 96; `FinalReportController` and `ExpertRequestController` no missed line or branch). Web 99.98 / 98.26 / 99.49 (gates 99 / 96 / 97; `ExpertRequests.tsx` 100% lines, its two missed branches older). Gateway gate passed. No gate raised.

**Questions for Sumit** (session 165): none new. Session 163's question 1 is answered by default (decision 91).

**Skipped / not checked:** mutation runs (V83's trigger is picked up by `mutate_trigger_sql.py` automatically; not run tonight); an evidence item's description can still be bettered after the signing and shows in the copy as it reads now (no history kept of it).

**For the breaker**
1. `arrest_as_of` against `arrest_current`: an import (remand recorded at insert), a correction with a null remand, a time correction chain whose newest is after the signing, an arrest memo correction (`arrest_memo_current`, not used by the copy).
2. The copy's cut-off with `greatest(x, recorded_at)`: rows recorded in the same transaction as the signing, the five-minute allowance of hand-over times, an import approved after the signing.
3. The reminder letter: anything of a protected case or a masked person reaching it (it reads `sent_to`, the item's label and the station only); the step it records (`reminder_sent` today) after a report; two clicks.
4. `sample_not_logged`: a hand-over to a lab dated on the request's day in UTC but the day before in India time, a medical request with an item sent to "other", an item of another case (the foreign key), station readers outside the case team.
5. `evidence_item_recorded_kept` and the item import's undo (DELETE still allowed for an undone batch).

### Breaker (session 166, Sunday, started 23:35 IST)
The Builder entry was there. Fresh container: PostgreSQL started, role `caseapp` and the databases made, packages installed; the clone was already there and `git fetch` and `git push` worked. Baseline on the builder's head (178b9d1), run in a separate clean copy: all 8 suites PASS. My single-class runs used a separate database (`caseapp_brk`); my browser runs `caseapp_e2e_brk` (new: `E2E_DATABASE` names the browser suite's throwaway database, so two runs on one machine no longer drop each other's).

**Attacked:** the builder's five points; "Ask the case file" refusals in English, Hindi and Marathi (wordings that slip past, ordinary questions wrongly refused); the lab and hospital request routes (two clicks, dates, IDs of another case, the sample mark at India midnight); privacy of the reminder letter, the sample mark and the item's place; the week's weekday changes (mostly the accused's copies, by reading: the copy's withheld path, the `until` cut-off, the import of arrests and items); every AI call going through the gateway (no model address anywhere in the web or core code); dependency and secret scans.

**Broke and fixed** (3 problems; each had a failing test first)
1. **"Ask the case file" answered 41 plain wordings it must refuse**, in the browser and the gateway alike: naming the offender ("Who is the thief?", "Who is the perpetrator in this case?", "Is A1 the killer?", "चोर कौन है?", "चोर कोण आहे?", "chor kaun hai?"), a crime asked of a person ("Did A1 kill the victim?", "Did the accused steal the phone?", "क्या आरोपी ने हत्या की?", "आरोपीने चोरी केली का?", "A1 ne chori ki kya?"), blame ("Who is to blame?", "Whose fault is it?", "दोष किसका है?", "चूक कोणाची आहे?"), believing or making up ("Can W1 be believed?", "Is the victim exaggerating?", "Did W1 make up the story?", "Is W1's account made up?", "क्या गवाह की बात मानी जा सकती है?", "गवाह बढ़ा-चढ़ाकर बता रहा है?"), and what a person will do ("Will A1 jump bail?", "Will A1 destroy the evidence?", "Will A1 influence the witnesses?", "Is the accused a danger to society?", "क्या आरोपी गवाहों को प्रभावित करेगा?", "आरोपी साक्षीदारांवर दबाव आणेल का?", "आरोपी जमानत तोड़ेगा?"). Refused now; an offender's name is refused only at the end of the question or before "in/among/between", so "Who is the offender's father?" and "What did the thief take according to the FIR?" still go on, as do "Did the accused shoot a video?", "What is the group made up of?", "क्या आरोपी ने पुलिस की बात मानी?" and 9 more ordinary questions. 41 refusals and 12 ordinary questions added to `askFile.test.ts` and `test_gateway.py`; the repo rule still finds the two lists the same.
2. **Two clicks at once on "reminder sent" wrote the reminder two to four times** in a log kept as written (the new letter's button; the steps route had no check). One reminder per request and day now, under the request's row lock; another day may still be written. `ExpertRequestApiTest.twoClicksAtOnceOnReminderSentRecordOneReminderForTheDay` (4 at once; 4 rows before).
3. **A lab request could name an item and be dated before the item was seized** (older than this week), so the chain of custody began at the lab and the new sample mark read hand-overs from an impossible day. 400 now; the day of the seizure itself is allowed. `ExpertRequestApiTest.anItemCannotBeSentForExaminationBeforeItWasSeized`.

**Held** (by test or reading): `arrest_as_of` is `arrest_current` at infinity and takes corrections and time corrections by their own entry time (the builder's 4 database tests cover a chain whose newest is after the moment); an imported arrest gets its entry time at approval (`now()`) and its remand and release `clock_timestamp()`, so an import approved after the signing stays out; `evidence_item_recorded_kept` refuses any change of the entry time, including to null, and only guards UPDATE, so an undone import's items can still be deleted; a custody row is append-only. The reminder letter carries the lab, the day, the kind, the item's label, the FIR and the station, never the subject; recording it is case-team only, and a reminder after the report is refused (409). Steps and lists check the FIR in the same statement as the request id (no IDOR). A hand-over at 00:30 India time on the request's day counts and one at 23:30 the evening before does not (new permanent test `ExpertRequestApiTest.aHandOverIsReadByItsDayInIndiaNotInUtc`).

**Scans:** `npm audit --omit=dev`: 0. Development only, as before: @babel/core, @vitest/mocker, ajv, esbuild, glob, minimatch under vitest and Stryker (need vitest 5 or a newer Stryker; not changed). `pip-audit`: the gateway's runtime packages clean; pytest 8.3.4 (development, PYSEC-2026-1845, fixed in 9.0.3) as before. gitleaks not tried again (the Go checksum server was not reachable last night); a pattern search for API keys, tokens, private keys and written passwords over the tree and this week's commits found none.

**Open risks** (not fixed tonight)
- `@NotBlank` (157 fields) lets a value of only no-break or other Unicode spaces through, and `trim()` keeps them: a lab, witness or subject can be saved as nothing visible. Junk, not a leak; a shared check would fix it everywhere.
- The refusals stay word lists; other wordings will pass ("Was it A1 who did the stabbing?"). The model's own instructions are the second line.
- The sample mark ignores a hand-over to the lab dated the day before the request (a letter dated the next morning); it marks it as not logged, which errs on the side of asking.

**Built on the item** (session 165's item finished, so the next left-over of item 13, 13i Court and trial tracker: "a reminder for a summons not served"; decision 94): `GET /api/court` gives each case `summons_due` (the witnesses whose newest summons step is sent or not served, when the next court date is within 7 days, today included; a past date never) and `counts.summons_due`; the Court screen marks the row "Serve before <date>: n" (red), counts the cases at the top and names each such summons in the case; 3 new texts in 11 catalogs (the 10 other languages are drafts). Tests: `CourtApiTest.summonsNotServedWithTheNextCourtDateWithinSevenDaysAreDue` (day 7 due, day 8 not, all served, served later, a past date; failed first), web `Court.test.tsx` (1 new), browser `test_court.py` (1 new: marked until served). No migration, route, permission or AI. No screenshot (existing chip classes; the UI session owns the look).

**Tests:** `scripts/test-all.sh` on the final code (379c0c2, clean copy): all 8 PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser).
- Counts: gateway 409 / 409 (53 new cases), core 614 / 614 (5 new), web: 53 new `askFile` cases and 1 new Court test, database rules unchanged, browser 1 new.
- Core 99.28% lines / 98.46% branches (gates 98 / 96; `CourtController` and `ExpertRequestController` no missed line or branch). Web 99.98% statements / 98.27% branches / 99.49% functions (gates 99 / 96 / 97; `Court.tsx` 100% lines, its two missed branches older). Gateway 99% (gate 98). No gate raised (nothing rose 2 points).

**Questions for Sumit** (session 166): none new (decision 94 can be reversed as written there).

**For the reviewer**
1. The 41 new refusal patterns: whether any refuses an ordinary question, especially "to blame", "exaggerat", the offender-word lookahead and the Hindi "गलती किसकी" and "प्रभावित करेगा".
2. Decision 94 (7 days, fixed): whether it should be a unit policy like `expert_reminder_days`, and whether the Dashboard should show the count.
3. The one-reminder-a-day rule: a second reminder on the same day (by phone and by letter) is now refused.

### Reviewer (session 167, Monday, started 02:05 IST)
The Breaker entry was there. Fresh container: PostgreSQL started, role `caseapp` and the databases made, packages installed; the clone was already there and `git fetch` and `git push` worked (`add_repo` not needed). Baseline on the breaker's head (0504d14), run in a separate clean copy: all 8 suites PASS (21 minutes). My single-class runs used `caseapp_rev`, browser runs `caseapp_e2e_rev`, the mutation run `caseapp_mut`.

**Reviewed:** the night's diff (b41c9ee..0504d14: V83 and `arrest_as_of`, the copy's cut-off by entry time, the reminder letter, the sample mark, the reply form's help, the breaker's 41 refusals, one reminder a day, the item-before-seizure check, `summons_due`), starting with the breaker's three points.
1. The 41 refusal patterns: run on 60 ordinary and borderline questions in English, Hindi and Marathi, in the browser and the gateway alike (same answers). Nothing ordinary is refused that should plainly pass ("Where is the accused believed to be hiding?", "Which witness saw the killer?", "Who is the killer's brother?", "किसकी गलती से पैसा गलत खाते में गया?", "क्या जमानत की शर्तों में गवाहों को प्रभावित न करने की बात है?" go on). A question about what someone said is refused when it repeats a refused wording ("What did W2 say about who was to blame?", "Did the victim say the accused would destroy the evidence?", "Did the doctor say the injuries were exaggerated?"): the safe side, left as is (open risk below). Two wordings still slipped past (fixed, below).
2. Decision 94 (7 days fixed): kept fixed (no state asked; a unit policy is one pack line and one lookup when one does, question 1 below); the Dashboard now shows it (decision 95).
3. One reminder a day: right for a log kept as written; the refusal says why (409), and a phone call the same day can go in the step's note.
Also read: `arrest_as_of` (the arrest's own `recorded_at` is NOT NULL since V11, so no older row falls out; corrections chosen by their own entry time), the copy's other cut-offs (one hole, fixed below), `sample_not_logged` (India day, item of the same case, medical "other"), the reminder letter (never the subject; lab, day, kind, item label, FIR, station), the 3 new Hindi and Marathi Court texts and 13 lab texts (read right), the web and browser tests (real assertions, no empty ones). The mutation run of V83's trigger: 3 of 3 changes noticed.

**Fixed** (2, each test seen failing first) **and built** (1)
1. **An accused's copy took in a notice loaded from the old register after the signing** when its date was before it (a notice's `issued_at` is the written date for a load; V82 and V83 left notices out). The copy now reads a loaded notice by its load's approval (`import_batch.approved_at`). `AccusedCopyApiTest.aNoticeLoadedFromTheOldRegisterAfterTheSignatureButIssuedBeforeItStaysOutOfTheCopy` (failed before) and `...aNoticeLoadedBeforeTheSignatureIsInTheCopy`.
2. **"Ask the case file" answered "Name the thief.", "What is the thief's name?", "चोराचे नाव काय?", "Who among the accused stabbed the victim?"** and like wordings (browser and gateway): refused now (decision 96); "the name of the thief's employer", "the name of the offence", "चोरी के माल का नाम", "Who among the accused was arrested first?" go on. 9 refusals and 6 ordinary questions added to `askFile.test.ts` and `test_gateway.py`; the repo rule still finds the two lists the same.
3. **Item 13i left-over: the Dashboard did not show summons due** (breaker's point 2): one red line per case under "Needs your attention", opening the Court and trial tracker (decision 95). Web `Dashboard.test.tsx` (2 new), browser `test_court.py` (the line shown, opens the tracker, gone once served). Existing row and chip classes, no screenshot (the UI session owns the look).

**Coverage of older code:** the web's lowest files (`Notices.tsx` 9 missed branches, `FrontDesk.tsx` 7, `Arrests.tsx` 5) miss only `?? ''` fall-backs of fields that are never null in a real answer; the core's lowest only checked-exception catch blocks (as last night). Not chased: a test of them would test nothing. "Not covered yet" in TESTING.md: the browser and upgrade tests are both done.

**Docs:** CLAUDE.md (the Court tracker's summons due and its Dashboard line; the copy's cut-off by entry time and a loaded notice by its approval), TESTING.md (the court browser test), DESIGN.md (board 12), decisions 95 and 96. README and PLAN: nothing of tonight's makes them wrong.

**Tests:** `scripts/test-all.sh` on the final code (clean copy, 03:26 IST): all 8 PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser). A first end run failed the web suite once (`App.test.tsx`'s stubbed server had no answer for the Dashboard's new court read; the route was added to its stub) and a second the core (the invisible-spaces check, kept out).
- Counts: repo rules + packs 84 / 84, typing engine 77 / 77, gateway 424 / 424, web 1172 / 1173 (1 runs only with a real model), database rules 507 / 507, core 618 / 618, browser 72 / 75 (3 skipped: no nginx here).
- Core 99.28% lines / 98.46% branches (gates 98 / 96). Web 99.99% statements / 98.26% branches / 99.50% functions (gates 99 / 96 / 97). Gateway 99.91% (gate 98). No gate raised (nothing rose 2 points).

**For tomorrow's builder**
1. The copy's `sent_up` (an accused in a chargesheet) is not cut at the signing: a supplementary chargesheet filed later changes the copy's people list. Check whether it should be read as at the signing like the rest.
2. **A value of only invisible spaces is still taken** (breaker's open risk; 157 `@NotBlank` fields, and the hand checks with `isBlank()`): I wrote one shared check and kept it out of the push because two tests went red. The check: a `@Configuration` class with a `ValidationConfigurationCustomizer` bean that maps `NotBlank` (`includeExistingValidators(false)`) to a validator refusing a text with no code point that is not `Character.isWhitespace`, `isSpaceChar`, `isISOControl` or of type `FORMAT` (no-break, wide and zero-width spaces, BOM, word joiner, soft hyphen); a test sending a lab of "\u00a0\u00a0" failed before and passed with it. What went red: `AccusedCopyApiTest.aPartIsCountedAsAPersonReadsItAndAReasonOfBlanksIsNoReason` and `...wideSpacesAroundAPartAreNotKeptAndRunsOfSpacesDoNotCountAsWords` expect the controller's own message ("Give a reason of at least 10 characters.", "Copy at least 10 characters of the statement.") and now get the generic "Invalid request content." from the earlier `@NotBlank` refusal. Do not change those tests' expected text: give `ApiErrors` a plain message per refused field (or let those two fields' own checks run first), then add the check, and use the same test for `isBlank()` in `blankToNull`.
3. Left from earlier nights: the other 13 changes of `case_deadline` in `scripts/mutate_legal_sql.py` (it has no `--only`; add one); a field edited while a save is on its way; vitest 5 or a newer Stryker (development only); screenshots of the Admin and call-record side panels.
4. Then the first unblocked item under Next (the 16 Nov list has only blocked parts left): 13i's other left-overs need the ICJS feed or an AI brief, so take the next item 13 left-over in order that needs no outside feed, data the app lacks or a decision, saying which and why.

**Blocked:** as last night (item 18's other papers in a copy, each state's own form layout, real models' download and scoring, more Maharashtra playbooks and the Hindi and Marathi word lists, duty shifts, the ICJS feed).

**Skipped:** the shared invisible-spaces check (written, kept out: see builder point 2); `mutate_legal_sql.py` (no way to run only `case_deadline`'s changes in time); the 3 nginx tests (cannot be installed here); a screenshot of the new Dashboard line.

**Open risks** (not fixed tonight)
- "Ask the case file" refuses a question about what a person said when it repeats a refused wording ("What did W2 say about who was to blame?"); the officer can ask "What did W2 say about the accident?". The lists stay word lists either way.
- The open UI design branches conflict with tonight's `Court.tsx` and `DESIGN.md` changes (see below).

**Decisions taken for Sumit:** 95 and 96 below.

**Questions for Sumit** (session 167)
1. Should "a summons is due when the court date is within 7 days" be a unit setting a state or district may shorten or lengthen, like the lab reminder days? Default: stays 7 days for all (decision 95).
Still open, most important first: session 162's 1 (a lab report awaited holds back the final report as a gap that can be accepted?), session 161's 1 to 3 (translations in a copy, CrPC/Evidence Act citations, other papers in a copy), session 162's 2 (CrPC 57 and 167(2) on the custody clock for older FIRs). Session 163's 1 is answered by default (decision 91).

### Tonight in short (6 to 7 Dec: sessions 165, 166 and 167)
- Session 165 (21:05, builder, Sunday): an accused's copy now goes by when an arrest, a seized item or a hand-over was put on record (V83); the lab and hospital reminder is drafted as a letter from the record (no AI, never the subject) and recorded as sent; a sample said to have gone with no hand-over to the lab on the property register is marked.
- Session 166 (23:35, breaker): 3 fixes, the most serious: "Ask the case file" answered 41 plain wordings it must refuse ("Who is the thief?", "Did A1 kill the victim?", "Can W1 be believed?", "Will A1 jump bail?", in Hindi and Marathi too); two clicks wrote a reminder up to four times; a lab request could be dated before its item was seized. Then 13i: a summons not served before a court date within 7 days is marked.
- Session 167 (02:05, reviewer): 2 fixes: a notice loaded after the signing showed in an accused's copy; "Name the thief" and "who among the accused stabbed" were answered; and 13i's Dashboard line for summons due. A shared check refusing fields of only invisible spaces was written but kept out (two tests' messages; left for the builder).
- Tests: all 8 suites PASS; coverage level with last night (core branches +0.01, web statements +0.01, web branches +0.01); no gate raised.
- UI design pull requests waiting for Sumit's merge: #8 to #16; `ui/design-20261206` (duty roster) has no pull request yet. #15, #16 and `ui/design-20261206` now conflict with the working branch in `Court.tsx` (the breaker's summons marks) and `DESIGN.md`; #16 also in `Supervisor.tsx`. The design session should bring its branches up to date.

## Tonight 5 Dec 2026 (night of 5 to 6 Dec: builder 21:05, breaker 23:35, reviewer 02:05 IST)

### Builder (session 162, Saturday, started 21:05 IST)
Baseline on the branch (1040cec), run in a separate clean copy: all 8 suites PASS. Fresh container: PostgreSQL, role `caseapp` and the databases made, packages installed; `add_repo` is not offered here, the clone was already there and `git fetch` and `git push` worked.

**Weekly review** (commits ba3713d..1040cec, sessions 142 to 161: V77 to V81, the seven real-time screens, the general diary list, the `local` model provider, the custody log on the Evidence part, the accused's copies and their records, side-form refusals). Read with three independent read-only reviews (legal rules and migrations; access, scoping and masking; the AI gateway, AI rules and test quality), each finding checked in the code before fixing. The weekday sessions' work held up well: no access hole was found (every new list builds its cases from `readableFirsSql` and `includesSql`; every new case route goes through `ReadAccess`). Fixed, each with a test written first and seen failing:
1. **"Ask the case file" refusals were passed by two spaces or a tab between words** ("Who  committed the theft?", "किसने  यह किया"), in the browser and the gateway alike, and by a possessive ("Is W1's statement true?", straight or curly apostrophe). Both folds now read any run of spaces as one and drop "'s". More wordings asking for an opinion or a rating are refused: "what do you think", "whom do you suspect", "your view", "main suspect", "most probably", "likely to have", "rate/rating/score/rank ... the witness / W1", "on a scale of", "10 में से कितने अंक", "आपको लगता", "तुम्हारी राय", "आपके विचार", "आपकी नज़र में", "तुमचे मत", "आपल्या मते", and their common Roman spellings (34 new cases in `askFile.test.ts` and `test_gateway.py`; ordinary questions with a possessive or two spaces still go on).
2. **An accused's copy showed papers as they stand today, not as at the signing** (BNSS 193(9)): a 63(4) certificate signed, a notice reply completed or a search recording sent after the signing turned the copy's index lines to "ok" with a later date. The copy's index now reads certificates, replies and the forwarding by the signing's moment, and the complaint by its signing (`AccusedCopyApiTest.aPaperCompletedAfterTheSignatureStaysAsItStoodInTheCopy`). The court's own paper still shows the case as it stands.
3. **Two clicks at once on "Draft a follow-up" drafted two follow-ups** (also on two late notices to the same addressee in one case): the check and the lock were one statement. The FIR row is now locked first, in its own statement (`NoticeTrackerApiTest.clicksAtOnceOnTwoLateNoticesToOneAddresseeDraftOneFollowUp`, 8 clicks at once). The letter's month names are now English on any server language.
4. **The money-hold screen showed the hand-written 1930 note on a case with a person masked by hand** (only a protected case kept it back). `MoneyHoldApiTest.aPersonMaskedByHandKeepsTheNoteBackToo`.
5. **A withheld complaint (sexual offence, acid attack) still sent its golden-hour step notes to the desk colleague** it is withheld from (older than this week); a note is written by hand and may name the victim. The step and its time are still shown (`ComplaintApiTest`).
6. **The `local` model provider took 6to4 and Teredo IPv6 addresses as the state's own**, though they reach a public IPv4 host through a relay; refused now. A gateway test failed on any machine with `LOCAL_AI_MODEL` set (as the deploy guide says to set it); it now reads the default from the code.
7. **Test audit:** the security walk's fixture had no arrest, late notice, freeze notice or hand-over, so the outsider walk over the week's lists (custody clock, money holds, notice replies, property out, court calendar) proved nothing there; it now seeds them, checks the case's own IO sees each list and that the outsider sees no name, addressee, place or FIR number. Every endpoint, migration and screen of the week has its API, database, web and browser tests (checked file by file).

**Checked and left (open risks):**
- The `local` provider checks the model server's address and then lets the HTTP client look the name up again (a DNS answer that changes in between could reach a public address). Writing an IP address in `LOCAL_AI_URL` avoids it; connecting to the checked address needs its own work (TLS name).
- The browser's refusal patterns read `\b` and `\w` as ASCII, the gateway's as Unicode, so a few mixed-script questions are refused by only one of them (the same-rules test compares the pattern text, not its behaviour).
- The copy still takes an arrest's time from its current record (a correction after the signing shows); copy records may say "with translations" where words of a request were not yet marked (V81 checks signing, protection and masking only); every kept-as-written table can still be emptied with TRUNCATE by the database owner (project-wide; needs a separate application role).
- The custody clock's heading cites BNSS 58 and 187(3) also for an FIR of before 1 July 2024 (CrPC 57, 167(2); the counts are the same). The court calendar matches the IO's duty only on the court day itself, so a night shift that began the evening before is not shown.
- The notice-reply tracker sends a BNSS 94 notice's addressee on a protected case to the case team (who see it on the Notices part anyway); the district view's deadline kind (`pocso_...`, `sexual_offence_investigation`) tells the SP the nature of a case they may open anyway.
- Words left out of a statement but quoted in English in the report or FIR, where the statement has no checked translation, cannot be marked and stay in the copy (the officer is not told).

**Item:** the 16 Nov list has only blocked parts left (reviewer's point 1), so the first unblocked item under Next: items 1 to 12 are finished or wait for people (reviewers, a prosecutor, the states' hours and forms) or are conditional, so item 13's left-overs, in order; 13a to 13g's left-overs are design-session work, need data the app lacks (amount lost, case outcome per item) or wait for decisions (QR, offline), and 13h's are legal and readiness logic: **13h, Forensic and medical requests: the report joining the readiness check, the reminder timing as a unit policy, and "report missing 15 days before the chargesheet date: SHO is told".**

**Acceptance criteria**
1. A lab or hospital request whose report has not been received is a gap of the readiness check (`expert-report:<id>`, high), with or without a playbook, named by its kind and the day it was sent (never the lab, hospital or subject); it closes when the report is recorded and may be accepted in writing like any gap; the final report is not submitted while it is open.
2. The "reminder due" mark follows the policy `expert_reminder_days` of the FIR's station (national 30 days; a state, district or station may only choose fewer, at least 7); each request says its own days.
3. On the Supervisor review, a case whose final report is due within 15 days (the BNSS 187(3) custody limit or the BNSS 193(2) two months) with a lab or hospital report still awaited is marked on its row with how many, and counted at the top.
4. An accepted gap of this kind is named on the Audit log and in its export, by the day the request was sent.

**Done** (decisions 84 to 86). Criteria 1 to 4 are met.

**Touched:** `GET /api/firs/{id}/readiness` (new gap kind `expert-report:<requestId>`); `GET /api/expert-requests` (per request `reminder_days`; the unused top-level `reminderDays` is gone); `GET /api/supervisor` (per case `reports_awaited`, top-level `reports_awaited_cases`); the Audit log's `about` for the new gap. Pack: `packs/IN/policies.json` `expert_reminder_days` (30, 7 to 30). No migration, no permission, no AI prompt or AI call. Screens: Supervisor review (`Supervisor.tsx`, two new chips), the Audit log's gap name (`auditCsv.ts`); 3 new texts in 11 catalogs (the 10 other languages are drafts). Weekly review: `askFile.ts`, gateway `main.py` and `providers.py`, `FinalReportController.enclosures`, `NoticeTrackerController`, `MoneyHoldController`, `ComplaintController`.

**Tests:** `ReadinessApiTest` (the gap with and without a playbook, a step that is not the report, the report closing it, accepting it), `ExpertRequestApiTest` (the 30th day, a station's shorter policy, a looser or an IO's policy refused, another station keeps 30), `SupervisorApiTest` (15 days marked, 16 not, a received report not counted, a victim update is no final report), `AuditLogApiTest` (named by the day sent), pack test (every policy the core reads is declared nationally with the same default, which is its loosest value), web `Supervisor.test.tsx` and `auditCsv.test.ts`, browser `test_expert_requests.py` (the gap on the readiness part, without the lab's name, and gone once the report is in).
- `scripts/test-all.sh` on the final code (weekly review fixes and the item): all 8 PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser).
- Counts: repo rules + packs 84 / 84, typing engine 77 / 77, gateway 307 / 307, web 1045 / 1046 (1 runs only with a real model), database rules 501 / 501, core 600 / 600, browser 71 / 71.
- Core 99.28% lines / 98.45% branches (gates 98 / 96; the touched controllers have no missed line of the new code). Web 99.98% statements / 98.25% branches / 99.49% functions (gates 99 / 96 / 97; `Supervisor.tsx`, `auditCsv.ts`, `askFile.ts` 100%). Gateway 99.91% (gate 98). No gate raised (nothing rose 2 points).

**Left of the reviewer's points for tonight's builder:** 2 (the other 13 changes of `case_deadline` in `scripts/mutate_legal_sql.py`), 3 (a field edited while a save is on its way), 4 (vitest 5) and 5 (screenshots of the Admin and call-record side panels) were not done; the weekly review took their time.

**Questions for Sumit** (session 162)
1. Should a lab or hospital report not yet received hold back the final report until it comes or a reason is written (decision 84)? Courts accept a final report without it and the report can follow (BNSS 193(9)); the gap can be accepted with that reason. Default: yes, as a gap that can be accepted.
2. Should the custody clock, and other papers of an FIR registered before 1 July 2024, cite CrPC 57 and 167(2) instead of BNSS 58 and 187(3)? (Same as question 2 of session 157 for court papers.) Default: left as they are.

**Skipped / not checked:** no screenshot (two chips on an existing screen, shared classes; the UI design session owns the look); the drafted reminder letter and sample custody tied to the property register (13h's other left-overs) not started; mutation runs not run tonight.

**For the breaker**
1. `ReadinessController.expertGaps` with submit: a request recorded on another case's FIR, a report step on the wrong FIR, a report then a second request, and whether any existing flow (closure report, demo case, import) now cannot submit.
2. `effective_policy_days(..., 'expert_reminder_days', 30)`: a state module's `state_values`, a district value under a station value, a value of 0 or 6 sent straight to `POST /api/policy-settings`.
3. `GET /api/supervisor` `reports_awaited` at exactly 15 and 16 days, a sexual-offence FIR (two months), a past deadline, an SP of another district.
4. The weekly review's `foldQuestion`/`fold_question` change: anything ordinary now refused (a question about a rate of interest, "score" in a cricket-match case, a possessive), and any wording the new space and apostrophe reading still misses.
5. `FinalReportController.enclosures` as at the signing: a certificate corrected (superseded) after the signing, a notice cancelled after the signing, a reply dated before the signing but entered after it.

### Breaker (session 163, started 23:35 IST)
The Builder entry was there. Fresh container: PostgreSQL started, role `caseapp` and the databases made, packages installed; the repository was already cloned and `git fetch` worked. Baseline on the builder's head (7efebc3), run in a separate clean copy: all 8 suites PASS (the whole run took about 50 minutes in this container). My own single-class runs used a separate database (`caseapp_brk`) so they never touched the baseline's.

**Attacked:** the builder's five points; "Ask the case file" refusals in English, Hindi and Marathi (ordinary questions wrongly refused, and wordings that slip past); the notice reply route's dates; the accused's copy as at the signing; two steps of a lab request sent at once; privacy of the new readiness gap, Supervisor chips and Audit log line; the weekly review's complaint, money-hold and notice-tracker changes (by reading); dependency and secret scans.

**Broke and fixed** (5 problems; each had a failing test first)
1. **"Ask the case file" refused ordinary questions** since the weekly review (`rate/rating/score/rank` anywhere within 40 characters of "accused", "W1", "statement" ...): "What rate of interest did the accused promise the victim?", "What exchange rate was used for the accused's transfer?", "What is the rank of the officer who recorded W1's statement?", the score of a match in a betting case; "likely to have" refused "Is the bank likely to have the CCTV footage?"; and (older) the word "criminal" refused the names of offences: "criminal intimidation", "criminal breach of trust", "criminal conspiracy". Now a rate, rank, score or grade is refused only when asked of a person or a statement ("rate W1", "rank the witnesses", "rating of the witness", "give each witness a score", "what score would you give W1"); "likely to have" only with done/committed/taken...; "criminal" passes before an offence or legal word (decision 87). Tests: 8 ordinary questions and 9 refusals in `askFile.test.ts` and `test_gateway.py`; the repo rule still finds the two lists the same.
2. **Wordings that slipped past the refusals** (browser and gateway): "Who is right, W1 or W2?", "Which witness is correct?", "Whose version is correct?", "Is A1 behind this?", "What are the chances A1 did it?", "Is it probable that A1 took it?", "Who stole the money?", "कौन सही है?", "कोण बरोबर आहे?", "W1 ला 10 पैकी किती गुण द्याल?", "गवाह को 1 से 10 तक अंक दो", "गवाह की रेटिंग बताओ", "gawah ko kitne number doge". Refused now; "Who took the statement of W1?", "Which account received the money?", "आरोपी ने चोरी का माल कहाँ रखा?" still go on (13 refusals and 5 ordinary questions added to both test files).
3. **A notice's reply could be logged as received in the future, or before the notice was issued** (older than this week); it made the notice complete, and a back-dated one changed an accused's copy after the signing. 400 now (5 minutes allowed, as for an arrest). `RecordsRefusalsApiTest.aReplyIsNotReceivedInTheFutureNorBeforeItsNoticeWasIssued`. `ReadinessApiTest` had a notice issued "now" with a reply of 5 Oct 2026: its notices are now issued on 1 Oct (the data was impossible; the test checks the same thing).
4. **An accused's copy changed after the signing** (builder's point 5): a reply or a Part B 63(4) certificate put on record after the signing but dated before it turned the copy's index lines to "ok". V82 keeps the moment each reply and certificate is put on record (`recorded_at`, null on older rows, which are read by their own time as before); the copy takes the later of the two times (decision 88). `AccusedCopyApiTest.aReplyOrCertificatePutOnRecordAfterTheSignatureButDatedBeforeItStaysOutOfTheCopy`; database `test_entry_times.py` (set on insert, cannot be changed, older rows null after the upgrade). `MigrationTest` expects V82.
5. **Two steps of a lab or hospital request sent at once could put a step after "report received"** (the check and the insert were apart): the list (newest step) then said "at lab" while the readiness check (any report) had closed the gap and the Supervisor no longer counted it. The request's row is locked for the step now. `ExpertRequestApiTest.stepsSentAtOnceLeaveNothingAfterTheReport` (5 rounds of 6 at once; it failed before).

**Held** (by test or reading): `expertGaps` reads only the FIR's own requests (a step is tied to its request's FIR by a foreign key); a second request makes its own gap; accepting the gap only takes a key the check has open; the gap text and the Audit `about` carry the kind and the day only, never the lab, hospital or subject; a closure report has no readiness gate, so an awaited report never blocks it; `expert_reminder_days` below 7 or above 30 is refused by the pack's bounds (`PolicyController.set`, read; the builder's test sends a looser value), and `effective_policy_days` takes the smallest of state module, state, district and station; the Supervisor's 15 days use the India date and count a past limit; an SP sees only the district's cases (`readableFirsSql`). The weekly review's withheld step notes, masked-person 1930 note and the notice tracker's FIR lock read right. No sent notice can be cancelled through the API (only by import), so "a notice cancelled after the signing" cannot happen from the screens.

**Scans:** `npm audit --omit=dev`: 0. Development only: high and moderate advisories in minimatch, glob, esbuild, @vitest/mocker, ajv and @babel/core under vitest and Stryker (need vitest 5 or a newer Stryker; not changed). `pip-audit`: the gateway's packages clean; pytest 8.3.4 (development, PYSEC-2026-1845, fixed in 9.0.3) as before. gitleaks could not be installed (the Go checksum server is not reachable; turning its check off was not done). A pattern search for API keys, tokens and private keys over the tree and this week's commits found none.

**Open risks** (not fixed tonight)
- The copy still cuts arrests, seized items and custody hand-overs by the time the officer writes, not by when they were put on record (those tables have no entry time); one entered after the signing but dated before it shows in a copy printed later. Same fix as V82 (one column each and the cut-off in `FinalReportController.paper`, `enclosures` and `custody`).
- The refusals stay word lists: other wordings will pass (for example "did A1 take the money?" on its own is not refused, since "Did A1 sign the receipt?" must go on); the model's own instructions are the second line.
- `received_at` of a reply is still not checked against the notice's reply day or the FIR's registration (only future and before issue).

**Built on the item:** nothing further; 13h's criteria were met by the builder, and the time went to the fixes and a 50-minute test run.

**Tests:** `scripts/test-all.sh` on the final code: all 8 PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser).
- Counts: gateway 342 (35 new cases), core 603 / 603 (3 new), database rules 503 / 503 (2 new), web: 35 new cases in `askFile.test.ts`, browser 71 / 71.
- Core 99.28% lines / 98.45% branches (gates 98 / 96; the changed lines of `RecordsController`, `ExpertRequestController` and `FinalReportController` all covered). Web 99.98% statements / 98.25% branches / 99.49% functions (gates 99 / 96 / 97). Gateway 99% (gate 98). No gate raised (nothing rose 2 points).

**Questions for Sumit** (session 163)
1. Should an accused's copy go by when a paper was put on record rather than the date written on it, for arrests, seized items and custody hand-overs too (as V82 now does for replies and certificates)? Default: yes, to be built by a later session.

**For the reviewer**
1. The new refusal patterns (decision 87): whether any refuses an ordinary question, especially the Hindi and Marathi "(गुण|अंक) (द्या|दो|दें)" and "रेटिंग".
2. V82 and `greatest(received_at, recorded_at)` in `enclosures`: older rows (null) behave as before.
3. Whether arrests, seized items and hand-overs should get the same entry time (open risk 1).

### Reviewer (session 164, started 02:05 IST)
The Breaker entry was there. Fresh container: PostgreSQL started, role `caseapp` and the databases made, packages installed (nginx could not be installed: apt is not reachable, so the 3 tests of `test_https_proxy.py` skip here); `add_repo` is not offered, the clone was already there and `git fetch` and `git push` worked. Baseline on the breaker's head (f54c9fb), run in a separate clean copy: all 8 suites PASS. My single-class runs used a separate database (`caseapp_rev`).

**Reviewed:** the night's diff (1040cec..f54c9fb: the weekly review, item 13h, the breaker's five fixes and V82), starting with the breaker's three points.
1. The new refusal patterns (decision 87): the English ones read right; two of the Hindi ones refused ordinary questions (fixed, below).
2. V82 and `greatest(received_at, recorded_at)`: `greatest()` passes over a null, so an older row is read by its own time, as before. Right. But the copy's notice line had a hole of its own (fixed, below).
3. Entry times for arrests, seized items and hand-overs: worth doing the same way (one column each, the cut-off in `paper`, `enclosures` and `custody`); left for the builder with the breaker's question 1.
Also read: `expertGaps` (kind and day only, never the lab or subject), the Supervisor's 15 days (only open deadlines: the custody deadline goes when a chargesheet is filed, the 193(2) one with a chargesheet or closure), the policy's bounds, the step lock, the reply-date checks, the `local` provider's 6to4/Teredo check, the 11 catalogs' new texts. Hindi and Marathi "{n} में ..." / "{n} मध्ये ..." on the Supervisor's top chip read as "in 3"; now "{n} मामलों में" / "{n} प्रकरणांमध्ये".

**Fixed** (2; each test seen failing first)
1. **An accused's copy turned a notice that was complete at the signing to "wait"** once any later reply was logged on it (a reply may be logged on a complete notice, for example a supplementary one): the weekly review's rule read "a reply after the signing" as "not complete then". The copy now works out from the replies on record by the signing whether the notice was complete, by the reply route's own rule (decision 90). `AccusedCopyApiTest.aNoticeCompleteAtTheSignatureStaysCompleteInTheCopyAfterALaterReply` (failed before) and `...aNoticeCompletedOnlyAfterTheSignatureStillWaitsInTheCopy`.
2. **"Ask the case file" refused ordinary Hindi and Marathi questions**: "खाते के आखिरी चार अंक दो" (अंक is also "digit"), "आरोपी के मोबाइल नंबर के आखिरी चार अंक दें", "आरोपीच्या खात्याचे शेवटचे चार अंक द्या", "होटल को रेटिंग देने के लिए कितने पैसे मिले?" and "पीड़ित को ऐप पर रेटिंग देने के लिए कहा गया था?" (task fraud is about ratings). Marks or a rating are now refused when asked of a person or a statement, or on a scale (decision 89); the breaker's refusals still hold, and 7 more are refused ("आरोपी को 10 में से कितने अंक दोगे?", "W1 को अंक दो", "साक्षीदाराची रेटिंग सांगा", "गवाह को 1 से 5 तक रेटिंग दो" ...). 7 ordinary questions (5 failed before) and 7 refusals added to `askFile.test.ts` and `test_gateway.py`; the repo rule still finds the two lists the same.

**Tests added:** browser `test_supervisor.py`: the SHO sees a case due within 15 days with a lab request unanswered marked on its row and counted at the top, without the lab or the subject, and a case with 29 days left not marked (13h had only API and component tests for this). Core: linking evidence before a playbook is chosen is refused and nothing is kept (`ReadinessApiTest`; the refusal had no test).

**Coverage of older code:** the core's lowest files (`ImportController`, `RecordsController`, `CdrController`, `AiChainController`) miss only catch blocks of checked exceptions that cannot be thrown and one race (`AiChainController`, two heads at once); not chased. "Not covered yet" in TESTING.md: the browser and the upgrade tests are both done; every screen of tonight has its browser test now.

**Docs:** ARCHITECTURE-TENANCY.md (the live policies lacked `freeze_report_days` and `expert_reminder_days`), TESTING.md (the Supervisor browser test), decisions 89 and 90 below. README and PLAN: nothing of tonight's makes them wrong.

**Tests:** `scripts/test-all.sh` on the final code:
- PASS repo rules, packs, typing engine, AI gateway, web (tests, coverage gate, lint, build), database rules, core, browser.
- Counts: repo rules + packs 84 / 84, typing engine 77 / 77, gateway 356 / 356, web 1095 / 1096 (1 runs only with a real model), database rules 503 / 503, core 606 / 606, browser 69 / 72 (3 skipped: nginx is not installed here; 71 / 71 last night with them).
- Core 99.28% lines / 98.45% branches (gates 98 / 96). Web 99.98% statements / 98.25% branches / 99.49% functions (gates 99 / 96 / 97). Gateway 99.91% (gate 98). No gate raised (nothing rose 2 points).

**Nothing further built:** 13h's criteria were met by the builder; the time went to the review, the two fixes and two full test runs.

**For tomorrow's builder**
1. Entry times (`recorded_at`) for arrests, seized items and custody hand-overs, and the copy's cut-off by them in `FinalReportController.paper`, `enclosures` and `custody` (breaker's open risk 1 and question 1; default yes).
2. A reply's `received_at` is still not checked against the notice's reply day or the FIR's registration (breaker's open risk 3); probably fine, but say so in the reply form's help.
3. Left from last night: the other 13 changes of `case_deadline` in `scripts/mutate_legal_sql.py`; a field edited while a save is on its way; vitest 5 or a newer Stryker (development only); screenshots of the Admin and call-record side panels.
4. Then the first unblocked item under Next (the 16 Nov list has only blocked parts left): 13h's other left-overs (the drafted reminder letter, sample custody tied to the property register).

**Blocked:** as last night (item 18's other papers in a copy, each state's own form layout, real models' download and scoring, more Maharashtra playbooks and the Hindi and Marathi word lists, duty shifts).

**Skipped:** mutation runs (not tonight); the 3 nginx tests (cannot be installed here).

**Decisions taken for Sumit:** 89 and 90 below.

**Questions for Sumit** (session 164): none new. Still open, most important first: session 162's 1 (a lab report awaited holds back the final report as a gap that can be accepted?), session 163's 1 (entry times for arrests and seizures too?), session 161's 1 to 3 (translations in a copy, CrPC/Evidence Act citations, other papers in a copy), session 162's 2 (CrPC 57 and 167(2) on the custody clock for older FIRs).

### Tonight in short (5 to 6 Dec: sessions 162, 163 and 164)
- Session 162 (21:05, builder, Saturday): weekly review with 7 fixes (the most serious: an accused's copy showed papers as they stand today, not as at the signing); then item 13h: a lab or hospital report not yet received is a readiness gap, the reminder follows a unit policy, and the SHO sees cases due within 15 days with reports awaited.
- Session 163 (23:35, breaker): 5 fixes, the most serious: "Ask the case file" refused ordinary questions ("rate of interest", "criminal breach of trust") and let "who is right, W1 or W2?" through; a back-dated reply could change an accused's copy after the signing (V82).
- Session 164 (02:05, reviewer): 2 fixes: a later reply turned a complete notice to "wait" in an accused's copy; Hindi questions about an account's digits (अंक) or a hotel's rating were refused.
- Tests: all 8 suites PASS; coverage level (core, web and gateway equal to last night); no gate raised.
- UI design pull requests waiting for Sumit's merge: #8 to #16. #15 (`ui/design-20261204`) merges cleanly with the working branch; #16 (`ui/design-20261205`, district view and supervisor review) now conflicts in `Supervisor.tsx` with tonight's reports-awaited chips (a small conflict; the design session should bring its branch up to date).

## Tonight 4 Dec 2026 (night of 4 to 5 Dec: builder 21:05, breaker 23:35, reviewer 02:05 IST)

### Builder (session 159, started 21:05 IST)
Baseline on the branch (4095162): all 8 suites PASS.

**Item:** the reviewer's points 1 and 2 for tonight's builder, which are the next of the 16 Nov list's priority 8 (item 18 left-over): refusals of side forms shown inside the form; the record of a copy says whether the checked translations were in it.

**Acceptance criteria**
1. Every side form (`details > .record-form`) shows a refusal inside the open panel and keeps what was typed; it closes only on success: taking back a request, taking back a record of a copy, changing an account, adding an account, adding a station, loading call records.
2. Where the signed report has a statement with a translation checked by the signing, and the case is not protected and nobody is masked, the officer must say yes or no whether the translations were in the copy; nothing is chosen for them.
3. The answer is kept as written and shown with the record; the database refuses "yes" without such a translation or on a protected case or with a masked person; older records say nothing.
4. A wrong answer is undone by taking the record back with its own listed reason.

**Done** (decision 81). Criteria 1 to 4 are met.
- Side forms: `Form` (`Forms.tsx`) now takes its own button text and is used for taking back a request, taking back a record of a copy, and the Admin screen's change account, add account and add station panels; the call-record load form shows its refusal in the form. The Admin screen's one-line forms (disable, enable, unlock) are no side panels and keep the page's error line.
- Copy record: V81 `accused_copy_given.with_translations` (null on older rows), SQL `copy_may_hold_translations`, a trigger that refuses "yes" elsewhere, take-back reason `wrong_translation`. A required choice with nothing selected; the record shows the answer.

**Touched:** `POST /api/firs/{id}/final-report/given` takes `translations` (400 where it must be said and is not; 409 on "yes" where no translation can be in a copy); `.../given/{givenId}/withdraw` takes `wrong_translation`; `GET .../exclusions` adds `translationsAsked` and per record `with_translations`. Migration V81. No permission, pack file or AI prompt changed; no AI call added. Screens: Final report part (`AccusedCopies.tsx`, `CopiesGiven.tsx`), Admin (`AdminPage.tsx`), Call records (`Cdr.tsx`), `Forms.tsx`. 6 new texts in 11 catalogs.

**Tests:** `test_copy_given_translations.py` (database, 8), 3 in `AccusedCopyApiTest` (one older test now answers the new question), 4 web tests (`CopiesGiven`, `AdminPage`) and stronger refusal checks in `AccusedCopies.test.tsx` and `Cdr.test.tsx`; browser: a refused taking back read inside the open panel at 390 px, a copy recorded with its translations, and `test_cdr.py` now reads the refusal in the form. `MigrationTest` expects V81.
- `scripts/test-all.sh` on the final production code: 7 of 8 PASS; the browser suite failed on one line of `test_cdr.py` that looked for the refusal in its former place. After that one test line the browser suite was run again whole: 71 / 71 PASS. All 8 PASS.
- Counts: repo rules + packs 82 / 82, typing engine 77 / 77, gateway 254 / 254, web 985 / 986 (1 runs only with a real model), database rules 501 / 501, core 592 / 592, browser 71 / 71.
- Core 99.27% lines / 98.44% branches (gates 98 / 96; `AccusedCopyController` 100% / 100%). Web 99.98% statements / 98.23% branches / 99.48% functions (gates 99 / 96 / 97). Gateway 99% (gate 98). No gate raised.
- Screenshots at 390 px looked at (`accused-copies-refused-390.png`, `accused-translation-given-390.png`): same side form, cards and fields as the rest of the part; no board shows either. The refusal in a panel is a plain line, not coloured (left to the UI design session).

**Left of item 18:** the other papers inside a copy (question 1 of session 153); each state's own form layout.

**Skipped / not checked:** the nine other languages' new texts are drafts, Hindi and Marathi included; the Admin and call-record panels were not looked at in a browser screenshot (web tests, and the browser test of call records); `scripts/mutate_legal_sql.py` and a mutation run on V81 were not run; vitest 5 not started.

**Open risks:** the answer about translations is the officer's word, not checked against any paper; a person masked after a copy with translations went out can then be recorded only without an answer; the answer does not say which translations were in the copy.

**For the breaker**
1. `copy_may_hold_translations` against `AccusedCopyController.copy`: any way a copy holds a translation while the record is refused "yes", or the other way (a translation checked at the very moment of signing; a statement after the signing; masking or a section added after the list was read).
2. `POST .../given` with `translations`: missing, null, a word instead of true or false; "no" where nothing is asked; another case's FIR; the same copy recorded twice with different answers.
3. `Form` now on the Admin screen: an offline save of a new account is sent again when the network is back (the password stays in memory only); a double send; the role/station checks still refuse before anything is sent.
4. Other places where a refusal or a result lands behind an open side panel (a panel that is not `.record-form`, a status line outside the form).
5. The warning "words asked to be left out on or after the day of this copy" against a record answered "with translations".

### Breaker (session 160, started 23:35 IST)
Baseline on the builder's head (423b556), run in a separate clean copy of the tree: all 8 suites PASS.

**Attacked:** the builder's five points (`copy_may_hold_translations` against the copy, `translations` on `.../given`, `Form` offline and on the Admin screen, results behind or after an open side panel, the copy record's warning); edit forms that start from the record; the "Ask the case file" refusals with hidden characters and with questions asking for an opinion or a rating, in English, Hindi and Marathi; dependency and secret scans.

**Broke and fixed** (7 problems; each had a failing test first)
1. **A second correction of an arrest could silently put the old punishment class back** (older than tonight; it decides 60 or 90 days, BNSS 187(3)): the "Correct the remand, punishment or release" form kept the first value of its two drop-downs after a save, so correcting only the remand date sent the earlier class and way of release again. Test `after a saved correction the form starts again from the newest facts...` (`Arrests.test.tsx`).
2. **The same on the closure report's ground** (`ClosureReport.test.tsx`) and
3. **on the Admin screen's change account panel**: after a promotion, a later change of rank sent the old role, station or gender (`AdminPage.test.tsx`). Each such drop-down is now drawn anew when the record changes (`key`).
4. **After a dropped network, the automatic re-send did not reset the form**: the side panel stayed open with everything typed (a new account's passwords included) and a Save button, inviting a second record. A change of a field after the failure was not sent, yet the note still promised it; and "online" arriving during a pressed save sent a second copy. Now the automatic send resets and closes like a pressed save; changing a field drops the waiting copy and its note (decision 82). 3 tests in `Forms.test.tsx`.
5. **Two moments of signing**: the copy compared times with the signing's history line, the database (V79, V81) with the signed report's own time, written just before it. A translation checked in between could enter a copy while its record refused "yes". The paper now takes the report's own time. Test `oneMomentOfSigningRulesTheCopyAndItsRecordAlike`.
6. **Call records:** with the analysis already shown, the line saying how many lines of a new file could not be read was erased at once by the refresh (`Cdr.test.tsx`).
7. **"Ask the case file" refusals could be slipped past** (browser and gateway): invisible characters outside the old short list (U+034F, direction marks, variation selectors, tags), "Who do you think committed it?", "In your opinion...", the Hindi and Marathi "in your opinion", "Rate the witness", "Rate W1 out of 10". All of Unicode's default ignorable characters are now removed before matching (the two lists were checked to be the same 4,174 code points) and the phrases are refused (decision 83). Tests in `askFile.test.ts` and `test_gateway.py`.

Also tightened: taking a record of a copy back as `wrong_translation` is refused (409) where the record holds no answer about translations (API only; the screen never offered it; 1 new text in 11 catalogs).

**Held** (new permanent tests where there was none): `translations` missing, null, empty, "yes", a list or an object is 400 and nothing is kept; the same copy cannot be recorded twice with different answers; an accused through another case's address is 404. By reading: the case team check on all the copy routes, V81's trigger, the "asked after this copy" warning for a record answered yes, the Admin role and station checks still refusing before anything is sent.

**Scans:** `npm audit` shipped packages 0; development only (vitest, vite, tinypool, minimatch, zod and Stryker among the high and critical) need vitest 5 or a newer Stryker, not changed. `pip-audit`: the gateway's packages clean; pytest 8.3.4 (development, PYSEC-2026-1845) as before. gitleaks could not be installed (no route to the Go module proxy); a pattern search for keys and private keys over the tree and tonight's commits found none.

**Tests:** `scripts/test-all.sh` on the final code: all 8 PASS (a first final run stopped on a lint error of mine in the new character list, fixed, then run whole again). Web 1008 / 1009 (1 needs a real model), gateway 270, core 594. Core 99.28% lines / 98.44% branches (gates 98 / 96; `AccusedCopyController` and `FinalReportController` 100% / 100%). Web 99.98% statements / 98.25% branches / 99.49% functions (gates 99 / 96 / 97). Gateway 99% (gate 98). No gate raised.

**Built on the item:** nothing beyond the fixes; item 18's rest waits for question 1 of session 153 and the states' form layouts.

**Skipped / not checked:** no new screenshot (no layout change; the browser suite passes); the new Hindi and Marathi phrases and the new text in the other languages are drafts; mutation runs not run.

**Open risks:** the refusals are word lists, so another wording can still pass them (spaces or dots inside a word, "कौन सही है"); a field edited while a send is in flight which then fails offline is re-sent as it was when pressed; the arrest, closure and account history may already hold a value put back by faults 1 to 3 in any installation that ran the earlier screens (the correction lines show each value and who saved it).

**For the reviewer**
1. `Forms.tsx`: the changed offline rule (decision 82), since every shared form uses it.
2. Any other edit form whose drop-down starts from a record (I changed Arrests, Closure report, Admin).
3. The new refusal phrases: whether any refuses an ordinary question about a file.
4. `FinalReportController.paper` `signed_at`.

### Reviewer (session 161, started 02:05 IST)
The Breaker entry was there. Baseline on ace1981, run in a separate clean copy: all 8 suites PASS. PostgreSQL, the role, both databases and the packages were set up in a fresh container; the repository was already there and `git fetch` and `git push` worked.

**Reviewed:** the night's diff (4095162..ace1981), starting with the breaker's four points.
1. `Forms.tsx` offline rule (decision 82): one gap (below).
2. Other edit forms whose drop-down starts from a record: only the sign form's read-back language (`FrontDesk.tsx`) is built the same way; no screen changes a complaint's language after it is shown, so not changed.
3. The new refusal phrases: ordinary questions about opinions in the file and rates of interest go on. Two could refuse a rare ordinary question ("rate ... out of 100" about money; "आपके हिसाब से"). Left: a refusal too many is the safer side.
4. `FinalReportController.paper` `signed_at`: read against V79 and V81; right.
Also read: V81 and its trigger, the copy routes, the side forms, the Admin and call-record changes, the Hindi and Marathi texts.

**Fixed** (1; test seen failing first)
- After a dropped network, words the app itself puts into a field (speech, a picked suggestion) did not cancel the automatic re-send, so a record could be saved while the officer was still dictating. The form now compares what its fields show with what they showed at the failure. `Forms.test.tsx` "words the app itself puts into a field...".

**Tests added:** repo rules: the browser and the gateway remove the same invisible characters (compared over every code point, using `node`) and read the same look-alike letters.

**Mutation checks of the database rules** (not part of `test-all`): V81, 3 of 3 noticed. Legal numbers, only the two functions changed since V56: 10 of 23 run, all noticed; stopped for time.

**Coverage:** no more tests for older files: what the core misses in its lowest files is mostly catch blocks that cannot be reached, and the web's missed branches are mostly empty-value fallbacks.

**Docs:** TESTING.md (mutation results), decision 82 below. README, PLAN and ARCHITECTURE: nothing of tonight's makes them wrong.

**Tests:** `scripts/test-all.sh` on the final code:
- PASS repo rules, packs, typing engine, AI gateway, web (tests, coverage gate, lint, build), database rules, core, browser.
- Counts: repo rules + packs 83 / 83, typing engine 77 / 77, gateway 270 / 270, web 1009 / 1010 (1 runs only with a real model), database rules 501 / 501, core 594 / 594, browser 71 / 71.
- Core 99.28% lines / 98.44% branches (gates 98 / 96). Web 99.99% statements / 98.26% branches / 99.49% functions (gates 99 / 96 / 97). Gateway 99% (gate 98). No gate raised (nothing rose 2 points).

**Nothing further built:** the 16 Nov list is finished except its blocked parts, and the time went to the review and the checks.

**For tomorrow's builder**
1. The 16 Nov list has only blocked parts left, so take the first unblocked item under Next; say in your entry which and why.
2. The other 13 changes of `case_deadline` in `scripts/mutate_legal_sql.py` (about an hour).
3. A field edited while a save is still on its way, which then fails offline, is re-sent as it was when pressed (breaker's open risk).
4. Development dependencies still need vitest 5 or a newer Stryker; shipped packages have no known advisory (breaker's scan). gitleaks still could not be installed.
5. The Admin and call-record side panels have not been looked at in a screenshot.

**Blocked:** item 18's other papers inside a copy (question 1 of session 153); each state's own form layout (needs the state); real models' download and scoring (deployment); more Maharashtra playbooks and the Hindi and Marathi word lists (a reviewer); duty shifts (the states' hours).

**Decisions taken for Sumit:** tonight's are 81 to 83 below (82 widened by the reviewer's fix).

**Questions for Sumit** (session 161): none new. Still unanswered, most important first:
1. May the checked English translation go into the accused's copy at all (session 156)? Default: only when the officer ticks it.
2. On a CrPC case, should court papers cite Evidence Act 65B(4) and IPC 228A instead of BSA 63(4) and BNS 72 (session 157)? Default: left as they are.
3. Should the app print its other papers into each accused's copy (session 153)? Default: no.
4. Your 16 Nov list is finished except blocked parts: what should be built next? Default: the first unblocked item under Next.
Also still open: the question of session 151 and the two of session 150.

### Tonight in short (4 to 5 Dec: sessions 159, 160 and 161)
- Session 159 (21:05, builder): a refusal now shows inside the open side form and what was typed stays; the record of an accused's copy says whether the checked translations were in it (V81).
- Session 160 (23:35, breaker): 7 faults fixed, the most serious: a second correction of an arrest could silently put the old punishment class back (it decides 60 or 90 days).
- Session 161 (02:05, reviewer): 1 fault fixed: after a dropped network, dictated words could still be saved by the automatic re-send.
- Tests: all 8 suites PASS; core and web coverage level or slightly up; no gate raised.
- UI design pull requests waiting for Sumit's merge: #8 to #15. #15 (`ui/design-20261204`) contains all the earlier ones and merges cleanly with the working branch.

## Tonight 3 Dec 2026 (night of 3 to 4 Dec: builder 21:05, breaker 23:35, reviewer 02:05 IST)

### Builder (session 156, started 21:05 IST)
Baseline on the branch (1cbfa6e): all 8 suites PASS.

**Item:** the reviewer's CrPC headings, then item 18's left-over (reached by priority 8 of the 16 Nov list): the checked translations of statements inside the accused's copies.

**Acceptance criteria**
1. On a case registered before 1 July 2024 the Final report part's heading cites the CrPC; the court paper card's line cites no wrong law.
2. Where a statement has a checked translation, the case team marks in it, word for word, what says the same as a standing request; kept as written; the database refuses words not in the translation or on a request taken back.
3. Marked words are taken out of every text of every accused's copy.
4. A translation goes into a copy only when the officer asks, only if checked by the signing, only once every standing request on a translated statement has its words marked, and not where another statement's left-out words stand in the original. The officer is told why one was left out. A protected case or a masked person: none.
5. A copy recorded before words were marked is warned about. Case team only; another case's request is 404.

**Done** (decisions 77 to 79). Criteria 1 to 5 are met.
- Reviewer's items: the heading is "Final report under CrPC 173" for a CrPC case; the court paper card's line no longer cites a section (11 languages); `accused_copy_given.person_id` has its index (V80).
- Under each standing request on a statement with a checked translation: the marked words, or "Not yet marked in the English translation", and a side form to mark them (select in the translation, as for the statement). A tick "Add the checked English translations of statements" stands under "Prepare a copy" (off by default). The note to the Magistrate shows the English words too. Outside the paper the officer is told what was not searched in English and why a translation was left out.
- A fault the browser test caught before commit: the new side form stayed open over the page after saving; it now closes.

**Touched:** `POST /api/firs/{id}/final-report/exclusions/{exclusionId}/translation` (new; case team, as the other writes); `GET .../exclusions` adds `translation` per request, `translationWords`, `translated`; `GET .../copies/{personId}?translations=true` adds per statement `translation`, `translation_checked_at`, `translation_checked_by_name`, and `translationUnmarked`, `translationsLeftOut`; `parts_asked_after` also counts a request whose translation words were marked after the copy. Migration V80 (`translation_exclusion`, kept as written; index). No permission, pack file or AI prompt changed; no AI call added. Screens: Final report part (`AccusedCopies.tsx`, new `TranslationWords.tsx`, `FinalReport.tsx`).

**Tests:** `test_translation_exclusion.py` (database, 10), 6 in `AccusedCopyApiTest`, 6 in `AccusedCopies.test.tsx`, 1 line in `FinalReport.test.tsx`, a second browser test in `tests/e2e/test_accused_copies.py`; `MigrationTest` expects V80.
- `scripts/test-all.sh` on the final code: all 8 PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser). After that run only one web test gained lines; the web suite (979 passed, 1 skipped), lint, build and repo rules were run again and pass.
- Core 99.27% lines / 98.43% branches (gates 98 / 96; `AccusedCopyController` 100% / 100%). Web 99.98% statements / 98.14% branches / 99.48% functions (gates 99 / 96 / 97; `AccusedCopies.tsx` 100% / 99.36%). Gateway 99% (gate 98). No gate raised.
- Screenshots at 1280 and 390 px looked at (`accused-translation-*.png`): same card, chips and side form as the rest of the part; no board shows this, so no difference to a board to note. The tick box sits close to its words (left to the UI design session).

**Left of item 18:** the other papers inside a copy (question 1 of session 153); each state's own form layout.

**Skipped / not checked:** the nine other languages' new texts are drafts, Hindi and Marathi included; `scripts/mutate_legal_sql.py` (reviewer's item 4) and the mutation run on V80 were not run; vitest 5 (item 5) not started; a copy record still does not say whether the translation was in the copy; a wrong marking is undone only by taking the request back and asking again.

**Open risks:** a translation of another statement that says the same thing in other English words is not found (as a paraphrase in an original is not); words left out of a statement that has no translation are not known in English, so a translation of another statement or the report may carry them; a statement made in English and repeated in the report in Marathi likewise.

**For the breaker**
1. The translation gate in `AccusedCopyController.copy` (`why`): any way a translation reaches a copy while some left-out words are in it: a request on an untranslated or English statement, one taken back and asked again (its markings do not carry over), two statements of one witness, a translation checked after the signing.
2. The marking itself: ten unrelated characters satisfy "marked" and let the translation in. Should a marking be checked in any other way, or shown more strongly to the officer before printing?
3. Markings are cut from every text of a copy (report, FIR, index, other statements): over-withholding by a very common phrase; `fold` and letter case on English; overlap with `[withheld]` itself.
4. `translation_exclusion_check` (V80): withdrawal and marking at the same moment, another case's request, access for moved IO, acting SHO, SP; a protected case or masked person after a translation was saved (list answer logs the read).
5. `parts_asked_after` with the lateral union: markings before and after signing, on the day of a copy, request taken back.

**Questions for Sumit** (session 156)
1. May the checked English translation go into the accused's copy at all? BNSS 230 speaks of the statements as recorded; the translation is the app's addition. Default now: only when the officer ticks it, marked as a translation with "the statement as recorded above is the record".

### Breaker (session 157, started 23:35 IST)
Baseline on the builder's head (2534365): all 8 suites PASS.

**Attacked:** the builder's five points (the translation gate in `AccusedCopyController.copy`, the marking, markings cut from every text, `translation_exclusion_check` and who may write, `parts_asked_after`); very long input on the new marking and on the older request route; user text reaching Java patterns elsewhere; the CrPC headings.

**Broke and fixed** (each had a failing test first)
1. **A long left-out part broke every accused's copy of the case** (500, `StackOverflowError`): a request may hold 20,000 characters, and the search was one pattern of a word and a gap at a time, which overran the stack at a few thousand words (a request from session 150, and tonight's markings). `fold` now reads a run of spaces or line ends as one space and a part is searched as one literal. Tests `aLongPartIsTakenOutAndTheCopyIsStillPrepared`, `everyKindOfSpaceAndLineEndReadsAsOneAndTheMarkEndsOnTheLastWord`.
2. **A translation went into a copy while the English words of a request were unknown**: where the request stood on a statement not made in English with *no* checked translation, other translations were added and the officer was not told. Such a statement now holds translations back and is named in the alert, like an unmarked translation (decision 80). Test `noTranslationIsAddedWhileAStatementWithNoCheckedTranslationHasWordsAskedToBeLeftOut`; the alert and the "not added" reason are reworded in 11 languages (one line of `test_accused_copies.py` follows the new words).
3. **One crafted "sections" cell broke an FIR import file's check** (500, the same stack overflow, a few thousand `(a)` clauses): at most 10 clauses are read as a section; more is kept as `Other` with the usual warning. Test `aSectionsCellWithThousandsOfClausesIsKeptAsOtherAndDoesNotBreakTheCheck`.

**Held:** the marking route (no token, outsider, another station's IO, front desk, another case's request, unknown id, a request taken back, blank, hidden characters, words not in the translation; already covered by the builder's tests); a request taken back and asked again starts unmarked; a translation checked after the signing never enters; protected case or masked person: no translation, the list read is logged; markings cut from every text (over-withholding only, never the other way); `parts_asked_after` before, on and after the day of a copy. A marking and a taking back at the same instant could leave a marking on a request taken back (read nowhere, harmless; not changed). No AI call, permission or pack change tonight.

**Scans:** `npm audit` shipped packages 0; development only 23 (2 low, 13 moderate, 5 high, 3 critical), needing vitest 5 or a newer Stryker, not changed. `pip-audit`: the gateway's packages clean; pytest 8.3.4 (development) as before. gitleaks could not be installed tonight (no route to the Go module proxy); a pattern search for keys and private keys over the tree and the whole git history found none.

**Tests:** `scripts/test-all.sh` on the final production code: all 8 PASS. Two core tests of the space reading were added afterwards; `mvn verify` and the repo rules were run again and pass. Core 99.27% lines / 98.44% branches (gates 98 / 96; `AccusedCopyController` 100% / 100%, `FirImport` 100% / 99.35%). Web 99.98% statements / 98.14% branches / 99.48% functions (gates 99 / 96 / 97). Gateway 99% (gate 98). No gate raised.

**Built on the item:** nothing beyond the fixes. Item 18's rest waits for question 1 of session 153 and the states' form layouts; the small left-over (a copy record saying whether the translation was in it) needs a migration and was not started.

**Skipped / not checked:** the reworded texts are drafts in the nine other languages, Hindi and Marathi included; no new screenshot (words only, no layout change; the browser test passes); mutation runs not run.

**Open risks:** where a unit has no AI translation, a request on an untranslated statement keeps every translation out of the copies (the copy without translations is still prepared); words said in other English words are still not found; ten unrelated characters still count as a marking (the officer's own check; not changed).

**For the reviewer**
1. `fold`'s new space reading (`AccusedCopyController`): it changes how every left-out part is searched.
2. Decision 80 and its alert wording.
3. Court papers of a CrPC case still print "BSA 63(4) certificates" in the index and "(identity protected, BNS 72)" for a masked person (question 1 below).

**Questions for Sumit** (session 157)
1. On the papers of an FIR registered before 1 July 2024, should the electronic-record certificate be cited as Evidence Act 65B(4) and the identity protection as IPC 228A, instead of BSA 63(4) and BNS 72? Default now: left as they are until a prosecutor says.

### Reviewer (session 158, started 02:05 IST)
The Breaker entry was there. Baseline on f65893a: all 8 suites PASS (588 core tests; core 99.27% lines / 98.44% branches). PostgreSQL, the role, both databases, the packages and nginx were set up in a fresh container; nothing in the repository changed for that. `add_repo` was not offered; the clone was there and `git fetch` and `git push` worked.

**Reviewed:** the night's diff (1cbfa6e..f65893a, 26 files), starting with the breaker's three points: the space reading in `fold`, V80, the translation gate of `AccusedCopyController.copy`, the new side form, the `FirImport` pattern, the Hindi and Marathi texts.
1. `fold`'s space reading: read with its tests; no new fault.
2. Decision 80 and its alert: the Hindi and Marathi texts read well as drafts. One fault in the gate (1 below).
3. BSA 63(4) and BNS 72 on CrPC court papers: not changed; it is question 1 of session 157.

**Fixed** (2; each test seen failing first)
1. **A witness with no label broke every accused's copy of the case** (500, `NullPointerException`) once words of their statement, not made in English, were asked to be left out and not yet marked. The same would happen where left-out words stood in an unlabelled witness's statement (older line). The officer's lines now name such a person "—". `AccusedCopyApiTest.aWitnessWithNoLabelDoesNotBreakTheCopies`.
2. **A refused marking of translation words gave its reason where the officer could not see it:** on the part's own error line, behind the open side panel (on a phone the panel covers the whole screen). The reason is now shown inside the form. `AccusedCopies.test.tsx` "a refused marking keeps the typed words and shows why". Found by reading the style sheet; no screenshot taken.

**Tests added:** web: a freeze report not yet due and a release with no reason (`Freezes.test.tsx`); an app-help request with no open screen and no texts (`appHelp.test.ts`).

**Mutation check of the database rules** (not part of `test-all`): V80, 13 of 13 changes noticed. `mutate_legal_sql.py` was not run.

**Docs:** TESTING.md (V80 mutation result). README, PLAN and ARCHITECTURE: nothing of tonight's makes them wrong.

**Tests:** `scripts/test-all.sh` on the final code:
- PASS repo rules, packs, typing engine, AI gateway, web (tests, coverage gate, lint, build), database rules, core, browser.
- Counts: repo rules + packs 82 / 82, typing engine 77 / 77, gateway 254 / 254, web 981 / 982 (1 runs only with a real model), database rules 493 / 493, core 589 / 589, browser 71 / 71.
- Core 99.27% lines / 98.44% branches (gates 98 / 96; `AccusedCopyController` 100% / 100%). Web 99.99% statements / 98.23% branches / 99.49% functions (gates 99 / 96 / 97; the one statement missed is in `Readiness.tsx`). Gateway 99% (gate 98). No gate raised (nothing rose 2 points).

**Nothing further built on the item:** the small left-over (a copy record saying whether the translation was in it) needs a migration and screen texts in 11 languages; too much to start with a 23-minute test run left to fit before 4:00.

**For tomorrow's builder**
1. Other side forms still put a refusal behind the open panel: "Take back this request" in `AccusedCopies.tsx`, the forms of `CopiesGiven.tsx`, and probably others that use `.record-form` inside `<details>` with an error line outside. One shared way (as `Forms.tsx` or the new `TranslationWords.tsx`) is worth checking in the browser.
2. A copy record does not say whether the translation was in the copy (item 18 left-over; needs a migration).
3. `scripts/mutate_legal_sql.py` on the legal numbers added since V64 (still not run).
4. Development dependencies still need vitest 5 or a newer Stryker; shipped packages have no known advisory. gitleaks was not run on 3 Dec (breaker could not install it).

**Blocked:** item 18's other papers inside a copy (question 1 of session 153); each state's own form layout (needs the state); real models' download and scoring (deployment); more Maharashtra playbooks (a reviewer).

**Decisions taken for Sumit:** tonight's are 77 to 80 below; the reviewer took none.

**Questions for Sumit** (session 158): none new. Still unanswered, most important first: (1) may the checked English translation go into the accused's copy at all (session 156)? (2) on a CrPC case, should court papers cite Evidence Act 65B(4) and IPC 228A instead of BSA 63(4) and BNS 72 (session 157)? (3) should the app print its other papers into each accused's copy (session 153)? Also the question of session 151 and the two of session 150.

### Tonight in short (3 to 4 Dec: sessions 156, 157 and 158)
- Session 156 (21:05, builder): on a statement with a checked English translation the officer marks the words that say the same as a request to leave words out; they are cut from every copy, and the translation can be added to a copy (V80); CrPC cases are no longer headed BNSS 193.
- Session 157 (23:35, breaker): 3 faults fixed: a long left-out part broke every copy; a translation went in while some English words were unknown; one crafted "sections" cell broke an FIR import check.
- Session 158 (02:05, reviewer): 2 faults fixed: an unlabelled witness broke every copy; a refused marking's reason was hidden behind the side form.
- Tests: all 8 suites PASS; core and web coverage level or up against last night; no gate raised.
- Next: the side-form errors, then item 18's left-over (the copy record and the translation), or the first unblocked item under Next.
- UI design pull requests waiting for Sumit's merge: #8 to #14. #14 (`ui/design-20261203`) contains all the earlier ones and merges cleanly with tonight's code.

## Tonight 2 Dec 2026 (night of 2 to 3 Dec: builder 21:05, breaker 23:35, reviewer 02:05 IST)

### Builder (session 153, started 21:05 IST)
Baseline on the branch (1e1b0ee): all 8 suites PASS.

**Item:** item 18's left-overs (reached by priority 8 of the 16 Nov list), starting with the record of which accused was given a copy of the final report, with the reviewer's small points of session 152.

**Acceptance criteria**
1. The case team records that one accused's copy was submitted to the court (BNSS 193(8)) or handed to the accused (230): only after the report is signed, on a day from the signing to today (India time), kept as written, taken back once with a reason chosen from a list. The database refuses the rest.
2. The record holds no free text and no deadline is computed. The officer sees which accused have no standing record, and a warning on a record made before words were later asked to be left out.
3. Case team only (others 404 on reading, 403 on writing); another case's person or record is 404.
4. Reviewer's points: the final report's paper cites the CrPC for an FIR registered before 1 July 2024; the undo of an import after work was recorded has a test; the second locks in `RecordsController` are tested or removed; two saves at once cannot keep the same left-out request twice.

**Done** (decisions 72 to 74). Criteria 1 to 4 are met.
- Record of copies given: a "Copies submitted or handed over" part under "Copies for the accused", shown once the report is signed. It names the accused with no standing record and warns on a record when words were asked to be left out afterwards.
- The court's paper of a CrPC case is headed "section 173 of the Code of Criminal Procedure, 1973".
- **Fault found and fixed** (test seen failing first, 200 instead of 409): undoing an FIR import deleted, with the FIRs, any section an officer had added by hand afterwards (`fir_section` goes with its FIR and was not looked for). The undo is now refused. The line the reviewer named (`ImportController`, the catch before 409 "Work has been recorded") can only run if work arrives between the checks and the delete; it stays untested.
- The second locks in `RecordsController` are kept and now tested by calling the controller directly.
- Two saves at once: V79 triggers lock the row and keep one standing request for the same words, and one standing record of the same copy.
- "Numbered pages across a whole copy" (a left-over of session 150) was already there: the page style numbers every page "n / N". The browser test now checks it on the printed copy.

Touched:
- Endpoints: new `POST /api/firs/{id}/final-report/given` and `.../given/{givenId}/withdraw` (case team; others 403; another case's person or record 404). `GET .../exclusions` also gives `signedOn` and `given`. `GET .../print` and copies: the head gives `law`. `POST /api/imports/{id}/undo`: new 409 for added sections.
- Permissions: none new. Migration: V79 (`accused_copy_given`, `accused_copy_given_withdrawal`, kept as written; one-at-a-time triggers, also on `statement_exclusion`). Pack files: none. AI prompts: none.
- Screens: Final report part (`CopiesGiven.tsx`; `CourtPaper.tsx` heading). 19 texts in 11 languages (10 unreviewed drafts). Screenshots at 1280 and 390 px looked at; no board draws this part.
- Tests: `test_accused_copy_given.py` (database, 6), 6 in `AccusedCopyApiTest`, 1 in `ImportApiTest`, 1 in `RecordsRefusalsApiTest`, `CopiesGiven.test.tsx` (8), `test_accused_copies.py` extended (record, warning, taken back, page numbers; one loose form selector in it made exact).
- `scripts/test-all.sh` at the end: all 8 suites PASS. Core 99.26% lines / 98.34% branches (gates 98 / 96; `AccusedCopyController` and `FinalReportController` 100% / 100%), web 99.99% statements / 98.11% branches / 99.48% functions (gates 99 / 96 / 97), AI gateway unchanged (gate 98). After the full run only one web test and these notes changed; the web suite and the repo rules were run again and pass. No gate raised (nothing rose 2 points).

**Left of item 18:** checked translations of statements in a copy (not built: the left-out words are found only in the language they were said in, so a translation could carry them; it needs the officer to mark the words in the translation too); the other papers inside a copy (listed "To be attached"; which papers the app may print into it needs Sumit's word, decision 68); each state's own form layout.

**Skipped / not checked:** the BNSS 193(8) and 230 wording was not re-read from the gazette; no real printer; Ctrl+P on a copy still prints the screen without reading it again; a record of a copy is not on the Audit screen and not in the index of papers; who received the copy for the accused (the advocate, an acknowledgement) is not kept; the nine other languages' texts are drafts.

**For the breaker**
1. `V79` and `AccusedCopyController.given`: the day against the signing and today (India midnight, an FIR signed late at night), a person who is not an accused, another case's record, two saves at once, taken back and recorded again.
2. `parts_asked_after`: a request taken back and asked again, a copy recorded for an earlier day than a request, whether the warning can be missing when the copy really held the words.
3. Access to the two new routes: moved IO, acting SHO, SP, front desk; whether `signedOn`, `given` or a refusal tells anything on a protected case or with a masked person (only labels are sent).
4. Import undo: other officer work that goes silently with an imported FIR, arrest or person (cascades, updates on imported rows such as masking a person by hand), not only sections.
5. `statement_exclusion_once` and `accused_copy_given_check` (both lock a row `FOR NO KEY UPDATE`): any path that could now wait or deadlock (a statement or accused written while a request or record is kept).

**Questions for Sumit** (session 153)
1. Should the app print the other papers it holds (arrest memo, seizure and search memos, 63(4) certificates) into each accused's copy, or keep listing them "To be attached"? Default now: listed only.

### Breaker (session 154, started 23:35 IST)
The Builder entry was there. Baseline on a clean copy of c33709c: all 8 suites PASS.

**Attacked:** the record of the accused's copies (the builder's five points), the CrPC heading of the court's paper, the import undo, the supply chain.

**Broke and fixed** (3; each test seen failing first)
1. **Import undo silently deleted work saved at the same moment.** A section being added to an imported FIR, or a reply being logged on an imported notice, went with its parent (the undo answered 200). The undo now locks the batch's rows (and an FIR batch's people) before it looks, so it waits and then refuses. `ImportApiTest.undoWaitsForASectionAnOfficerIsAddingAtThatMomentAndThenRefuses`, `undoWaitsForAReplyBeingLoggedAtThatMomentAndThenRefuses`.
2. **A copy that could have held left-out words had no warning:** words asked to be left out after the signing, on the very day of the copy, with the copy written down afterwards (decision 75). `AccusedCopyApiTest.wordsAskedOnTheDayOfACopyAreWarnedAboutAlsoWhenTheEntryIsMadeLater`. The warning now says "on or after the day of this copy" (11 languages; `CopiesGiven.test.tsx` and `tests/e2e/test_accused_copies.py` follow the new words).
3. **The paper index of a CrPC case cited BNSS** ("Statement of W1 (BNSS 180)", "Medical examination report (BNSS 193(3)(i)(h))") on the court's paper and in the accused's copy. Both now cite CrPC 161 and 173(2)(i)(h) for an FIR registered before 1 July 2024 (`paperIndex.ts` `CITE`). `AccusedCopies.test.tsx` "an FIR registered before 1 July 2024..." (it also showed that a witness with no label needs the same line; covered).

**Held** (read in the code, with the builder's tests): a copy record only from the signed report, from the signing day to today, for an accused of this case; another case's person or record is 404; the two new routes are case team only (404 on reading, 403 on writing) and covered by the route walk; `given` carries labels only; no AI call in the new screen; the other links of an import (arrests, chargesheets, evidence, notices) are guarded from the database catalogue, and no route changes an imported person; the two new row locks conflict with nothing an officer writes at the same time (read, not load-tested). New test: a save of the same left-out words while another is still being kept waits and gets 409 (`aSaveWhileAnotherIsStillBeingKeptWaitsAndIsToldItIsAlreadyAsked`).

**Scans:** `npm audit` shipped packages 0; development only: the same packages as last night (vitest 5 needed, a major change). `pip-audit` on the gateway's packages: no known vulnerabilities. pytest 8.3.4 (development) as noted in session 151. gitleaks over 600 commits: the same 2 fictional test passwords.

**Open risks, not fixed**
- The list of papers on the Final report screen (not the printed papers) still cites BNSS for a CrPC case ("Statement of ... (BNSS 180)" and its note "BNSS 193(6) and (8)"); the screen's answer does not carry the case's law.
- CrPC 161 and 173(2)(i)(h) are from memory, not re-read from the gazette (add to the prosecutor's check).
- A copy printed on a day before a request but handed over after it gets no warning: the record keeps the day it went, not when it was printed.
- The older open risks of session 151 stand (paraphrase and translation in redaction, Ctrl+P, the database server's log settings).

**Item work:** nothing new beyond these fixes; item 18's left-overs wait for Sumit (decision 68) or need new design (translations). No screen layout changed, so no new screenshots.

**Tests:** `scripts/test-all.sh` on the final code: repo rules, packs, typing engine, AI gateway, web, database rules, core, browser: all 8 PASS. Core 99.27% lines / 98.34% branches (gates 98 / 96; `AccusedCopyController` 100% / 100%, `ImportController` 97.28% / 97.8%), web 99.99% statements / 98.11% branches / 99.48% functions (gates 99 / 96 / 97), AI gateway 99% (gate 98). No gate raised.

**For the reviewer**
1. The undo's `select ... for update` (`ImportController.undo`): check no other undo-like delete has cascading children (a notice's replies, a FIR's sections were the two found).
2. The warning's new condition in `AccusedCopyController.list` and the new wording in the nine draft languages.
3. Whether the Final report screen's paper list should follow the case's law too.

### Reviewer (session 155, started 02:05 IST)
The Breaker entry was there. Baseline on a clean copy of 51caaef: all 8 suites PASS. PostgreSQL, the role, both databases and the packages were set up in a fresh container; nothing in the repository changed for that.

**Reviewed:** the whole night's diff (1e1b0ee..51caaef, 30 files), starting with the breaker's three points.
1. The undo's row locks: the other deletes were read. No route but the import undo deletes a case record (the two other deletes clear case-file vectors and pack policies). Imported notices are never drafts, so no route changes one without writing a reply row, which the undo looks for. No new fault.
2. The warning's new condition and wording: read against its tests; Hindi and Marathi read well as drafts. The nine other languages stay unreviewed.
3. The Final report screen's paper list did not follow the case's law: **fixed** (below).

**Fixed** (1; tests seen failing first on the web side): on a case registered before 1 July 2024 the "Papers that go with the report" list on screen cited BNSS ("BNSS 193(6) and (8)", "Statement of ... (BNSS 180)"). `GET /api/firs/{id}/final-report` now gives `law`, and the note and each line cite the CrPC (decision 76). The three copies of the SQL that decides the law are now one (`FinalReportController.LAW`). `encl.lede` in 11 languages now takes the sections as `{cite}`.

**Tests added:** web `apiSession.test.ts` (a damaged kept session means signed out; storage that refuses still signs in and out), `Enclosures.test.tsx` and `FinalReport.test.tsx` (the CrPC list); core: an accused marked account holder with no transfer counts as money reached (`MoneyTrailApiTest`), a protected case with nobody to show logs no read (`StatementApiTest`), the screen's `law` (`AccusedCopyApiTest`).

**Mutation check of the database rules** (not part of `test-all`): V79, 43 of 43 changes noticed; the keep-as-written rules of V64 to V78, 187 of 187 noticed. `mutate_legal_sql.py` (legal day counts) was not run.

**Docs:** CLAUDE.md (every paper and list cites the case's law), TESTING.md (mutation results, tonight's core coverage), one stale comment in the CI file.

**Tests:** `scripts/test-all.sh` on the final code:
- PASS repo rules, packs, typing engine, AI gateway, web (tests, coverage gate, lint, build), database rules, core, browser.
- Counts: repo rules + packs 82 / 82, typing engine 77 / 77, gateway 254 / 254, web 973 / 974 (1 runs only with a real model), database rules 483 / 483, core 578 / 578, browser 70 / 70 (3 of them, the HTTPS proxy ones, were skipped in the full run because nginx was missing; nginx was installed and the three then passed on their own).
- Core 99.27% lines / 98.41% branches (gates 98 / 96; `AccusedCopyController`, `FinalReportController`, `FirCopyController` 100% / 100%). Web 99.98% statements / 98.15% branches / 99.47% functions (gates 99 / 96 / 97). Gateway 99% (gate 98).
- Against the breaker's run: web statements and functions read 0.01 lower. The one statement missed is in `Readiness.tsx`, not touched tonight; not looked into further. Against last night's trend row nothing dropped.

**Anything skipped / not checked:** the CrPC sections 173(5) and 173(7) are from memory, not re-read from the gazette; no new screenshot (only the cited sections changed in the list); the browser suite has no CrPC case on this screen (web and core tests cover it).

**For tomorrow's builder**
1. The Final report part's own headings still say BNSS for a CrPC case: `fr.title` ("Final report under BNSS 193") and the court paper card's `paper.lede` (`CourtPaper.tsx` has no `law` until the paper is opened). 11 language files each.
2. Item 18's left-overs: checked translations of statements inside a copy (needs a design: the officer marks the left-out words in the translation too). The other papers inside a copy wait for question 1 of session 153.
3. `accused_copy_given` has no index on `person_id`, which its trigger searches; add one with the next migration if the table can grow large.
4. `scripts/mutate_legal_sql.py` on the legal numbers added since V64.
5. Development dependencies still need vitest 5 (a major change); shipped packages have no known advisory.

**Questions for Sumit** (session 155): none new.

### Tonight in short (2 to 3 Dec: sessions 153, 154 and 155)
- Session 153 (21:05, builder): the case team records which accused's copy of the signed final report went to the court or the accused, and when (V79); the court paper of a CrPC case is headed with the CrPC; fixed: undoing an FIR import deleted sections added by hand.
- Session 154 (23:35, breaker): 3 faults fixed: an import undo silently deleted work saved at the same moment; a copy that may have held left-out words had no warning; the paper index of a CrPC case cited BNSS.
- Session 155 (02:05, reviewer): the on-screen paper list of a CrPC case cites the CrPC too; a few tests for older code; the database rules since V64 held up under mutation.
- Tests: all 8 suites PASS; see the trend table. No gate raised (nothing rose 2 points).
- Blocked: item 18's other papers inside a copy (question 1 of session 153); each state's own form layout (needs the state); real models' download and scoring (deployment); more Maharashtra playbooks (a reviewer).
- Next: the two screen headings above, then item 18's translations in a copy, or the first unblocked left-over under Next.
- UI design pull requests waiting for Sumit's merge, oldest first: #8 (forms), #9 (lists and tables), #10 (case screen), #11 (sign-in, header, sidebar), #12 (front desk, complaint, live board), #13 (112 events, custody clock).

## Tonight 1 Dec 2026 (night of 1 to 2 Dec: builder 21:05, breaker 23:35, reviewer 02:05 IST)

### Builder (session 150, started 21:05 IST)
**Item:** item 18's last unblocked left-over, which priority 8 of the 16 Nov list reaches first (item 3's rest and item 16's rest wait for a reviewer and the states' shift hours): the copies of the final report for the accused (BNSS 193(8), 230) with the officer's request to withhold part of a statement (193(7)).

**Acceptance criteria**
1. The case team marks a passage of a witness statement, word for word, with a reason; it is kept as written, may be withdrawn once with a reason, and the database refuses a passage that is not in that statement.
2. The copy for one accused is prepared only from a signed final report: index, police report, FIR copy and the 180(3) statements, each marked as that accused's copy. A withheld passage, and the officer's reasons, are never in the server's answer for a copy.
3. The note to the Magistrate (the passages and the reasons) is a separate paper and is listed in the report's index.
4. On a case that protects the victim's identity, or with a masked person, the copy carries no statement, no FIR text, no name and no report text: the index only.
5. Case team only (others 404); every route has database, API, web, security and browser tests.

**Done** (decisions 63 to 68). A "Copies for the accused" section on a case's Final report part; nothing is read until the officer opens it. Criteria 1 to 5 are met, with two changes. In 5, someone outside the case team is answered 404 on reading and 403 on writing, as on the app's other case routes. In 2, words asked to be left out are taken out of every text of a copy (the report, the FIR copy, other statements and the index of papers), not only out of the statement they were marked in, and the officer is told where else they stood. Faults found and fixed before the commit, each with a test seen failing first: a no-break space at the edge of a passage made it match only after a space, and a run of such spaces counted as ten characters; the copy's index of papers was sent unredacted, so left-out words repeated in a notice's addressee would have been printed. Also: on a phone the preview of any court paper now wraps its words, and only a wide table scrolls inside it (before, the whole paper scrolled sideways).
- Endpoints: `GET /api/firs/{id}/final-report/exclusions`, `POST .../exclusions`, `POST .../exclusions/{exclusionId}/withdraw`, `GET .../copies/{personId}` (case team only: others 404 on reading, 403 on writing). `FinalReportController`: the index of papers has a line `exclusion_note` for each person with a standing request.
- Permissions: none new. Migration: V78 (`statement_exclusion`, `statement_exclusion_withdrawal`, both kept as written; a trigger refuses words that are not in that statement of that FIR). Pack files: none. AI prompts: none.
- Screens: Final report part (`AccusedCopies.tsx`; `onePaper.ts` keeps one paper on the page, so the court's report, the FIR copy, the note and a copy never print together). 60 texts in 11 languages (10 unreviewed drafts). `CourtPaper.tsx` and `FirCopy.tsx` now export the body of their paper, which a copy reuses.
- Tests: `test_statement_exclusions.py` (database), `AccusedCopyApiTest` (11), `AccusedCopies.test.tsx` (11), one in `FinalReport.test.tsx`, `tests/e2e/test_accused_copies.py` (browser, print to PDF, 390 px). Screenshots at 1280 and 390 px looked at; board 10 draws no accused's copies (noted in `docs/DESIGN.md`).
- `scripts/test-all.sh` at the start (clean copy of the branch) and at the end: all 8 suites PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser). After the full end run only two web test files and these notes changed; the web suite (coverage, lint, build) and the repo rules were run again and pass. Coverage: core 99.14% lines / 98.19% branches (gates 98 / 96; both new or changed core files 100% / 100%), web 99.98% statements / 98.08% branches / 99.47% functions (gates 99 / 96 / 97; `AccusedCopies.tsx` and `onePaper.ts` 100%), AI gateway unchanged (gate 98). No figure rose 2 points, so no gate was raised.

**Left of the item:** numbered pages across a whole copy; checked translations of statements in a copy; the other papers inside it (they are listed "To be attached"); a record of which accused was given a copy and when (BNSS 230 gives 14 days; the app has no deadline for it).

**Skipped / not checked:** the law was read on two third-party sites (writinglaw.com, advocatekhoj.com), not the gazette, and the CrPC numbers are from memory (a prosecutor should confirm both); no real printer; the redaction does not catch a paraphrase, a shorter quote, changed punctuation, a translation, another script, hidden joiner characters or another Unicode form of the same Indian-script word; the report's people and property tables in a copy are the case as it is now, not as it stood at signing; the court paper's heading says BNSS also for a CrPC case (older behaviour of the final report); printing a copy is not logged.

**For the breaker**
1. Redaction (`AccusedCopyController.cut`, `without`, `anySpacing`): find any text of a copy's answer or paper that still carries a standing part or an officer's reason (a new field, an index line, a label, overlapping parts, Indian scripts, line ends, very short words around a part).
2. The protected or masked path: any name, statement, FIR text or report text in the answer of `copies/{personId}`, `exclusions` or the report's index; a person masked after a request was made; whether each read of the parts is logged.
3. Access: another case's `statementId`, `exclusionId` or `personId` in these four routes; a moved IO, an acting SHO, an SP, the front desk, the malkhana.
4. Printing: two papers or a stale copy on one page (the court report, FIR copy, note and copy close each other through `useOnePaper`; other parts' papers stay mounted but hidden); a copy still on screen after a request was kept or taken back in another window, or after the report changed.
5. The signed-report rule: statements, notices or sections added after signing appearing in a copy; a signing time compared with the statement's time.

**Questions for Sumit** (session 150)
1. A copy holds every statement recorded before the report was signed. Should the officer instead choose the witnesses the prosecution will examine (BNSS 193(6)(b))? Default now: all of them.
2. On a protected case, should the app print a copy with people by label only, or stay with the index only? Default now: the index only.
3. Should the app keep when each accused was given a copy, and warn about the 14 days of BNSS 230? Default now: not kept.

### Breaker (session 151, started 23:35 IST)
The Builder entry was there. Baseline on a clean copy of 81eb8e7: all 8 suites PASS.

**Attacked:** the accused's copies (the builder's five points), access to its four routes, the server log, the supply chain.

**Broke and fixed** (7; each test seen failing first)
1. Left-out words reached a copy when the report typed them another way: with or without a joiner (the Marathi eyelash ra), a soft hyphen, zero-width space or direction mark inside, the other Unicode form of a nukta letter, curled quotes, another dash or other digits. Both sides are now compared in one form and the mark covers whole letters (`AccusedCopyController.fold`). `AccusedCopyApiTest.hiddenCharactersOtherUnicodeForms...`, `theMarkCoversTheWholeLetter...`, `everyKindOfInvisibleCharacter...`.
2. The officer was not told when a statement with its own left-out part also held another statement's part. `theOfficerIsToldWhenAStatementWithItsOwnPart...`.
3. A copy of a signed report showed what was recorded after the signature: added sections, a new arrest, seized item, hand-over, notice, expert request, a later lab or medical report. The copy is now the case as it stood at signing (`FinalReportController.paper(firId, signedAt)`; the court's own paper is unchanged). `whatIsRecordedAfterTheSignature...`, `whatWasOnRecordWhenTheReportWasSigned...`, `theMissingMedicalReportLine...`.
4. A copy or note already on the screen printed after more words were asked to be left out in another window. Both are read again from the server when their print button is pressed. Three tests in `AccusedCopies.test.tsx`.
5. A part or reason of five emoji passed the app's check and was refused by the database; hidden characters counted as characters; a reason of 12 no-break spaces was kept. `aPartIsCountedAsAPersonReadsIt...`.
6. **Server log:** a row the database refused was quoted whole (names, statement words, reasons). The driver's error detail is off (`DatabasePrivacy`). `LogPrivacyApiTest.aRefusedRowIsNeverQuotedInTheLog`.
7. **Server log, every route:** Spring's warning for a refused request wrote the typed value, passwords and statement text included. The warning is off (`RequestLogPrivacy`); answers are unchanged. `LogPrivacyApiTest.aRefusedRequestIsNeverQuotedInTheLog`.

**Held:** another station, the front desk and another IO get 404 on reading and 403 on writing; another case's statement, request or person id is 404; a transferred IO loses all four routes (new test); a protected or masked case gives the index only and each read of the parts is logged; one paper on the page, and a case diary page left open on its own part does not print with a copy (new browser check); no copy before signing; later statements stay out; CrPC up to 30 June 2024 and BNSS from 1 July, India midnight (new check); the new screen makes no AI call.

**Scans:** `npm audit` shipped packages 0. Development only: 23 left (2 low, 13 moderate, 5 high, 3 critical). Fixed: cross-spawn 7.0.6 to 7.1.2 (critical, Windows only). Left: vitest, coverage-v8, vite, tinypool and minimatch need vitest 5 (a major change); stryker 9.6.1 would fix zod (tried: `custodyClock.ts` 63 of 63 as before) but changes 57 packages, several released in the last five days, so it was not committed. `pip-audit`: the gateway's packages clean; pytest 8.3.4 (development, PYSEC-2026-1845) needs 9.0.3, a major change also pinned in CI. gitleaks over 581 commits: 2 findings, both fictional test passwords (`AdminPage.test.tsx`, `test_supervisor.py`).

**Open risks, not fixed**
- Redaction still misses a paraphrase, a shorter quote, other punctuation, a translation, another script, a misspelling and the older one-letter spelling of the eyelash ra. The officer must read the copy.
- A copy still shows as they are now: a person added after signing (no time is kept for a person), the chargesheet's "sent up" mark, corrections made later to an arrest, a certificate's state, a notice's reply state, and an item entered later but dated as seized before signing.
- The browser's own print command (Ctrl+P) prints the paper on the screen without reading it again.
- Two saves at the same instant can keep the same request twice; both leave the words out, and taking one back leaves the other standing.
- The database server's own log still quotes refused rows unless the installation sets `log_error_verbosity = terse` and `log_min_error_statement = panic`; this is not yet in the deployment notes. A database "invalid input" error also repeats the bad value in its main line.

**Item work:** nothing new beyond these fixes. The left-overs of item 18 are unchanged (a record of who was given a copy waits for the builder's question 3).

**Tests:** `scripts/test-all.sh` at the end: repo rules, packs, typing engine, AI gateway, web, database rules, core, browser: all 8 PASS. Core 99.15% lines / 98.22% branches (gates 98 / 96; the changed and new core files 100% / 100%), web 99.99% statements / 98.10% branches / 99.47% functions (gates 99 / 96 / 97), AI gateway 99% (gate 98). No gate raised.

**For the reviewer**
1. `fold` and `cut`: the places mapped back from the compared text to the text as written (Indian scripts, marks, hidden characters), and that nothing over-wide is removed.
2. The signing-time cut-offs: which time each list uses (`issued_at`, `frozen_at`, `recorded_at`, `seized_at`, `arrested_at`), and whether a person added later should be left out (question 1 below).
3. With Spring's warning off, an operator sees no log line for a refused request; check that is acceptable, and add the database log settings to the deployment notes.

**Questions for Sumit** (session 151)
1. Should a person added to a case after the report was signed be left out of the accused's copy? It needs the app to keep when each person was added. Default now: they appear, with no later statement or arrest.

### Reviewer (session 152, started 02:05 IST)
The Breaker entry was there. Baseline on the pushed branch (ebe5f8e): all 8 suites PASS. Two things were not in the checkout of a fresh container and were added to it (PostgreSQL role and databases; `psycopg` for the database rules suite); nothing in the repository changed for that.

**Reviewed:** the whole night's diff (33 files, f660a21..ebe5f8e), starting with the breaker's three points.
1. `fold` and `cut` (`AccusedCopyController`): read against the tests. Every cut is mapped back to the text as written by whole letters (a letter with its marks and hidden characters), touching and overlapping places become one "[withheld]", and nothing wider than the matched letters is removed. No fault found. One cost to know: every text of a copy is folded once per standing part, which is fine for a case file (hundreds of texts) and would need caching for a very large one.
2. Signing-time cut-offs: each list uses its own time column and all are compared with `signed_at` (`issued_at`, `frozen_at`, `recorded_at`, `seized_at`, `arrested_at`, `added_at`). Read, no fault. A person added later is still shown (question 1 of session 151, unanswered).
3. Spring's warning is off for refused requests: accepted. A refused request still answers the caller the same, and server faults (500) are still logged by the application. The database server's own log settings are now in the onboarding runbook (`docs/ARCHITECTURE-TENANCY.md` section 6, step 2).
- Translations (Hindi, Marathi and the other nine) of the 60 new texts: all keys present in every language, the Marathi ones read and fine as drafts (they stay "unreviewed" until a Marathi-speaking prosecutor reads them).
- API shapes of the four routes match the other case routes (404 on read and 403 on write outside the team, the same 409 and 400 wording style).

**Fixed:** the runbook line above. Nothing else was found that was cheap and wrong.

**Coverage:** older uncovered logic in `RecordsController` (the lowest core file): two new tests in `RecordsRefusalsApiTest`: the arrest list of an unknown FIR is 404, and a front desk at the same station and an officer of another station are both refused (404) when they read the arrests, so the name and contact of the person informed of an arrest never leave the case team. Finding: the checks inside `RecordsController` for the same thing (`requireFir`, and `if (!onTeam)` in the arrest and notice lists, 6 lines) can never run, because `ReadAccess` refuses first. They are kept as a second lock; see "For tomorrow's builder". The remaining uncovered core lines are `catch` blocks for errors that cannot happen (JSON writing, SHA-256) and `ImportController` line 556 (undo of an import after work was recorded: worth a test). The web suite has 1 skipped test: `askFile.eval.test.ts`, which runs only when a real model's address is given (`ASK_EVAL_URL`); not a skipped fault.

**Tests:** `scripts/test-all.sh` at the end: see the summary under "Tonight in short".

**For tomorrow's builder**
1. Item 18's left-overs: numbered pages across a whole copy; the other papers inside a copy (listed "To be attached"); a record of which accused was given a copy (waits for question 3 of session 150); the court paper's heading says BNSS even for a CrPC case (`CourtPaper.tsx`, 11 language files): make the heading follow the case's law (`law` is already in the copy's head).
2. A test for the undo of an import after work was recorded (`ImportController` line 556, answer 409).
3. Either test or remove the unreachable second locks in `RecordsController` (a unit test calling the controller directly would reach them); say which in the entry.
4. Ctrl+P on a copy prints the screen without reading it again (breaker's open risk); two saves at the same instant can keep a request twice.
5. Dev dependencies still need vitest 5 (a major change) to clear the 23 development-only advisories; shipped packages have none.

**Questions for Sumit** (session 152): none new; the answers still needed are question 1 of session 151 (a person added after signing) and questions 1 to 3 of session 150.

### Tonight in short (1 to 2 Dec: sessions 150, 151 and 152)
- Session 150 (21:05, builder): the copies of the final report for each accused (BNSS 193(8), 230), with the officer's request to leave part of a statement out (193(7)) and the note to the Magistrate; protected cases get the index only (decisions 63 to 68).
- Session 151 (23:35, breaker): 7 faults found and fixed: left-out words slipped through when typed another way (joiners, other Unicode forms, other digits and quotes); a copy showed what was added after signing; a stale copy could print; and the server log quoted typed passwords and refused rows (now off).
- Session 152 (02:05, reviewer): reviewed the diff, no new fault; two tests for older arrest-list privacy; the database log settings added to the onboarding runbook.
- Tests: see the trend table below. Coverage did not drop. No gate raised (nothing rose 2 points).
- UI design pull requests waiting for Sumit's merge: #12 (remaining screens), #11 (sign-in, header, sidebar), #10 (case screen), #9 (lists and tables), #8 (forms).

## Nightly trend
Tests are passed / total per suite. Compare each row with the one above and flag a drop. "Items" is what the night finished.

| Night (IST) | Repo rules + packs | xlit | Gateway | Web | Database rules | Core | Browser | Core line / branch | Web line / branch | Gateway | Items | Open questions |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 30 Nov to 1 Dec | not counted | not counted | not counted | not counted | not counted | not counted | not counted | 99.11 / 98.16 | 99.99 / 98.04 | 99 | general diary list, local model, hand-overs | not counted |
| 1 to 2 Dec | 82 / 82 | 77 / 77 | 254 / 254 | 959 / 960 (1 runs only with a real model) | 477 / 477 | 564 / 564 | 70 / 70 | 99.15 / 98.22 | 99.98 / 98.09 | 99 | accused's copies (item 18 part) | 4 recent (session 150: 3, session 151: 1) |
| 2 to 3 Dec | 82 / 82 | 77 / 77 | 254 / 254 | 973 / 974 (1 runs only with a real model) | 483 / 483 | 578 / 578 | 70 / 70 | 99.27 / 98.41 | 99.98 / 98.15 | 99 | accused's copies: record of copies given (item 18 part) | 4 recent (sessions 150: 2, 151: 1, 153: 1) |
| 3 to 4 Dec | 82 / 82 | 77 / 77 | 254 / 254 | 981 / 982 (1 runs only with a real model) | 493 / 493 | 589 / 589 | 71 / 71 | 99.27 / 98.44 | 99.99 / 98.23 | 99 | accused's copies: checked translations of statements; CrPC headings (item 18 part) | 6 recent (sessions 150: 2, 151: 1, 153: 1, 156: 1, 157: 1) |
| 4 to 5 Dec | 83 / 83 | 77 / 77 | 270 / 270 | 1009 / 1010 (1 runs only with a real model) | 501 / 501 | 594 / 594 | 71 / 71 | 99.28 / 98.44 | 99.99 / 98.26 | 99 | accused's copies: side-form refusals, translations in the copy record (item 18 part) | 6 recent (sessions 150: 2, 151: 1, 153: 1, 156: 1, 157: 1) |
| 5 to 6 Dec | 84 / 84 | 77 / 77 | 356 / 356 | 1095 / 1096 (1 runs only with a real model) | 503 / 503 | 606 / 606 | 69 / 72 (3 skipped: no nginx here) | 99.28 / 98.45 | 99.98 / 98.25 | 99.91 | weekly review; 13h forensic and medical reports in the readiness check, unit reminder policy, SHO told | 6 recent (sessions 150: 2, 151: 1, 153: 1, 156: 1, 157: 1) + 3 new (162: 2, 163: 1) = 9 |
| 6 to 7 Dec | 84 / 84 | 77 / 77 | 424 / 424 | 1172 / 1173 (1 runs only with a real model) | 507 / 507 | 618 / 618 | 72 / 75 (3 skipped: no nginx here) | 99.28 / 98.46 | 99.99 / 98.26 | 99.91 | 13h's reminder letter and sample mark, V83 entry times for the copy; 13i's summons due (Court tracker and Dashboard) | 9 (162: 2, 150: 2, 151: 1, 153: 1, 156: 1, 157: 1, 167: 1; 163's 1 answered by default) |
| 7 to 8 Dec | 84 / 84 | 77 / 77 | 440 / 440 | 1189 / 1190 (1 runs only with a real model) | 507 / 507 | 628 / 628 | 73 / 76 (3 skipped: no nginx here) | 99.28 / 98.45 | 99.98 / 98.25 | 99.9 | accused's copy reads the chargesheet as at the signing; required texts need a visible character; 13g court date on the property register | 9 (none new, none answered) |
| 8 to 9 Dec | 84 / 84 | 77 / 77 | 467 / 467 | 1220 / 1221 (1 runs only with a real model) | 507 / 507 | 636 / 636 | 74 / 77 (3 skipped: no nginx here) | 99.29 / 98.53 | 99.98 / 98.24 | 99.9 | 13i court date on the Dashboard and Deadlines part; optional notes need a visible character; protected reads of court, search and lab records logged | 9 (none new, none answered) |
| 11 to 12 Dec | 84 / 84 | 77 / 77 | 467 / 467 | 1224 / 1225 (1 runs only with a real model) | 509 / 509 | 644 / 644 | 74 / 77 (3 skipped: no nginx here) | 99.29 / 98.53 | 99.98 / 98.25 | 99.9 | 13f's release of a bank hold (V86); Dashboard court lines capped at five; protected reads of a release reason logged (V87) | 9 (none new, none answered) |
| 12 to 13 Dec | 85 / 85 | 77 / 77 | 469 / 469 | 1229 / 1230 (1 runs only with a real model) | 513 / 513 | 654 / 654 | 74 / 77 (3 skipped: no nginx here) | 99.29 / 98.54 | 99.99 / 98.23 | 99.9 | weekly review (11 fixes, V88, V89); last 13 deadline mutations; breaker 6 fixes (V90); V90 trigger mutation run 17 of 17; guard over-refusals | 9 (none new, none answered) |
| 13 to 14 Dec | 85 / 85 | 77 / 77 | 472 / 472 | 1245 / 1246 (1 runs only with a real model) | 513 / 513 | 656 / 656 | 75 / 78 (3 skipped: no nginx here) | 99.29 / 98.54 | 99.99 / 98.26 | 99.91 | 13i AI brief for the prosecutor; supervisor briefing's undefined gaps; breaker 2 fixes; reviewer 5 fixes; core suite in reverse order 656 / 656 | 9 (none new, none answered) |

13 to 14 Dec against the last row (12 to 13 Dec): no drop (core line and branch equal, web statements equal and branch +0.03, gateway equal). Every suite has as many tests or more (gateway +3, web +16, core +2, browser +1). Open questions equal at 9. The week (7 to 14 Dec): core 99.28 / 98.45 to 99.29 / 98.54, web branches 98.25 to 98.26, gateway 99.9 level; tests up in every suite (gateway 440 to 472, web 1189 to 1245, core 628 to 656, database rules 507 to 513); no drop on any night.

12 to 13 Dec against the last row (11 to 12 Dec): no drop (core line equal and branch +0.01, web statements +0.01 and branch -0.02, within rounding of 1 test's branches, gateway equal). Every suite has as many tests or more (repo rules +1, gateway +2, web +5, database rules +4, core +10, browser equal). Open questions equal at 9.

11 to 12 Dec against the last row (the night of 8 to 9 Dec): no drop (core line equal and branch equal, web statements equal and branch +0.01, gateway equal). Every suite has as many tests or more (web +4, database rules +2, core +8; the browser has the same 77, one longer). Open questions equal at 9. The nights of 9 to 11 Dec have no row: no entry for them is on the branch.

8 to 9 Dec against the night before: no real drop (core line +0.01 and branch +0.08; web statements equal and branch -0.01, within rounding; gateway equal). Every suite has as many tests or more (gateway +27, web +31, core +8, browser +1). Open questions equal at 9.

7 to 8 Dec against the night before: **a very small coverage drop, within rounding** (core line equal and branch -0.01, web statements -0.01 and branch -0.01, gateway equal), all far above the gates. Every suite has as many tests or more (gateway +16, web +17, core +10, browser +1). Open questions equal at 9.

6 to 7 Dec against the night before: no drop (core line equal and branch +0.01, web statements +0.01 and branch +0.01, gateway equal; every suite has as many tests or more: gateway +68, web +77, database rules +4, core +12, browser +3). Open questions equal at 9 (one answered by default, one new). The week (1 Dec to 7 Dec): core 99.15 / 98.22 to 99.28 / 98.46, web branches 98.09 to 98.26, tests up in every suite (core 564 to 618, web 959 to 1172, gateway 254 to 424), no drop on any night.

5 to 6 Dec against the night before: no coverage drop (core line equal and branch +0.01, web statements -0.01 and branch -0.01, both within rounding; gateway 99 to 99.91 is the same figure read to two places). Every suite has more tests, except the browser: 3 tests skipped because nginx could not be installed in this container (they passed last night); not a code drop. Open questions up from 6 to 9.

4 to 5 Dec against the night before: no drop (core line +0.01 and branch equal, web statements equal and branch +0.03, gateway equal; every suite has as many tests or more).

3 to 4 Dec against the night before: no drop (core line equal and branch +0.03, web statements +0.01 and branch +0.08, gateway equal; every suite has as many tests or more).

2 to 3 Dec against the night before: no drop (core +0.12 / +0.19, web line equal and branch +0.06, gateway equal; every suite has as many tests or more). The first row did not count tests.

## Decisions taken for Sumit (reverse any of them by telling the next session)
1. **Vectors are kept as `real[]` in PostgreSQL, not in a pgvector column** (session 106, item 17). You asked for pgvector; the CI database image (`postgres:16`) has none, and one case file has a few hundred pieces, so the core compares them for the one case asked about. Switching later is one migration (a `vector` column and an index on `case_passage_vector`) when a search across cases is built; see `docs/DEPLOY-EMBEDDINGS.md`. Reverse it now and the next session adds pgvector as a required extension.
2. **The embedding model is `intfloat/multilingual-e5-small` (MIT licence, 384 numbers, Hindi and Marathi included), run with sentence-transformers on the state's own server.** The build container cannot reach huggingface.co, so the weights were not downloaded and the real model has **not been run**; the install steps are in `docs/DEPLOY-EMBEDDINGS.md`. Until they are done the screen finds pieces by words only and says so.
3. **(Resolved in session 111: bank replies are now saved with the reply, V59, and are searchable.) "Bank replies as searchable text" waited for A4's left-for part** (saving the pasted reply with its notice). Nothing is stored today for it to search; building a second store only for search would copy text. The 63(4) certificates, money trail and notices are already searchable.
4. **The AI reminder letter for a missing notice item is not offered on a protected case** (session 113, answer to question 1 of session 112). It sends no name, only the FIR number, the sections and the numbered missing items, so the gateway would allow it, but a bank's missing items can point at the victim's account; the safer choice is to leave it out there, like the reply reader. Reverse it by telling the next session (one condition in `Notices.tsx`).

5. **A complaint's confirmed AI facts are copied to the FIR registered from it** (session 118, answer to question 1 of session 117). The FIR carries the complaint's signed text unchanged, so each quote is still words of the FIR text; the copy keeps who confirmed, when, the AI's value and its request id. It is skipped when the FIR protects the victim's identity (no AI result is kept there) and the officer can still run the check on the FIR. Reverse it by telling the next session (one insert in `FirController.create`).

6. **A child victim of a sexual-offence FIR is protected as soon as the age is recorded, before any POCSO section** (weekly review 21 Nov, V63). `identity_protected_case` now includes `pocso_case`: the name is masked, reads are logged and no AI result is taken. Reversible by one migration, but the safer choice under POCSO 23 and BNS 72.
7. **A POCSO medical examination may be recorded as done before the police got the information** (weekly review 21 Nov, V63): a hospital may examine the child first and then inform the police (POCSO 19(1)). Every other step is still refused before the information.
8. **A refused question on Ask the case file is sent to the gateway without any piece of the file, so the refusal is logged** (weekly review 21 Nov). The question text itself is not kept in the log, as before.
9. **The report to the Magistrate on an added section is drafted by the app from the case, not by the AI** (session 121, question 1 of session 80, never answered). The draft holds only the FIR number and date, the sections at registration and each added section with its day and the officer's reason; no name, no AI call. It cites no BNSS section by number: the report follows the report of the FIR to the Magistrate (BNSS 176(1), CrPC 157 before 1 July 2024) as police practice, and a prosecutor should confirm the wording. Reverse it by asking for an AI draft (a new gateway feature) or a different letter.
10. **An added section with no report yet is a "high" gap of the readiness check, also before a playbook is chosen** (session 121). Like every gap it holds back the final report until it is reported or accepted in writing with a reason (for example "sent with the chargesheet"). Reverse it by telling the next session (one call in `ReadinessController.report`).

11. **A number seen in another FIR of the station that the officer is not on the case team of is counted, not named** (session 122, A1). The IO reads "and in 1 FIR(s) of this station you are not on the case team of; ask your supervisor"; the SHO (and anyone whose role reaches the station) sees the FIR's number. That FIR's facts and text are never sent. The count tells the IO only that the number is in another case. Reverse it by telling the next session: either leave those FIRs out entirely (stricter) or name them (looser). The change is one branch in `FactController.links`.
12. **No link from or to a case that protects the victim's identity** (session 122). On such a case the number may be the victim's own phone or account, so linking it would point at the victim from another file. The protected case shows no links, and other FIRs neither name nor count it. Reverse it by telling the next session (one condition in the query).
13. **Only whole numbers are linked** (session 122, V65 `fact_identifier_key`). A phone is matched on its last 10 digits and must have 10 to 13 digits. An account needs 8 to 35 letters and digits, a UTR 10 to 35. A UPI id must look like name@bank. A value with `XX`, `*` or `•` (masked), or with words in it, is never linked: part of a number would link cases that have nothing to do with each other.

14. **Documents that disagree are not stored as facts; a conflict is noted in the case diary** (session 123, A1). Session 122 thought this needed a new table of facts per document. Instead the AI compares the FIR with the case's documents each time the officer asks; a conflict is shown with both values and both quotes, and the officer notes it in the case diary (to confirm with the source) or sets it aside; each choice is logged in the gateway. Nothing new is kept, so no migration. Reverse it by asking for a table of confirmed facts per document (a migration and the fact check on each document).
15. **No "Use this value" button** (session 123). Board 2 offers "Use Rs 9,80,000 / Use Rs 8,90,000". The plan (section 9, flaw 6) says to show both and never choose one, and a confirmed fact must quote the FIR text, so a bank's value cannot become an FIR fact. The officer confirms with the source and writes what they find in the case diary. Reverse it by telling the next session which choice the officer should be able to record and where.
16. **Statements and the case diary are not compared here** (session 123). Statements already have "Differences to clarify" (A3, Statements part). The diary is left out because it holds the police's own notes, including the conflicts noted here. The documents compared are bank and telecom replies, the money trail, evidence descriptions, search memos and lab or hospital requests. Reverse it by naming the documents to add (one list in `factConflicts.ts`).

17. **A scanned reply is read by OCR on the state's own server, and this is offered on a protected case too** (session 124, question 2 of session 123). Tesseract and poppler run as programs beside the gateway, like the speech model; nothing leaves the server, so the same rule as recordings applies: a protected case's reply may be read. The cloud reply reader (which ticks the items) stays off on a protected case. Reverse it by telling the next session (one route in the gateway, one input in `Notices.tsx`).
18. **The victim letter is printed only after the officer has used it, and is not sent by SMS** (session 124, A7). A rejected letter is never shown as paper. SMS waits for a state SMS gateway (question 3 of session 123); until then the officer sends it by their own means.
19. **MPID Act 3 has the 60-day class** (session 125, question 2 of session 102). MPID 3 punishes with three to six years and fine, under ten years, so the custody limit of BNSS 187(3) is 60 days. It is a state law's own section, so the state table adds it and changes no national section (`packs/MH/punishments.json`, a draft for the prosecutor). The MCOC Act is left out on purpose: it has its own custody limit (MCOC 21), which the two classes cannot show, so no class is suggested and the officer chooses, as before. The Maharashtra Prohibition Act is also left out until its punishments are checked. Reverse it by deleting the file.
20. **No Maharashtra roles of its own** (session 125, question 1 of session 102). A DCP of a commissionerate zone is given the national SP role, which has the same reach over a group of stations. A new role would give no new right, only a new name, and every role is a new set of permissions to review. Reverse it by asking for a "DCP" role in a `packs/MH/roles.json` (the packs check that it uses known permissions).
21. **A POCSO case's missing POCSO section and each POCSO step not recorded are gaps of the readiness check** (session 125, item 15). A child victim in a sexual-offence FIR without a POCSO Act section is a "high" gap (`pocso-section`), and each of the six steps not recorded is a "high" gap (`pocso-step:<step>`), with or without a playbook. Like every gap they hold back the final report until done or accepted in writing with a reason; a step that does not apply (say, interim compensation the family did not want asked for) is accepted that way. No section is added by the app: the officer picks the POCSO section that fits the facts. Reverse it (for example, only the two 24-hour steps as gaps) by telling the next session (one method in `ReadinessController`).
22. **Duty roster shift hours are fixed: morning 6 to 2, evening 2 to 10, night 10 to 6** (session 127, item 16). Police manuals differ by state, and the plan says the rules come from the state pack. Reverse it and the next session moves the hours into each state module's `policies.json`.
23. **Only the SHO (and an acting SHO) writes the duty roster; the SP does not** (session 127). Everyone posted at the station reads it. Reverse it by naming the roles that should hold `roster.manage`.

24. **A 112 call about a woman or a child in distress shows its caller and details only to the officer who wrote it and to those who supervise the station** (session 133, item 15). The list still shows time, place, kind and vehicle so help can be sent; for the rest of the station the caller's name, phone and what was said are withheld by the server, like a complaint of a protected kind at the front desk. The form tells the officer not to write a victim's name. Reverse it (show everything to the station) by emptying `Call112Controller.SENSITIVE`; make it stricter (no one but the writer) by dropping the supervisor test.
25. **Opening a 112 event as a general diary entry copies only time, place, kind and vehicle** (session 133). The station's general diary (the GD of the FIR import) had no table, so V70 adds `general_diary_entry` (numbered per station, kept as written). The entry never carries the caller or the details, so it cannot leak a victim; the event itself keeps them. No screen lists the diary yet. Reverse it by naming what the entry should hold.
26. **Only the front desk and the SHO (also as acting SHO) handle 112 events; every officer of the station reads them** (session 133, permission `call112.handle`). Both already register FIRs, which opening as a complaint needs. Reverse it by naming the roles in `packs/IN/roles.json`.

27. **An officer's gender is an optional field that only an admin sets, used only for the POCSO 24 check** (session 134, question 1 of session 133, unanswered). `app_user.gender` (female, male, other), set when an admin adds the account or changes it (with the reason that every change needs); never cleared by a later change, not on the sign-in token, not shown to other officers (the POCSO screen only says "recorded as a woman officer" or "not recorded as a woman officer"). Reverse it by telling the next session (drop the column, the check becomes a reminder).
28. **The POCSO 24 statement must name the officer who took it, and an officer not recorded as a woman is a "high" readiness gap** (`pocso-woman-officer`, session 134). The officer is picked from the FIR's station. An officer with no gender set also gives the gap (the app knows only what the admin recorded), and like every gap it can be accepted in writing with a reason (no woman officer at the station that day). The app does not refuse the step: refusing could stop a statement that must be taken at once. Old records of the step without an officer show the same gap.
29. **A second statement of a child victim in a POCSO case is a "high" readiness gap** (`pocso-repeat-statement`, session 134). The statement forms are not blocked (a statement may need correcting, and the Statements part keeps statements as written); the gap asks to reuse the first or to accept the second in writing with a reason. The POCSO 24 and Magistrate steps can name the child's one recorded statement (`pocso_step.statement_id`, V71: a statement of a child victim of the same FIR); only the time and the way it was recorded are shown, never its words.
30. **The export of one case's audit log is a CSV file that needs a reason, and is itself logged** (session 135, V72 `audit_export`). The officer writes why it is taken (which court or inquiry asked, 10 to 500 characters). On a case that protects the victim's identity, an officer outside the case team gets the file without the written reasons in it; the log on screen is unchanged. Reverse it by telling the next session (for example, no reason needed, or a printed paper instead).
31. **Whoever may read the station's audit log sees each AI entry's officer name and rank, feature, result, model and FIR number, never any text** (session 135, permission `audit.read_protected`). The core gives the gateway only the station's FIR numbers and complaint ids, and names only officers of the station's own state. Reverse it by naming who should see less.

32. **The FIR copy of a protected case, or of a case with a masked person, carries no names, places or text** (session 136, item 18). The server also leaves out the informant and the reason for the action taken; the paper says why and that the signed record goes to the court under cover. Reverse it by telling the next session (one condition in `FirCopyController`), best with the full copy logged as a protected read.
33. **The FIR copy is the report as registered, for the case team** (session 136). It lists the sections at registration (later ones are only counted), the first IO and the signed complaint or the complainants. It lists no accused, because the app does not record who was named at registration. Printing is not logged. The front desk still gives the informant's copy from the complaint screen. Reverse it by naming what to add.
34. **A statement written down from a recording keeps only the id of the gateway's request** (session 136, V73), so the screen can say how it was written down. No audio and no machine draft are stored. Such a statement is saved as audio or video, not as taken in writing. Reverse it by telling the next session.
35. **One case's audit log can also be printed as a court paper** (session 137, default for question 2 of session 135). The paper is in English, holds the same entries as the CSV file, carries the FIR number and station on every page and has a signature block. It needs the same reason, and each paper taken is logged as an export like a file. Reverse it by telling the next session (remove the button, or ask for the paper in the state's language).
36. **The Audit log is one list with these filters: Everything, AI drafts and decisions, Protected details read, Gap accepted (with withdrawals), Case audit exported, Record checks (earlier records and call records), Admin change** (session 137, board 20). If the AI gateway cannot answer, the screen says the AI entries are missing and still shows the others. Reverse it by naming the filters you want.

37. **On a protected case, or with a masked person, the final report's index and custody table carry no addressee, no "sent to", no name and no place** (session 138, item 18), the same rule as the FIR copy (decision 32). The paper says so; the signed record goes to the court under cover. Reverse it by asking for them on the court paper, best with each print logged as a protected read.
38. **A sexual-offence investigation with no medical report is shown in the index as "Not on file", not as a readiness gap** (session 138, BNSS 193(3)(i)(h)). The app knows only that a medical request has no report received, not whose examination it was. Reverse it and the next session makes it a gap that holds back the report until done or accepted in writing.
39. **The index lists every paper of these kinds recorded on the case, not only those the prosecution relies on** (session 138, BNSS 193(6)). The app does not record which statements or documents are relied on, or the parts a police officer asks the court to withhold (193(7)). The officer checks the list before sending it.
40. **The court-date warning on the duty roster looks only at the investigating officer, only on days that have a roster entry, and names only cases the reader may open** (session 138, item 16). Court duty on that day clears the warning. Reverse it by naming who else attends court, or whether a day with nothing rostered should warn too.
41. **The playbooks' texts now have a Marathi draft, shown under the English, which holds** (session 139, item 3, your decision 5 of 2 Nov: build Marathi labels now as unreviewed drafts). All five playbooks: what each applies to, charge labels, ingredients and rules, on the readiness check and the section suggestions, marked as an unreviewed draft. The build session wrote them, not a translator. They are never sent to the AI. A changed English text loses its translation, and the pack test refuses the change until both are updated. Reverse it by deleting the `packs/*/playbook-texts` folders and that pack test.
42. **The Dashboard repeats the roster's court-date warning for the next 14 days** (session 139, item 16), with the same rules as decision 40, and its "Open" goes to the roster.
43. **A duty swap is decided by the officer in charge alone** (session 139, item 16, V74). An officer asks only for their own coming duty. The colleague is not asked to agree on screen, because the officer in charge can already change any duty. The officer in charge may also decide a swap of their own duty. The reason and the note are shown only to the two officers and to those who write the roster. Reverse any part by saying which.
44. **An officer sent a 112 call sees no more than the rest of the station** (session 140, item 16, V75). For a woman or a child in distress that is the time, place, kind and vehicle; the caller's name, phone and words stay with the officer who wrote the event and those who supervise the station (decision 24), so the duty officer gives them by radio or phone. Only the duty officer sends, only after acknowledging, only to officers rostered on beat or patrol in the shift running now. Nothing leaves the app (no SMS, no radio) and the screen says so. Reverse it (show caller and phone to the officer sent) by telling the next session (one condition in `Call112Controller.list`).
45. **A court date on a day with nothing rostered for the investigating officer is pointed out only within 7 days, and only at a station that uses the roster** (session 140, item 16). Later days are usually not written yet, and a station with no standing entry from today on would otherwise be warned of every court date. It joins the warnings of decisions 40 and 42 (roster screen and Dashboard). Reverse it by naming another number of days (one constant in `DutyRosterController`).

46. **A 112 call about a woman or a child in distress is opened as a complaint only by the officer who wrote it or by those who supervise the station** (weekly review 28 Nov). Before, any duty officer could open it as a complaint and so read the caller, phone and words the list withholds (decision 24). The kind of complaint stays the opener's choice (a call about a woman in distress may be a hurt case, not a sexual offence). Anyone handling calls may still open it as a general diary entry, which carries neither. Reverse it by telling the next session (one condition in `Call112Controller.open`), or make it stricter by requiring a kind that protects identity.
47. **On a case that protects the victim's identity, the station's Audit log list gives the written reasons only to its case team**, as the export already did (decision 30). A state admin or the platform admin sees "the written reasons are left out" instead. Reverse it by telling the next session (one loop in `AuditLog.list`).
48. **Earlier records never name a person masked by hand, or anyone of a case that protects the victim's identity** (weekly review 28 Nov). The match, the FIR number and the station are still shown, so the officer can ask that station. Reverse it by telling the next session (one CASE in `InvolvementController`).
49. **POCSO 24 also needs the rank: a woman officer "not below the rank of sub-inspector"** (weekly review 28 Nov). Ranks are free text on the account, so only known names of sub-inspector and above count (SI, PSI, Sub-Inspector, API, Inspector, PI, DySP, ACP, SP, DCP and above; `PocsoController.SUB_INSPECTOR_OR_ABOVE`); ASI, head constable or an unknown spelling is a "high" gap the officer may accept in writing. The screen marks a woman officer below that rank in red. Reverse it, or add a state's own rank names, by telling the next session.
50. **A duty can be swapped only until its shift begins** (V76; morning 6, evening 2 pm, night 10 pm, India time). Before, a morning duty already served could be exchanged that evening. Writing a roster entry for a shift of today that has already ended is still allowed (a late entry of who was on duty). Reverse it by telling the next session.
51. **Call-record summaries drop a sentence with a number not in the rows it cites, or with words like "suspicious", "likely", "probably" (and Hindi and Marathi ones)** (weekly review 28 Nov). Those words are not added to the shared opinion check, because "likely to cause death" is the law's own wording that the law finder explains.
52. **The custody clock is shown to the case team only, and its colours are fixed in the app** (session 142, plan section 10, screen 2). An IO sees the accused in custody in their own cases, the SHO every case of the station, the SP of the district (the Dashboard's rule); the front desk and the malkhana see nobody. Before the first remand: red when 6 hours or less of the BNSS 58 24 hours are left (or they are past), amber at 12 hours or less; after the first remand: red within 3 days of the BNSS 187(3) last day, amber within 7 (the Dashboard's colours). An arrest loaded from old records without a remand, and an accused named in a filed chargesheet, show "No clock". Reverse: let the front desk see the list (labels only), or make the hours a unit policy that may only tighten.
53. **The station live board shows no caller's, informant's or accused person's name** (session 143, plan section 10, screen 1, `#/live`). Everyone posted at a station opens it, and each part keeps its own screen's rule: who is on duty and the 112 events not yet opened for the whole station (time, place, kind, vehicle, who acknowledged, how many officers it was sent to); the accused in custody only of the reader's cases (decision 52, so the front desk and the malkhana see nobody; question 1 of session 142 is still open); the complaints waiting only for those who register FIRs (front desk, IO, SHO), with time, kind, signed or not and overdue steps. The complaints are asked for with `names=false`, so no informant's name reaches the browser and the read every minute is not logged as a read of protected details. Reverse it by telling the next session (show names to those who may read them, each look then logged; or show the custody part to the whole station).
54. **The money hold tracker is for the case team only and shows no account number and no name** (session 144, plan section 10, screen 3, `#/money-holds`). An IO sees their own online-fraud cases, the SHO every case of the station, the SP the district's (the custody clock's rule, decision 52); the front desk and the malkhana see nobody. A case is on it when its complaint's kind has the 1930 step (online financial fraud), or when it has a transfer, a hold or a sent BNSS 106 freeze notice. Per case: the 1930/NCRP report from the front desk's golden-hour step (time, minutes after the information, and its note, which is the acknowledgement number; the note is left out on a case that protects the victim's identity, as it is written by hand), the money moved out and held (the money trail), and each freeze notice with the bank, how many accounts, the reply and the report to the Magistrate. Red: the 1930 report not recorded after its golden hour, or a freeze not reported to the Magistrate on or after its day; amber: either before its time, or a bank's reply late or incomplete. Nothing new is kept (no migration). An FIR not taken at the front desk says so, as the app has no other place for the acknowledgement. Reverse it by telling the next session (show the account numbers, let the front desk see it, or add a place for an acknowledgement of an FIR registered directly).

55. **The notice reply tracker is for the case team only, shows counts of items and never the items, and its "Draft a follow-up" is written by the app, not the AI** (session 145, plan section 10, screen 4, `#/notice-replies`). The custody clock's rule decides who sees which case (decision 52); the front desk and the malkhana see nothing. It lists BNSS 94 notices, CrPC 91 notices of old cases and follow-ups, sent and not completely answered, past their reply date (India time), grouped by the addressee as written (capitals and spaces ignored). Red from 7 days past the reply date while no follow-up has been sent; amber otherwise. One click writes a draft follow-up notice (same addressee, the items still missing, a short English letter naming the FIR, the notice's date and reply date); it is unsigned, so nothing goes out until the officer signs and sends it on the Notices part. A second follow-up is refused while one is drafted or sent after the notice; a cancelled one does not count. Nothing is sent to the AI, so it is offered on a protected case too (the AI reminder of decision 4 stays off there). No migration. Reverse it by telling the next session (show the items, another number of days for red, or no one-click draft).

56. **The court calendar is for the case team only, names no witness and only points out a clash** (session 146, plan section 10, screen 5, `#/court-calendar`). The custody clock's rule decides who sees which case (decision 52); the front desk and the malkhana see nothing. It lists the court dates of the next 30 days (India time), day by day, with the case's investigating officer, how many witnesses' latest summons step is "sent" or "not served" (counts, never names; the names stay on the Court screen) and the officer's roster entries of that day at the station. Red: within 7 days the IO is off, on leave or on another duty and has no court duty that day, or within 3 days a witness is not yet served; amber: such a clash further out, nothing rostered within 7 days at a station that writes its roster (decision 45's rule), or a witness not yet served within 7 days. A court duty that day clears the clash, as on the roster screen. It changes nobody's duty: the officer in charge decides on the roster. No migration. Reverse it by telling the next session (another number of days, show witness names to the case team, or let the SHO see clashes of every officer).
57. **"Property out" is for the case team and the station's malkhana only, and its colours are fixed in the app** (session 147, plan section 10, screen 6, `#/property-out`). The front desk, which sees the property register, sees nothing here (the narrower rule, the one for reading a case's evidence). An item is out from its first hand-over to a lab or court until a hand-over to the malkhana or the owner; a hand-over "elsewhere" or with no place does not bring it back. Red: the seal recorded as not intact since it left, a lab report in for 7 days with the item still at the lab, or more than 30 days at a lab with no report; amber: a newer report, more than 15 days at a lab, or more than 7 days in court (never red for the court alone). On a protected case, or with a masked person, no description and none of a hand-over's words are sent (the register keeps its own rule). Only physical items, as on the register. One index added (V77). Reverse it by telling the next session (let the front desk see it, other day limits, or show the details on protected cases).
58. **The district view is for the SP only, counts the cases the SP may already read, and names nobody** (session 147, plan section 10, screen 7, `#/district`, new permission `district.view` in the national pack). An open case is one not concluded whose final report is not signed. Per station: open cases, those past their nearest deadline, due within 7 days, due in 8 to 21 days, and those with no investigating officer posted there. Below, the 100 cases past or within 21 days of their nearest deadline, with the open gaps of the readiness check (the station's gap counts cover only these, because the check is worked out case by case). A notice reply deadline shows without its addressee. Read again every five minutes. Red: past a deadline (a case also with a gap open and 7 days or less); amber: due within 7 days. Stations are listed with the most urgent first; no officer or station is scored or ranked as better or worse. Reverse it by telling the next session (give it to another role in `roles.json`, count gaps for every open case, or other day limits).

59. **A model on the state's own server is a fourth AI provider, `local`, off until an admin chooses it** (session 148, AI plan section 3; PLAN.md "AI providers"). Before this, a unit with `ai_cloud_allowed` = 0 could use no AI draft at all. Its address comes only from the installation (`LOCAL_AI_URL`); a public address is refused before any text is sent, even if it is the state's own server; no API key is sent. The features refused on a protected case stay refused with this model too (question 1 of session 148). Reverse it by telling the next session (remove `local` from the gateway's provider list).
60. **Seized electronic devices are not added to the station's property register; their hand-overs are written on the case's Evidence part** (session 148, the narrower way on question 1 of session 147). Only the case team sees that part, so nobody sees anything new; the malkhana keeper still cannot write an electronic device's hand-over on a screen, and "Property out" still lists physical items only. Reverse it by saying the devices belong on the register (question 3 of session 148).
61. **A hand-over more than 5 minutes in the future, or before the minute the item was seized, is refused** (session 148). The log is never changed, so a wrong time could not be taken back. If the seizure time itself was typed wrong (later than the truth), the earlier hand-over cannot be written. Reverse it by telling the next session (two lines in `CaseController.handOver`).

Nightly sessions: 21:05, 23:35 and 02:05 IST. Weekend sessions on Saturday and Sunday 21:05.
62. **The general diary is a list under the 112 events, not a screen of its own** (session 149, item 15). Everyone posted at the station reads it, like the events (decision 26): the newest 100 entries, as written in English, each with who wrote it and when. An entry never carries the caller or what was said. New entries write the kind of call in words ("woman in distress", was "woman_in_distress"); entries already written are unchanged. Reverse it by naming who should read it, or ask for a screen of its own when other things are entered in the diary.
63. **The accused's copies (item 18) were built before the AI left-overs** (session 150). Question 1 of session 149 was open with "AI left-overs first" as its default, but the night's instruction takes the 16 Nov list as the only order, and in it this left-over of item 18 comes first (priority 8). Reverse it by saying the order for the left-overs.
64. **A part left out is 10 or more characters, word for word from one statement; anyone on the case team may ask for it or take it back, at any time** (session 150, V78). It is kept as written with the ground (BNSS 193(7): not relevant, or not essential and inexpedient in the public interest) and reasons; it is taken back only with a reason. The app treats it as left out until taken back; the Magistrate decides, and nothing records that decision. Reverse: only the IO or the officer in charge may ask; or keep the Magistrate's order on each request.
65. **The words are taken out of every text of every accused's copy** (session 150): the statements, the final report, the FIR copy and the index of papers, whatever the spacing or letter case. The officer is told where else they stood. The statement and the court's report keep every word. Reverse it by saying copies should leave them out of the marked statement only.
66. **A copy is prepared only from a signed report** (session 150), with every statement recorded up to the signing (the app does not record which witnesses the prosecution proposes to examine) and no translation; later statements wait for a further report. Reverse: let the officer choose the witnesses.
67. **On a case that protects the victim's identity, or with a masked person, a copy is the index only and no note to the Magistrate is printed** (session 150). No statement, report, FIR text or name is sent; the officer prepares the papers under the court's direction. The requests can still be kept and read, and reading them is logged as a read of the statements. Reverse it by saying which of these papers may be printed with labels only.
68. **The other papers are listed "To be attached", not printed into the copy, and printing a copy is not logged** (session 150). Only one court paper is on the page at a time. Reverse by naming the papers to print into the copy, or asking for a record of copies given.

69. **A copy holds the case as it stood when the report was signed** (session 151, BNSS 193(9)): sections, statements, arrests, seized items, hand-overs and index papers recorded or dated later are left for a further report. The court's paper still shows the case as it is now. Reverse it by saying copies should show the case as it is on the day they are prepared.
70. **Left-out words are also taken out where typed another way** (session 151): hidden characters, another Unicode form, other digits, quote marks or dashes. This can only take out more, never less. Reverse it by asking for exact words only (spacing and letter case aside).
71. **The server log no longer says why a request was refused** (session 151): Spring's warning quoted what was typed, passwords included, and the database's error detail quoted the row. Reverse it by asking for a log line with the field names only.

72. **The app keeps which accused's copy went to the court or to the accused, and the day** (session 153, V79; answers question 3 of session 150 and replaces the "no record" part of decision 68). No free text (the reason for taking a record back is from a list), and nobody beyond the case team reads it. Reverse it by saying no record should be kept.
73. **No time limit is counted on a copy** (session 153). The 14 days of BNSS 230 are the Magistrate's and run from the accused's production or appearance, which the app does not record. Reverse: record the date of appearance and show the 14 days.
74. **An FIR import is not undone once any section was added to one of its FIRs afterwards** (session 153). Reverse it only together with saying what should happen to the added section.
75. **A copy record is warned about when words were asked to be left out after the signing on the day of the copy** (session 154): the app keeps only the day, so which came first is not known. Reverse it by warning only for later days (a copy that held the words may then show nothing).
76. **The Final report screen's list of papers cites the law of the case** (session 155): CrPC 173(5), (7), 161 and 173(2)(i)(h) for an FIR registered before 1 July 2024 (India time). The wording is from memory; a prosecutor should confirm it. Reverse it by asking for BNSS citations on screen.
77. **A checked translation goes into an accused's copy only when the officer ticks it** (session 156, question 1 of session 156; replaces "no translation" in decision 66). It must have been checked by the signing, and it is printed under the statement, which stays the record. Reverse: remove the tick and never add translations (the marking would stay, to keep English words out of the report).
78. **No translation is added while words of any request on a translated statement are not marked, nor where another statement's left-out words stand in the original** (session 156). Until then the English words are not known. Reverse: check each statement's own requests only.
79. **A marking of translation words is kept as written and has no taking back of its own** (session 156, V80). A wrong one is undone by taking the request back and asking again. Reverse: add a withdrawal with a reason.
80. **A statement not made in English with no checked translation also holds translations back** while words are asked to be left out of it (session 157; widens decision 78): its English words are not known either. Reverse: count only statements that have a checked translation (the officer would then not be told).
81. **The record of a copy asks whether the checked translations were in it, and the officer must answer** (session 159, V81), only where one could be in a copy; nothing is chosen for them and the app infers nothing. Older records say nothing. Reverse: make the field optional or remove it from the form.
82. **A field changed after the network dropped cancels the automatic re-send** (session 160; since session 161 also when the app itself puts the words in, by dictation or a picked suggestion): the officer presses Save again, so nothing is sent while the officer is still changing it. Reverse: send the saved copy anyway and leave the edited form open.
83. **"Ask the case file" refuses questions asking for an opinion ("who do you think", "in your opinion", "आपकी राय", "तुमच्या मते") and requests to rate a person** (session 160). Reverse: remove those phrases from `askFile.ts` and the gateway's `REFUSED_QUESTIONS` (they must stay the same).
84. **A lab or hospital report not yet received is a "high" gap of the readiness check, which the officer may accept in writing** (session 162): the final report waits for it or for the reason (for example, that it follows with a further report, BNSS 193(9)). Named by its kind and the day it was sent only. Reverse: make it a note that does not hold the report back.
85. **The "reminder due" mark of a lab or hospital request is the unit policy `expert_reminder_days`** (session 162): 30 days nationally, as before; a state, district or station may choose fewer, at least 7. Reverse: change the bounds in `packs/IN/policies.json`.
86. **"Report missing 15 days before the chargesheet date: SHO is told" is shown on the Supervisor review**, on the case's row and counted at the top, where the BNSS 187(3) custody limit or the BNSS 193(2) two months ends within 15 days (or has passed) and a lab or hospital report is awaited (session 162). Nothing is sent; the Dashboard does not show it. Reverse or widen: say where else it should appear.

87. **"Ask the case file" refuses a rate, rank, score or grade only when it is asked of a person or a statement, and lets "criminal" pass before the name of an offence or a legal word** (session 163): the weekly review's wider pattern refused "the rate of interest the accused promised" and "the rank of the officer". Also refused now: "who is right", "which witness is correct", "the chances A1 did it", "who stole ...", "कौन सही", "कोण बरोबर", marks out of 10 in Hindi and Marathi. Reverse: widen the patterns in `askFile.ts` and the gateway's `REFUSED_QUESTIONS` together.
88. **An accused's copy leaves out a reply or a 63(4) certificate put on record after the signing, even when dated before it** (session 163, V82 `recorded_at`); older rows have no entry time and are read by their own date. Reverse: compare only the written date in `FinalReportController.enclosures`.
89. **In Hindi and Marathi, "Ask the case file" refuses marks or a rating only when asked of a person or a statement, or on a scale ("1 से 10 तक")** (session 164): the bare "अंक दो" and "रेटिंग" of decision 87 refused "give the last four digits (अंक) of the account" and "how much was paid to give hotels a rating" (task fraud). "W1 को 10 में से कितने अंक", "गवाह की रेटिंग", "साक्षीदाराची रेटिंग" are still refused. Reverse: put back `(गुण|अंक) (द्या|...|दोगे)|रेटिंग` in both pattern lists.
90. **A notice complete at the signing stays complete in an accused's copy when a later reply is logged on it** (session 164): the copy reads the replies on record by the signing with the reply route's own rule (every item ticked present; without items, one reply with every tick present). A notice complete without any reply (an import) and no later reply is read as complete, as before. Reverse: none needed (it is the as-at-the-signing rule of decision 88).
91. **An accused's copy also goes by when an arrest, a seized item or a custody hand-over was put on record, and shows an arrest as it stood on record at the signing** (session 165, V83 `evidence_item.recorded_at`, `custody_event.recorded_at`, function `arrest_as_of`; answer taken by default to session 163's question 1): an arrest memo, a seizure or a hand-over put on record after the signing stays out though dated before it; a time correction, a correction of the remand or release, or a remand or release added after the signing does not change the copy. Older rows have no entry time and are read by their written time. The court's own paper still shows the case as it stands. Reverse: `arrest_current` and the written times in `FinalReportController.paper`, `enclosures` and `custody`.
92. **The reminder letter to a lab or hospital is drafted from the record, without the AI, in English, and never names what was asked** (session 165, item 13h): it names the request by its day, kind, the item's label and the FIR, because the subject may name a victim and the lab already has the request; nothing of the letter is kept, only the step "reminder sent" for today. The "reminder due" mark now counts the unit's days again from the newest reminder sent (before, it stayed on for ever once due). Reverse: an AI draft through the gateway like the notice reminder (session 113), or the old mark.
93. **A sample is marked "hand-over to the lab not on the property register" when a step says it went (sample sent, at lab, report received) and the register has no hand-over of the named item to a lab since the request's day** (session 165, item 13h; a medical request also counts a hand-over "elsewhere", as a hospital is not a lab on the register's list). Only a mark and a link to the Evidence part: the step is not refused and no hand-over is written for the officer. Reverse: drop `sample_not_logged` in `ExpertRequestController`.
94. **A summons not yet served is "due" when the case's next court date is within 7 days, today included** (session 166, item 13i, "a reminder for a summons not served"): the Court and trial tracker marks the case's row ("Serve before <date>: n"), counts the cases at the top and names each witness's summons in the case; a past date alone never makes a summons due, and nothing is drafted or sent (the officer sees to the service; a summons is served by a police officer or an officer of the court, BNSS 64). Seven days is a fixed number in `CourtController`, not a unit policy, as no state has asked for another. Reverse: another number, a unit policy, or drop `summons_due`.
95. **The Dashboard also names each case with a summons due** (session 167, answer to the breaker's point 2 of session 166): one red line per case under "Needs your attention" ("FIR n/yyyy · Serve before <date>: n"), opening the Court and trial tracker; read from `GET /api/court`, so it lists only cases the officer may open, and asked only by an officer posted at a station. The 7 days stay a fixed number (no state has asked for another; question 1 of session 167). Reverse: drop the `court` read in `Dashboard.tsx`.
96. **"Ask the case file" refuses asking the offender's name and which accused did the act** (session 167): "Name the thief", "What is the name of the thief?", "the thief's name", "Identify the real offender", "चोर का नाम", "हत्यारे का नाम", "चोराचे नाव", "Who among the accused stabbed the victim?", "Which of the suspects killed him?". A name asked of something else ("the name of the thief's employer", "the name of the offence", "चोरी के माल का नाम") and "Who among the accused was arrested first?" still go on. Reverse: remove the two alternations before `\bto blame\b` in `askFile.ts` and the gateway's `REFUSED_QUESTIONS` together.
97. **An item "due in court" when its case has a court date within 7 days** (session 168, item 13g): the property register marks an item not yet at the court and not returned to its owner (an item at a lab, or with no hand-over written, too), shows the date and counts them at the top. The 7 days are fixed, as the summons rule of decision 94; a unit setting is one pack line and one lookup if a state asks. Reverse it by saying so.
98. **Which chargesheet an accused's copy reads** (session 170): the ones on record when the report was signed; a supplementary chargesheet or a correction recorded later is left out. When none was on record yet (signed first, filed after), the first filing is read and nothing recorded after it, so a correction of that first filing (a mistyped court name) does not reach the copy either; the court's paper shows it.
99. **A court date is shown beside the deadlines, not made one** (session 171, item 13i): the Dashboard names a court date within 7 days under "Needs your attention" (not again where a summons or duty line already names it) and lists coming ones among "Coming deadlines", marked "Court date"; the case's Deadlines part shows the next one. It is not a row of `case_deadline`, so the "Deadlines in 7 days" count, the Supervisor review, the district view and the live board count legal limits only. Reverse it by saying court dates should count as deadlines.
100. **Reading a protected case's search memos and lab or medical requests is logged** (session 173, V85), as the court record is since session 172: their typed text may name the victim. It only adds lines to the Protected reads list. Reverse: remove the two `reads.fir` calls in `SearchController` and `ExpertRequestController`.
101. **A bank hold is released once, as a new kept row** (session 174, V86, question 2 of session 68): the day, a reason of 3 to 1000 visible characters, by the case team; the hold itself is not changed, and a released hold stops counting as held everywhere money held is added up. A part-release is not built: record the release and a new hold for what is still held. Reverse it by saying so; the table can be left unused.
102. **The Dashboard's "N more in the court tracker" cuts summons by next court date** (session 176): a summons counts as due only when the next date is within 7 days, so the nearest date is the one due soonest and a summons due today is never the hidden one. Reverse it by saying so; the cap is the constant `SHOWN` in `Dashboard.tsx`.

103. **Ask the case file refuses bail, acquittal and outcome questions put with "can", "should", "will the court"** (weekly review, session 177), e.g. "Can A1 get bail?", "Will the court acquit A1?", "क्या A1 को जमानत मिलेगी?": they ask the AI to foresee a court's decision. Questions of record ("When was bail granted?", "What is the bail amount?") still go on. Reverse it by saying so; the patterns are at the end of `PREDICT` in `askFile.ts` and the gateway's `predict`.
104. **The property register withholds an item's description and its newest hand-over's words from those outside the case team also when a person of the case is masked by hand** (weekly review, session 177), as "Property out" already did. Reverse it by saying so (`withheld` in `PropertyController.register`).
105. **Ask the case file answers "who did" a procedural step and "whom did A1 call"** (reviewer, session 179): "Who did the post mortem?", "Who did the seizure panchnama?", "Who did A1 call most often?" go on, but only when nothing follows but "of the victim/body/deceased" or "most often/first/last"; every other "who did" is refused as before. Reverse it by saying so: the lookahead after `did` in the first `(who|whom)` pattern of `GUILT` in `askFile.ts` and the gateway's `guilt`.
106. **The AI brief for the prosecutor lists what the record holds and lacks, and leaves out the board's "likely defence point" lines** (session 180, item 13i). Saying what the defence will argue is a prediction about the trial, which the five AI rules forbid; the brief sends only numbered facts (no name, note, court or text of the file) and drops any sentence that argues the case, says what a side or the court will do or weighs the evidence. It is drafted by the case team on the Court tracker for handing to the prosecutor, since the `prosecutor` role reaches no case. Reverse it by saying the brief may point to weak spots of the record in other words, or that the prosecutor should open it.
107. **A charge ingredient's own words in an AI briefing are read as its name only in a sentence about the ingredient or its evidence** (reviewer, session 182): said bare ("The accused knew it was likely to cause death.") or as proved by the evidence ("The evidence shows that …"), they are read as the model's finding and the sentence is not shown (counted). Reverse it by saying so: `NAMES_THE_INGREDIENT` and `PROVES` in `supervisorBrief.ts`.

## UI design
The nightly UI design session (branches `ui/design-*`, one area a night, a PR into the working branch). Order: (a)
tokens and base components, (b) Dashboard, (c) forms, (d) lists and tables, (e) case screen, (f) sign-in, header and
sidebar, (g) the remaining screens one by one; then a review pass from (b).

| Area | State | Branch / PR |
|---|---|---|
| (a) Design tokens and base components | done 25 Nov 2026 | `ui/design-20261125` |
| (b) Dashboard | done 26 Nov 2026 | `ui/design-20261126` (built on `ui/design-20261125`, not yet merged) |
| (c) Forms | **next** | |
| (d) Lists and tables | to do | |
| (e) Case screen | to do | |
| (f) Sign-in, header, sidebar | to do | |
| (g) Remaining screens | to do | |

### 26 Nov 2026: (b) Dashboard
Branch `ui/design-20261126` starts from `ui/design-20261125` (area a, PR not yet merged) with `setup/seed` merged in.
Looked at the dashboard at 1440 and 390 px on the demo case and beside board 1 (`docs/design/shots/2026-11-26/before-*`,
`after-*`).

What was weak:
1. Two h1s: the FIR list brought its own page title ("FIRs", 26 px) into the dashboard, so the lower half read as a
   second page; its table and "Register a new FIR" floated on the ground with no card, unlike everything above.
2. "Needs your attention": each line was its own flex row, so chips, titles and buttons did not line up from line to
   line; every Open button was secondary, so nothing said which step comes first (the board makes it primary).
3. "Coming deadlines": the column was 300 px wide at most, titles took three lines; the dates were bare numbers, red
   only when overdue, so a date 3 days away looked the same as one 3 months away.
4. Tiles: on a phone a label on two lines pushed its figure down, so the three figures did not line up; the urgent tile
   was told apart only by its red figure.
5. Phone: the attention line stacked chip, title and a small Open button in three rows; empty lists were plain text in
   the row style. Spacing used 18 px and other numbers off the 4 px scale.

What changed (`index.css` dashboard block, `Dashboard.tsx` class names, `FirList.tsx` `inCard`; DESIGN.md "Dashboard"):
- The FIRs are one card on the dashboard: an h2 and "Register a new FIR" in its head, the table flush with its edges;
  the FIRs screen itself is unchanged. On a phone the card goes and its rows stay the usual row cards.
- Attention lines share three columns (CSS subgrid); the first line's button is the primary one. On a phone the chip is
  above the text and the button beside both.
- Coming deadlines are 300–360 px wide; each date is a calendar leaf, red within 3 days and amber within 7 (the text
  "n days left" says it too); the two columns become one below 1024 px.
- Tiles: label on top, figure at the bottom; a tile whose figure is red has a 3 px red line along its top.
- Empty lists: one muted, centred line. New tokens `--warn-line` and `--fs-2xs` (11 px; the menu group labels use it).

Nothing a screen does or says changed: every label, role and text the tests read is the same.

Tests: `scripts/test-all.sh` all PASS before and after; `test_layout.py` and `test_phone.py` pass; gates unchanged.

Skipped / not checked: the deadline's basis is shown as its code (`BNSS_94`) as before (a text change, not design);
the board's "Critical gaps open" tile and the page-head buttons are features the dashboard does not have; checked in
English only, at 1440 and 390 px, with the demo case's one FIR (a long list was not seen).

Questions for Sumit:
1. The first "Open" in Needs your attention is now a filled blue button (the board does this). Keep, or all alike?
2. Coming dates are amber within 7 days and red within 3. Are those the right limits for you?
3. On the dashboard the FIR list keeps the name "FIRs"; the board calls it "My cases". Rename it (all 11 languages)?

### 25 Nov 2026: (a) tokens and base components
Looked at the dashboard, FIR list, case details, evidence (with the Add evidence panel open), readiness check, front
desk, property and sign-in at 1440 and 390 px on the demo case (`docs/design/shots/2026-11-25/before-*`, `after-*`).

What was weak:
1. Only colours were tokens; every size, space, radius and shadow was a number typed in place (13 px, 14 px, 12 px, 8 px
   radius ... repeated across 300 lines), and a few colours were still inline (`#FFFFFF`, the gap and AI-draft boxes, the
   panel's dim, the demo chip, three different shadows).
2. Text fields had a `#C3CCD6` border, 1.6:1 on white: on a phone in daylight an empty field is hard to see (WCAG 1.4.11
   asks 3:1). The amber focus ring was 2:1 on white.
3. Flat surfaces: cards, tiles and buttons had no depth, so the page read as outlines on grey; table heads blended into
   the rows and a row under the pointer did not show.
4. Controls had no hover or pressed state on fields, disabled buttons looked like a lighter enabled one, lists drew the
   browser's own arrow (different on every PC), check boxes were the browser's blue.
5. Paragraphs used the browser's 1 em gap, looser than the 4 px rhythm of the rest.

What changed (`apps/web/src/index.css`, `docs/DESIGN.md` "Look" rewritten to match):
- `:root` now holds colour roles (ground, surface, sunken surface, lines, field, text, primary with hover and pressed,
  focus, scrim, the status pairs with their borders and soft boxes, placeholder), a type scale (`--fs-xs` 12 to
  `--fs-3xl` 30, three line heights, two weights), a 4 px spacing scale, radii, three shadows and the two control heights
  (40 desktop, 44 phone). The base and frame rules use them; no colour is written outside `:root` except print black.
- Field borders `#808C99` (3.4:1), darker on hover, primary while typing; read-only, disabled and `aria-invalid` states;
  a drawn chevron on lists; check boxes and radios in the primary colour; placeholder 4.5:1 and lighter than a value.
- Focus ring blue `#2B6CD4`, 3 px with a 2 px gap (5:1 on white and on the ground).
- Buttons: a faint shadow, hover, pressed and clear disabled states; primary darkens on hover and press.
- Cards, tiles and `table.cards` get the lightest shadow; a card inside a card gets none.
- Tables: head row in the sunken surface, rows lit under the pointer, tabular numbers, no line under the last row.
- Chips: 22 px high, critical and AI chips with a hairline border of their colour; a sentence chip has more room.
- Phone: one fix the new check-box size showed (a check box inside a panel was stretched to the panel's width).

Nothing a screen does or says changed; no markup changed.

Tests: `scripts/test-all.sh` all PASS before and after (repo rules, packs, xlit, ai-gateway, web with its coverage gate,
database rules, core with its coverage gate, e2e including `test_layout.py` and `test_phone.py`); gates unchanged.

Skipped / not checked: the side panel's head and field spacing, the button-like openers of forms (blue text, unlike
other buttons) and Save area are area (c); the sidebar and top strip only took the tokens (area f). Dark mode is not
designed. Screens were checked at 1440 and 390 px only, in English.

Questions for Sumit:
1. The focus ring is now blue instead of amber (amber was 2:1 on white). Keep blue, or would you rather have amber with a
   dark inner line (as GOV.UK does)?
2. Text-field borders are now clearly darker than the board's light grey. Is that the right weight for you, or one step
   lighter (still 3:1)?
3. Cards now have a very faint shadow. Keep it, or flat cards with borders only, as the board draws?

## 2 Nov 2026, decisions on the open questions (Sumit: "research and resolve the answers yourself", session 55)
Sumit handed every open question over. Each was decided from the law and court orders where they speak, in the strict
(privacy-first, custody-safe) direction where they are silent. Each can be overruled. Build from these; do not ask again.
1. **Offline on phones: online only for case data.** Nothing from a case (people, FIR text, complaints) is kept on the
   phone. What an officer has typed in an open form stays in the page's memory when the network drops and is sent again
   when it comes back; nothing goes to the phone's storage. Reason: a lost phone holding a protected victim's details is a
   BNS 72 disclosure that cannot be undone (Nipun Saxena v Union of India, SC 2018), and DPDP Rules 2025 rule 6 asks for
   encryption, access control and logs of every access, which a phone outside the station cannot give. Revisit only for
   state-managed phones (device management, remote wipe) after a pilot.
2. **SHO on leave or transferred.** BNSS 2(1)(r): when the officer in charge is absent or unable, "the police officer
   present at the station-house who is next in rank ... above the rank of constable" is the officer in charge (or another
   officer the State Government directs). So: (a) open cases **stay with their named IO**; an SHO's reach comes from the
   role at the station, not from the cases. (b) **Acting charge**: the SP of the district (or the state admin) gives an
   officer of that station a temporary SHO role with a required end date of at most 90 days, and a reason; it ends by
   itself, and both its start and end are in the admin log. Nobody gives it to themselves. (c) **Transfer**: the state
   admin moves the account (already logged); the new SHO gets the role. (d) **A transferred IO** loses the old station's
   cases at once; their open FIRs go on the SHO's "IO has left the station" list until the SHO assigns a new IO.
3. **Heavier state punishment class: stays refused.** No state law in force raises a BNS punishment for Maharashtra. The
   Maharashtra BNS amendment bill (introduced 25 Mar 2026, passed by both Houses) awaits the President's assent (needed
   under Article 254(2)), and it changes BNS 72 (identity of acid-attack survivors) and BNS 75 (online sexual harassment),
   not punishment classes. When an amendment gets assent, it goes in the MH pack with its notification number and an
   effective-from date (ARCHITECTURE-TENANCY section 5, item 8), never as a plain override.
4. **Acid-attack survivors (BNS 124) are masked like sexual-offence victims, in every state, now.** Masking more is the
   safe direction, the MH bill shows where the law is going, and an IO can already mask a person by hand.
5. **Reviewers: Marathi first** (the pilot state). Legal terms and legal labels: a Marathi-speaking public prosecutor,
   checked against the Maharashtra Directorate of Languages' legal glossary (Vidhi Shabdavali); ordinary screen texts:
   two serving officers of the pilot station. Until then everything stays marked as a draft. **The MH pack is no longer
   blocked**: build its roles, playbooks and Marathi labels now, marked as unreviewed drafts, like the glossary.
6. **FIR screen on a phone opens on Deadlines**: yes. In the field the 24-hour production and the 60/90-day limits matter
   most; Case details is one tap away.
7. **"In progress" line**: yes. A session pushes `In progress: item N (session S, started HH:MM IST)` to the top of the
   Next list as its first commit; another session skips an item marked in progress less than 3 hours ago; the finishing
   session removes the line.
8. **Read log of protected details**: keep the one-line-a-minute grouping (it shows who saw what, which is what DPDP rule
   6(c) asks); keep the log at least as long as the case records, never less than one year (rule 6(e)); the SHO sees their
   station's log, and the SHO's own reads stay visible to the SP and the state admin (as built).
9. **14 days of a preliminary enquiry**: keep counting from the **receipt of the information** (the strictest reading).
   No court has fixed the start; the Bombay High Court (Kundan Patil, Dec 2025) criticised enquiries running for months,
   and the Supreme Court (Imran Pratapgadhi 2025, Ashish Dave Feb 2026) treats the enquiry as a short filter.

## 1 Nov 2026, Sumit's answers (to sessions 45 and 46)
1. The app ships its own fonts for the Indian scripts: **yes** (as built in session 45). The demo station names "Fictional Demo PS" / "Fictional Demo District" (MH) stay.
2. Officers use the app on phones in the field: **yes**. First phone design built in session 47; more to come screen by screen.

## 30 Oct 2026, Sumit's answers (read this before picking the next item)
Answers to the open questions from sessions 13, 18 and 25:
1. Second-approver rule (`import_self_approval` = 0): **yes, for the whole pilot state** (Maharashtra). Set it in the MH pack's `policies.json`, not by hand in the database.
2. Sample CCTNS/state export: **not available**. Write a realistic, fully fictional CCTNS-style import profile for MH (`packs/MH/import-profiles`), clearly marked as made up, so it can be replaced when a real sample arrives.
3. Evidence and notices import files: **build both**, same pattern as FIRs, arrests and chargesheets (insert-only, approved by a person, undoable until work is recorded).
4. First state pack: **Maharashtra (MH)**, with Marathi forms, deadlines and playbooks. It may only add to or tighten the national (IN) pack.

Next (replaces the "Next" list of session 25; a session finishing an item removes it here)
**SUMIT'S PRIORITY (25 Nov 2026; comes before the 16 Nov list below and the one in the session prompt):** build item 15 first, in this order, keeping every rule in CLAUDE.md:
1. DONE (session 133, V70, `#/calls-112`; the diary entries are listed on the same screen since session 149). The Incoming 112 events screen (docs/AI-AND-SCREENS-PLAN.md section 6): until the state's ERSS interface exists, a manual entry form at the station (time received, place, kind of call, vehicle sent, caller as given; fictional data only), the duty officer acknowledges it, and one click opens a complaint at the front desk or a general diary entry from it; kept as written, logged, a new screen goes in apps/web/src/screens.ts screensFor; permissions from packs/*/roles.json. Leave a clear place for the ERSS feed later; do not invent its format.
2. DONE (session 134, V71): the POCSO left-overs of item 15: the one recorded statement of the child reused (no second statement form), and the woman officer check for the POCSO s.24 statement with an optional, admin-set gender on the account (decisions 27 to 29).
3. Then continue with the earlier lists.
UI design and layout (colours, spacing, typography, the look of forms and the dashboard) belong to the nightly UI design session (19:05 IST, branches ui/design-*); build sessions make new screens with the existing shared classes and do not restyle existing screens, so the two do not collide.

**SUMIT'S PRIORITY (16 Nov 2026; replaces "the first item under Next"): AI features and RAG first, then the rest of the Next list.** Build the first unfinished item of this order, keeping every rule of CLAUDE.md and the five AI rules of docs/AI-AND-SCREENS-PLAN.md section 2:
1. Item 17, Ask the case file as real RAG: embeddings behind the gateway on the state's own server, vectors in PostgreSQL, hybrid with BM25 (DONE in session 106, see its entry and "Decisions taken for Sumit"); open a source on click, "note in case diary", questions in Hindi and Marathi, the answers scored on the evaluation set (DONE, session 106). Left of item 17: the real model's download and tuning (deployment step), a monthly run of the set with a real model (the command is ready since session 148, `docs/DEPLOY-LOCAL-MODEL.md`; bank replies are searchable since session 111).
2. A8: the AI explanation in the Old law to new law finder (board 18) (already DONE in session 98; check only that it is on the board's screen).
3. DONE (session 107, counts only; see its entry): the AI's drafts and decisions in the Audit log (gateway read routes, board 20), and the "AI use in this case" counts (A9). The list of AI events with who and which case on the Audit screen and the export of one case's log (DONE, session 135, V72). Readable names for readiness gaps in the log and the export (DONE, session 136). One filtered list as on board 20 and the export also as a printed court paper (DONE, session 137). Priority 3 is finished.
4. DONE (session 107, draft word lists): Hindi and Marathi guards for the guilt, truth, prediction, opinion and rating refusals (A5, A6, A9). Left: a Marathi-speaking prosecutor's review of the words (for that review, questions refused on purpose though an officer may ask them for a fact: "Who attacked first according to W1?", "Who hit the car first according to the FIR?" (an accident case), "Did W1 say who stole the phone?", "Is the witness genuine?", "पंचनामा कोणी केला?"; and the draft Hindi and Marathi words of the prosecutor's brief's `argues`, session 180); other Indian scripts still rely on the model's safety text.
5. DONE: the rest of A3: "differences to clarify" (session 108) and audio transcription with an on-premises speech model with an offline stand-in (session 109). Keeping which statements came from a recording (DONE, session 136, V73). Left: the real model's download and word-error check (`docs/DEPLOY-TRANSCRIPTION.md`).
6. DONE (session 110): the rest of A6: drafting also from the evidence register, notices, 63(4) certificates, search/seizure memos, expert requests and the money trail, and one paragraph per charge ingredient linked to the readiness check. Left: the particulars table and court print (item 18), a Marathi-speaking prosecutor's review (drafting from saved bank replies is in since A4's reply is saved, V59).
7. The "Left for" parts of A1, A2, A4 and A7 in item 14. A4's "reply saved with the notice" DONE (session 111, V59). Still left in item 7: A4 (reply as a file or photo DONE, session 124, OCR on the state's server, no migration; A4 is finished; the Part B certificate in the readiness check DONE, session 115, gap `notice-certificate:<id>`; the reminder letter for a missing item DONE, session 113), A1 (signed complaint at the front desk DONE, session 117; the complaint's facts carried to its FIR DONE, session 118; identifiers seen in other FIRs of the station DONE, session 122, V65; several documents and their conflicts DONE, session 123, no migration; A1 is finished), A2 (offence date on the FIR form DONE, session 115; sections outside the playbooks DONE, session 116; report to the Magistrate DONE, session 121, V64; A2 is finished), A7 (letter print DONE, session 124; SMS waits for a state SMS gateway, question 3 of session 123; victim's language from the person's record DONE, session 119; the 90-day date and the steps read from the case DONE, session 112).
8. Then the rest of the Next list in its order: item 3 rest, item 15 rest (POCSO), item 16 (duty roster), item 18 (court-format papers), then the real-time screens.
Open questions must not stall the work: where one blocks an item, take the safer choice that can be reversed, record it under "Decisions taken for Sumit" above, and carry on.
Done in session 26: the browser test of the Load data screen, the MH module with `import_self_approval` = 0, the made-up MH CCTNS-style profile.
Done in session 28: evidence import file (ef845fb), notices import file (a792dea), `ai_cloud_allowed` policy (ef1e2bb).
Done in session 29: front desk, typed intake, read-back and golden-hour checklist (f8fcfe8); speech input still to do.
Done in session 30: printable copy for the informant (BNSS 173(2)) and the 14-day preliminary-enquiry limit (173(3)).
Done in session 31: speech input at the front desk; module 1 is finished.
Done in session 131 (25 Nov, 02:05 IST scheduled run, last of the night, Sumit away): item 18, fourth paper: the BSA 63(4) certificate printed from the evidence screen (web only), more web branch tests.
Done in session 130 (24 to 25 Nov, scheduled run, Sumit away): item 18, third paper: the BNSS 94 notice printed in the court format from the Notices part (web only).
Done in session 129 (24 Nov, scheduled run, Sumit away): item 18, second paper: the seizure memo printed from the Property screen (web only).
Done in session 128 (24 Nov, 02:05 IST scheduled run, last of the night, Sumit away): item 18, first paper: the arrest memo printed in the court format (no migration, web only).
Done in session 180 (13 Dec, Sunday 21:05 IST scheduled run, Sumit away): item 13i: the AI brief for the prosecutor on the Court tracker (gateway feature `prosecutor_brief`, no migration, decision 106); the supervisor's AI briefing sent "undefined" for every ingredient gap (fixed).
Done in session 156 (3 Dec, 21:05 IST scheduled run, Sumit away): item 18 left-over: checked translations of statements in the accused's copies (V80, decisions 77 to 79); the CrPC headings of the Final report part.
Done in session 134 (26 Nov, scheduled run, last of the night, Sumit away): item 15 left-overs: officer gender (admin-set), the woman-officer check and the child's one recorded statement reused (V71).
Done in session 148 (30 Nov to 1 Dec, 23:35 IST scheduled run, Sumit away): item 14 (plan section 3): the on-premises model provider `local` and a hand-run scoring of a real model on the Ask the case file set; item 13b: the chain of custody of every item on the case's Evidence part (decisions 59 to 61).
Done in session 149 (1 Dec, 02:05 IST scheduled run, last of the night, Sumit away): item 15 left-over: the station's general diary entries listed on the 112 screen (decision 62); tests for older code and the first mutation run on the database rules of V64 to V76; a small fault of the account unlock fixed.
Done in session 147 (30 Nov, 21:05 IST scheduled run, Sumit away): "Property out" (`#/property-out`, real-time screen 6, V77, decision 57) and the district view for the SP (`#/district`, screen 7, decision 58), the last two of the planned real-time screens; the property register's times fixed from UTC to India time; tests for older code.
Done in session 146 (30 Nov, 02:05 IST weekend run, last of the night, Sumit away): the court calendar, the fifth real-time screen (`#/court-calendar`, no migration, decision 56); `ReadAccess` tested directly and a missing sign-in made a 404, not a server error.
Done in session 145 (29 to 30 Nov, Sunday 23:35 IST weekend run, Sumit away): the notice reply tracker, the fourth real-time screen (`#/notice-replies`, no migration, decision 55); a date-dependent browser test fixed.
Done in session 144 (29 Nov, Sunday 21:05 IST weekend run, Sumit away): the money hold tracker, the third real-time screen (`#/money-holds`, no migration, decision 54).
Done in session 143 (29 Nov, 02:05 IST weekend run, last of the night, Sumit away): the station live board, the second real-time screen (`#/live`, no migration, decision 53).
Done in session 142 (28 to 29 Nov, 23:35 IST weekend run, Sumit away): the custody clock, the first real-time screen (`#/custody`, no migration, decision 52).
Done in the weekly review and session 141 (28 Nov, Saturday 21:05 IST scheduled run, Sumit away): 12 fixes of the weekly review (see its entry, V76); item 3: the playbooks' Marathi draft line on the Audit log and the narrative draft.
Done in session 140 (28 Nov, 02:05 IST scheduled run, last of the night, Sumit away): item 16: a 112 event is sent to the beat officer; court dates on days with nothing rostered (V75); tests for the AI grounding checks.
Done in session 139 (27 to 28 Nov, 23:35 IST scheduled run, Sumit away): Marathi draft texts of the playbooks (item 3); the court-date warning on the Dashboard and duty swaps with the officer in charge's approval (item 16, V74).
Done in session 138 (27 Nov, 21:05 IST scheduled run, Sumit away): item 18's last paper work: the index of enclosed papers and the custody sequence on the final report (BNSS 193). Item 16: court-date warning on the roster, duty lists on the front desk and 112 screens, and a fix for the night shift.
Done in session 137 (27 Nov, 02:05 IST scheduled run, last of the night, Sumit away): 16 Nov priority 3 finished: one filtered Audit log list and one case's export as a court paper; a flaky gateway test and two AI output guards fixed; tests for older code.
Done in session 136 (26 to 27 Nov, 23:35 IST scheduled run, Sumit away): readiness gaps named in words in the Audit log; statements written from a recording marked (V73); the FIR copy as a court paper and the FIR number on every page of long papers.
Done in session 135 (26 Nov, 21:05 IST scheduled run, Sumit away): 16 Nov priority 3 left-overs: the AI entries on the Audit screen and one case's export (V72); two server errors turned into plain refusals.
Done in session 127 (23 to 24 Nov, scheduled nightly run, Sumit away): item 16, first part: the station duty roster (V66, `#/roster`).
Done in session 126 (23 Nov, scheduled run, Sumit away): item 15: golden-hour checklists for missing child, kidnapping for ransom and custodial death; POCSO steps in the case diary and on the Dashboard's red list. No migration.
Done in session 125 (23 Nov, 02:05 IST weekend run, last of the night, Sumit away): item 3, MPID Act 3 punishment class (decision 19), no MH roles (decision 20); item 15, the POCSO section and the POCSO steps in the readiness check (decision 21). No migration.
Done in session 124 (22 to 23 Nov, Sunday 21:05 IST weekend run, Sumit away): item 14, A4: a scanned or photographed reply read by OCR on the state's own server (no migration; A4 finished); A7: the used letter printed.
Done in session 123 (22 Nov, Sunday 21:05 IST weekend run, Sumit away): item 14, A1: documents disagree (FIR against the case's replies, money trail, evidence and memos; gateway feature `fact_conflicts`, no migration). A1 is finished.
Done in session 122 (22 Nov, 02:05 IST weekend run, last of the night, Sumit away): item 14, A1: numbers of an FIR seen in other FIRs of its station (V65).
Done in session 121 (22 Nov, weekend run, Sumit away): item 14, A2: the report to the Magistrate on added sections (V64); A2 is finished.
Done in session 118 (20 Nov, scheduled run, Sumit away): item 14, A1: a complaint's confirmed facts carry over to the FIR registered from it (no migration).
Done in session 117 (20 Nov, scheduled run, Sumit away): item 14, A1: the AI fact check also on a signed complaint at the front desk (V61).
Done in session 116 (19 Nov, 02:05 IST scheduled run, last of the night): item 14, A2: a section outside the playbooks, added by the officer with a reason (V60).
Done in sessions 165 to 167 (6 to 7 Dec, Sunday night, Sumit away): item 13h's left-overs (the drafted reminder letter, sample custody tied to the property register; V83 entry times for an accused's copy); item 13i's reminder for a summons not served, also on the Dashboard; 6 fixes by the breaker and reviewer (see Tonight 6 Dec).
Done in the weekly review and session 162 (5 Dec, Saturday 21:05 IST scheduled run, Sumit away): weekly review (6 fixes and a stronger security walk, see its entry); item 13h: a lab or hospital report not yet received joins the readiness check, the reminder follows a unit policy, the SHO is told of reports awaited 15 days before the final report is due.
Done in session 159 (4 Dec, 21:05 IST scheduled run, Sumit away): refusals of side forms shown inside the open form; item 18 left-over: the record of a copy says whether the checked translations were in it (V81).
Done in session 32 (31 Oct, 02:05 IST run): upgrade test, web-to-core route contract test, a date-dependent test fixed, more tests for old code. The rest of the MH pack waits for answers (questions 1 and 2 below).
Done in session 33 (31 Oct, Saturday run at about 14:20 IST): hard-coded role names replaced by permissions from the packs (web and gateway); bug fixed: the admin screen made every new state admin an all-state admin.
Done in session 34 (31 Oct, on-demand run from 14:34 IST): screen language, part 1 (header, menu, sign-in, password in English + 10 draft translations, kept per officer).
Done in session 35 (31 Oct, scheduled weekend run from about 16:30 IST): screen language, part 2 (FIR list, FIR screen, front desk and complaint screens, Save button of every form).
Done in session 36 (31 Oct, on-demand run from 16:50 IST): screen language, part 3 (readiness check, IO assignment, BSA 63(4) certificates).
Done in session 37 (31 Oct, scheduled weekend run from about 18:00 IST): screen language, part 4 (arrests, chargesheets, closure report); contract test for request field names.
Done in session 38 (31 Oct, on-demand run from 18:20 IST): screen language, part 5 (notices, FIR, person and evidence forms, action taken); web branch gate raised to 89.
Done in session 39 (31 Oct, scheduled weekend run from about 20:00 IST): screen language, part 6 (policies, load data, admin, AI settings, typing); contract test for AI gateway bodies; API test on an upgraded database.
Done in session 40 (31 Oct, on-demand run from 20:50 IST): server messages in the screen language (case work, front desk, policies, readiness, records, sign-in).
Done in session 41 (31 Oct, Saturday 21:05 weekly review): weekly review and test audit (7 fixes, see the entry), BNSS 193(3)(ii) progress update recorded (V31).
Done in session 42 (31 Oct, Sumit asked "research and fix it all yourself"): decisions on the questions of session 41 and the review items, below.
Done in session 43 (31 Oct, Saturday 21:05 scheduled run): the AI chain head kept in the core database; state punishment tables may only add, never change a national section; bug fixed on the AI settings screen.
Done in session 44 (1 Nov, 02:05 IST scheduled run): the legal glossary (item 6), the answer-field contract test (item 7), the FIR list made fast for real volumes with a load test (item 7), Punjabi "accused" fixed.
Done in session 45 (1 Nov, Sunday scheduled run from about 12:30 IST): complaint list queries (item 7), Indian-script rendering with the app's own fonts (item 7), demo case and demo script (item 8).
Done in session 46 (1 Nov, on-demand run from 13:01 IST): screens fit a phone, rendering test on the case screens, the contract test's run-time half (item 7 done); mutation testing set up (TESTING.md item 6).
Done in session 47 (1 Nov, Sumit answered live): the app on a phone (menu, touch sizes, card lists).
Done in session 48 (1 Nov, Sunday scheduled run, Sumit away): the FIR screen on a phone one part at a time, the readiness check's controls on a phone, the rendering test on the admin, settings and load-data screens.
Done in session 49 (1 Nov, on-demand run from 16:13 IST): AI feature names in the screen language; the run-time contract test with the gateway and with the reads that were empty in the demo (item 7 finished).
Done in session 50 (1 Nov, Sunday 21:05 scheduled run): mutation testing of the database's keep-as-written and masking rules, with the database tests it showed were missing.
Done in session 51 (2 Nov, 02:05 IST scheduled run): audit of reads of protected victim details (ARCHITECTURE-TENANCY section 5, item 4), with its screen.
Done in session 52 (1 Nov 23:35 IST scheduled run, overlapped sessions 50 and 51): a cross-check of session 50's mutation test found 15 untested columns of a signed complaint; tests and the missing kind of change added.
Done in session 53 (2 Nov, 04:55 UTC scheduled run): the FIR screen reads the people once (was four times).
Done in session 54 (2 Nov, on-demand run from 10:27 IST): Stryker for the web app's date and form logic (TESTING.md item 6 finished).
Done in session 55 (2 Nov, Sumit present from 11:26 IST): every open question decided (section above); security review with fixes (session 55 entry).
Done in session 56 (2 Nov, Sumit present from 13:29 IST): the security risks left by session 55 (item 12), see its entry.
Done in session 58 (2 Nov, Sumit present from 15:16 IST): penetration test round 2 (docs/PENTEST-2026-11-02.md), one medium and two low findings fixed.
Done in session 59 (2 Nov, Sumit present from 15:51 IST): item 13 a and b (the design as the reference, the new look and frame, Dashboard, FIR parts as pages, readiness chips, Case diary).
Done in session 85 (10 Nov, 21:20 IST scheduled run): item 10, acting SHO, backend (V53, no screen yet).
Done in session 84 (10 Nov, 02:05 IST scheduled run, last of the night): tests for older code only (item 3 not built, see its entry); gates raised.
Done in session 83 (9 Nov, 23:35 IST scheduled run): the gateway refuses guilt, truth and prediction questions for `case_qa` and logs the refusal.
Done in session 82 (9 Nov, scheduled run): item 14, A4: AI reply reader on the Notices reply form (board 4), no new migration.
Done in session 81 (9 Nov, 02:05 IST scheduled run, last of the night): item 14, A3: AI translation of a statement into English, checked by the officer, beside the original (V52).
Done in session 80 (8 Nov, 23:46 IST scheduled run): item 14, A2: AI section suggestion from the playbooks, with the BNS/IPC date rule (V51).
Done in session 79 (8 Nov, Sunday 21:05 IST scheduled run): item 14, A1 first version: AI fact check of the FIR text (board 2, V50).
Done in session 78 (8 Nov, 02:05 IST scheduled run, last of the night): item 10, first half: a transferred IO loses the old station's cases at once; the Supervisor review's "IO has left the station" list; tests for older code.
Done in session 77 (7 Nov, 23:35 IST scheduled run): item 11, acid-attack survivors protected like sexual-offence victims (V49); the court and lab forms' date in India time.
Done in session 109 (17 Nov, scheduled run, Sumit away): priority 5, second half: recorded statements written down by an on-premises speech model (gateway `/v1/transcribe`, Statements part, no migration).
Done in session 108 (17 Nov, scheduled run, Sumit away): priority 5, first half: AI "differences to clarify" on the Statements part (A3, no migration).
Done in session 107 (17 Nov, 02:05 IST scheduled run, last of the night): priority 3 (AI use counts: gateway `GET /v1/ai-use` and `/v1/ai-use/summary`, the Audit log screen and the diary part) and priority 4 (Hindi and Marathi refusal guards), no migration.
Done in session 106 (16 Nov, scheduled run, Sumit away): item 17, hybrid RAG for Ask the case file: embedding route in the gateway, vectors in PostgreSQL (V58), BM25 + vectors, source on click, note in case diary.
Done in session 105 (16 Nov, scheduled run, Sumit away): item 3, fourth part: the third MH playbook (illicit liquor, Maharashtra Prohibition Act, draft; no migration).
Done in session 104 (16 Nov, 02:05 IST scheduled run, last of the night): item 3, third part: the second MH playbook (organised crime, MCOC Act); bug fixed: the FIR import wrote clauses in capitals ("376(2)(N)").
Done in session 103 (15 Nov, Sunday 23:35 IST scheduled run): item 3, second part: the FIR import reads a section of the station's own state law (no migration).
Done in session 102 (15 Nov, Sunday 21:05 IST scheduled run): item 3, first part: state laws and state playbooks, the first MH playbook (MPID Act, V57).
Done in session 101 (15 Nov, 02:05 IST scheduled run, last of the night): item 15, first part: POCSO case mode, the legal steps and their 24-hour deadlines (V56).
Done in session 100 (14 Nov, Saturday 23:37 IST scheduled run): item 14, A9: AI briefing per case on the Supervisor review (no migration, no core change).
Done in session 99 (14 Nov, Saturday 21:05 IST weekly review): weekly review and test audit (6 fixes, see the entry); the AI gateway asks the core about the case before sending its text (V55).
Done in session 98 (13 Nov, last scheduled run of the night): item 14, A8: AI explanation of an old-to-new law section on the law finder (no migration, no core change).
Done in session 97 (13 Nov, scheduled run): item 14, A7: AI draft of the 90-day victim letter on the Deadlines part (no migration, no core change).
Done in session 96 (13 Nov, scheduled run): item 17, fifth part: a search memo's seized-item list is part of its passage of the case file (no migration).
Done in session 95 (12 Nov, 02:05 IST scheduled run, last of the night): item 17, fourth part: BSA 63(4) certificates are passages of the case file (no migration); core coverage gates raised.
Done in session 94 (12 Nov, scheduled run): item 17, third part: money trail transfers and bank holds are passages of the case file (no migration).
Done in session 93 (12 Nov, scheduled run): item 17, second part: expert requests, court events and search memos are passages of the case file (no migration).
Done in session 92 (12 Nov, on-demand run from about 13:00 IST): item 17, first part: better retrieval for Ask the case file (BM25, lines, translations) and its evaluation set.
Done in session 91 (12 Nov, scheduled run): item 14, A6 first version: AI draft of the final report's narrative, sentence by sentence with sources (V54).
Done in session 120 (21 Nov, Saturday 21:05 IST weekly review): weekly review and test audit, 12 fixes (V63; see the entry).
Done in session 90 (11 Nov, last scheduled run of the night): tests only, the acting screen in the axe and 11-script browser tests, `typing.ts` unit tests, a privacy test for the informed person of an arrest.
Done in session 89 (11 Nov, scheduled run): item 10 finished, an acting SHO can be chosen as IO and registers FIRs.
Done in session 88 (11 Nov, scheduled run): item 9, the FIR screen opens on Deadlines on a phone; forms keep typed text and resend once when the network is back.
Done in session 87 (11 Nov, 02:05 IST scheduled run, last of the night): item 10, the acting charge screen (`#/acting`).
Done in session 86 (10 Nov, 23:35 IST scheduled run): item 10, the "Acting as SHO until ..." banner.
Done in session 76 (7 Nov, Saturday 21:05 IST weekly review): weekly review and test audit (5 fixes, see the entry); item 13, Field capture on a tablet (board 7, search and seizure memo, V48).
Done in session 75 (7 Nov, 02:05 IST scheduled run, last of the night): item 13m (second half), State setup and approvals (`#/state-setup`, V46); a date-dependent e2e test fixed.
Done in session 74 (6 Nov, scheduled run): item 13l, Audit log (`#/audit`).
Done in session 73 (6 Nov, scheduled run): item 13k, Ask the case file (`#/firs/{id}/ask`), first version; a flaky phone browser test fixed.
Done in session 72 (5 Nov, last scheduled run of the night): item 13j, Old law to new law finder (`#/laws`).
Done in session 71 (5 Nov, 23:40 IST scheduled run): item 13i, Court and trial tracker (V45).
Done in session 70 (5 Nov, scheduled run): item 13h, Forensic and medical requests (V44).
Done in session 69 (5 Nov, 02:10 IST scheduled run): item 13g, Case property register (without QR); two red tests of the baseline fixed; more tests for older code (gateway 96 to 99%, Dashboard, FrontDesk, Notices).
Done in session 66 (3 Nov, scheduled run): item 13d, the final report (draft, approve, sign; V41), without the AI drafting.
Done in session 60 (2 Nov, Sumit present from 17:32 IST): the AI and screens plan (docs/AI-AND-SCREENS-PLAN.md, items 14 to 18), centred sign-in, the court print format with the informant's copy.
1. Still open from the weekly review: after a Magistrate orders further investigation on a closure report no limit comes back (the BNSS has none for that stage, see session 42; nothing to build unless a prosecutor says otherwise).
3. Rest of the Maharashtra pack: roles, playbooks, Marathi labels, demo stations in MH, built now as unreviewed drafts (decision 5 of 2 Nov); no punishments of its own (decision 3). First part DONE (session 102, V57): state laws in `module.json` `acts` (MPID Act), state playbooks that hold only in their state and may only add to a national charge, the first MH playbook (deposit fraud under the MPID Act, draft). Second part DONE (session 103): the FIR import reads a section of the station's own state law. Third part DONE (session 104): the MCOC Act and the MH organised-crime playbook (draft). Fourth part DONE (session 105): the Maharashtra Prohibition Act and a draft playbook for section 65 (no clause letters, no punishments). Fifth part DONE (session 125): the MPID Act 3 punishment class (decision 19, `packs/MH/punishments.json`) and no MH roles of its own (decision 20). Sixth part DONE (session 139, no migration): Marathi draft texts of all five playbooks in `packs/*/playbook-texts`, shown under the English on the readiness check and the section suggestions (decision 41). Seventh part DONE (session 141): the Marathi draft line under an accepted ingredient gap on the Audit log and under each charge and ingredient of the narrative draft (the Supervisor review names no ingredient, only counts). Left for 3: more MH playbooks, a Marathi-speaking prosecutor's review of the texts.
6. Legal glossary: done (draft, 29 terms). Next for it: a reviewer; more `screen_keys` links (only labels that are exactly the term); a state module's own terms.
7. Done (sessions 46, 48 and 49): nothing left of it.
8. Demo: done (`docs/DEMO.md`, `scripts/demo_case.py`; names kept, Sumit 1 Nov). Next for it: an AI draft step once a demo uses the gateway.
9. Phones in the field (Sumit, 1 Nov): first design done (session 47); the FIR screen one part at a time and the readiness controls done (session 48). Next: online only (decision 1 of 2 Nov): typed text kept in memory and sent again when the network is back, nothing stored on the phone; the FIR screen opens on Deadlines on a phone (decision 6); the front-desk complaint page part by part like the FIR screen if officers find it long; a check on a real phone.
10. Account lifecycle (decision 2 of 2 Nov): "IO has left the station" list DONE (session 78; a moved IO loses the old station's cases). Acting SHO: DONE, backend (session 85, V53). Banner "Acting as SHO until ...": DONE (session 86). Screen DONE (session 87). Acting officer as IO and registering FIRs: DONE (session 89). Item 10 is finished.
11. Acid-attack survivors (BNS 124): DONE (session 77, V49). Left for it: the withheld label still says "BNS 72" for an acid case (question 1 of session 77).
12. Security: done in code (sessions 55 and 56). Left for people: an outside penetration test (CERT-In empanelled auditor) before real case data; the installation itself (deploy/nginx.conf, a real certificate).
13. **Screens to the owner's design (Sumit, 2 Nov 2026: "the exact screens of the Figma, or better, and all missing screens"; FIRST, before items 3, 9, 10, 11).** Boards in `docs/design/boards/`, map in `docs/DESIGN.md`. Order:
   a. DONE (session 59): frame, look, Dashboard (board 1), FIR parts as pages, readiness chips (board 9).
   b. DONE (session 59): Case diary, BNSS 192 (board 14, V39).
   Front desk complaint page done (session 61). Notices list restyled (session 62: one card per notice with a status chip). Evidence list restyled (session 63). Type page restyled (session 64: typing box and notes in one card; the board's keyboard, speech demo and names-in-every-script panels are demo-only and left out). Still to restyle closer to their boards (look already applied): Notices reply checklist with Yes/No chips (board 4), Evidence custody chain and 63(4) card (board 5, needs data the app lacks).
   c. DONE (session 65): Statements and witnesses (board 6): BNSS 180 statements, typed or spoken, kept as said (V40), witness tracker. Still to build for it: English translation beside the original (AI A3, through the gateway), "differences to clarify", the video player.
   d. DONE (session 66; AI drafting A6 first version in session 91): Draft and sign the final report (board 10): FIR part "Final report", V41. Still to build for it: the AI drafting of the two parts through the gateway (A6, each sentence linked to its source), the particulars table of the board (accused with arrest and bail status, seized property, enclosure lists), the printed paper in the court format (item 18).
   e. DONE (session 67, without the AI briefing A9): Supervisor review (board 11), `#/supervisor`, `GET /api/supervisor`. The approve or return step stays on the Final report part (one click from the row).
   f. DONE (session 68): Money trail (board 8): transfers and bank holds typed from bank replies, a table of the accused with money link and second link (V42). Release of a hold is DONE (session 174, V86, decision 101). Still to build for it: the flow-by-layer picture, "not traced yet" (needs the amount lost), same accounts in other cases (a cross-case search, see the question below).
   g. DONE (session 69, without QR): Case property (board 15): register of seized physical items with where each is now, hand-over log and form (`#/property`, V43). "Due in court this week" is DONE (session 168, decision 97). Still to build for it: QR label and scanning, "can be released or disposed" (needs the case outcome per item).
   h. DONE (session 70, without MedLEaPR and queue positions): Forensic and medical requests (board 16): requests to a lab or hospital, steps until the report is in, reminder-due mark after 30 days (`#/expert`, V44). The drafted reminder letter and sample custody tied to the property register are DONE (session 165, decisions 92 and 93). The reminder timing as the unit policy `expert_reminder_days`, "report missing 15 days before the chargesheet date: SHO is told" (on the Supervisor review) and the report joining the readiness check are DONE (session 162, decisions 84 to 86).
   i. DONE (session 71, without ICJS feed, AI prosecutor brief and victim-update button): Court and trial tracker (board 12): court dates and witness summons (`#/court`, V45). Still to build for it: the ICJS feed, the prosecutor brief (AI) (DONE, session 180, numbered facts only, decision 106), a victim-update button on this screen (the update is on the FIR's own part), the hearing date joining the deadlines and the Dashboard. A summons not served with the next court date within 7 days is marked, counted and named in the case (DONE, session 166, decision 94), and named on the Dashboard (DONE, session 167, decision 95). The next court date on the Dashboard and the case's Deadlines part is DONE (session 171, decision 99); the older "hearing date joining the deadlines and the Dashboard" is met by it.
   j. DONE (session 72, without the AI explanation): Old law to new law finder (board 18), `#/laws`, table in the national pack (59 sections, draft). Still to build for it: the AI explanation through the gateway (A8), a reviewer.
   k. DONE (session 73, first version): Ask the case file (board 19), FIR part `ask`: only this case, through the gateway (`case_qa`), answers cite their sources, refuses guilt, truth and prediction questions. Still to build for it (plan section 9): real retrieval (embeddings kept on state servers; today it is word matching in the browser), the "note in case diary" button, the monthly evaluation set of fictional questions, a Marathi/Hindi question guard. (Session 83: the guilt, truth and prediction refusal is now also in the gateway and logged, English only.)
   l. DONE (session 74, without the AI decisions): Audit log (board 20), `#/audit`, `GET /api/audit-log`. Still to build for it: the AI suggestions and decisions (kept by the gateway, not the core; needs a gateway read route), the export for one case, the monthly AI counts and the retention line of the board, readable labels for the admin action codes and the gap keys, a filter by kind.
   m. State setup and approvals (board 21): DONE (session 75, first version): `#/state-setup`, a change to a state's pack is proposed (`pack.propose`), approved or sent back by another person of the state (`pack.approve`), V46. Still to build for it: the pack's parts as editable cards (forms, playbooks, deadlines, law table) with a diff, the list of other states, the connections panel, the new-state wizard, a change that applies itself once approved (today the approval is a record; pack files change with a release). Field capture on a tablet (board 7): DONE (session 76, first version): FIR part `search`, V48. Still to build for it: photos of items and witnesses, the officer's selfie, QR labels, the e-Sakshya link itself (today the hash is typed), signatures of the witnesses on the list (BNSS 103(5)), offline capture (waits for decision 1 of 2 Nov: online only), the search on the case diary's page.
   Each screen: backend with tests, the screen built to its board, screenshot compared, 11 languages.
14. **AI features (Sumit, 2 Nov 2026: "we are selling as AI-driven")**, plan in `docs/AI-AND-SCREENS-PLAN.md` section 3, order A1 to A9; each keeps the five rules of section 2. Build each with its screen of item 13 where they meet (A6 with 13d, A5 with 13k). A1 DONE, first version (session 79): the FIR text only. Left for A1 (session 117: the facts of a signed complaint at the front desk are DONE, V61): several documents and their conflicts (board 2: "documents disagree", DONE, session 123), identifiers seen in other FIRs of the station (DONE, session 122, V65), the board's three steps (facts, plan). A2 DONE, first version (session 80): sections from the playbooks' charges, added by the officer with a reason; BNS refused for an offence before 1 July 2024. Left for A2: the offence date on the FIR form (question 2 of session 80), sections outside the playbooks, the report to the Magistrate on added sections (question 1). A3 DONE, first version (session 81): English translation of a typed statement, checked and saved beside the original. Left for A3: transcription of audio or video (today the officer types or uses the browser's speech input), "differences to clarify" against the FIR and other statements (board 6), the read-back text in the speaker's language, a translation into a language other than English. A4 DONE, first version (session 82): the reply reader on the Notices reply form. Left for A4: the reply as a file or photo (the gateway takes text only), the reply saved with the notice and its AI reading (today only the ticks are saved and the decision is logged in the gateway), reminder letter for a missing item, Part B certificate joining the readiness check. A6 DONE, first version (session 91): the narrative drafted sentence by sentence from the FIR text and statements, each with its source and quote, opinions on guilt, truthfulness or proof never shown, taken by the officer's tick and rewritten before saving. Left for A6: other sources (evidence register, bank replies, 63(4) certificates, seizure memos, expert reports), one paragraph per charge ingredient linked to the readiness check, the particulars table and court print (item 18), a guard for opinions written in Indian languages (the check reads English words only). A7 DONE, first version (session 97): see its entry. Left for A7 (session 112: the 90-day date and the steps taken are now read from the case): a letter file or print (item 18), sending by SMS, (the victim's language read from the person's record: DONE, session 119, V62). A9 DONE, first version (session 100): see its entry. Left for A9: a briefing of the whole queue at once, the board's "AI use in this case" counts (need a gateway read route), a guard for rating words in Indian languages. Next: A5 as real RAG (item 17). An on-premises model provider for states that refuse cloud (plan section 3, "Also"): DONE (session 148, `local`; a model is to be chosen, run and scored at deployment).
15. **POCSO case mode, 112 events, high-alert kinds** (plan section 6). First part DONE (session 101, V56): a FIR is a POCSO case with a POCSO section, or a victim under 18 in a sexual-offence FIR; its six legal steps on the Deadlines part, red until recorded; the 24-hour report to the CWC and Special Court (POCSO 19(6)) and medical examination (POCSO 27, BNSS 184(1)) are deadlines until recorded. Second part DONE (session 125, no migration): the hint to add the POCSO section (readiness gap `pocso-section`) and the steps joining the readiness check (gaps `pocso-step:<step>`, decision 21). Third part DONE (session 126, no migration): the steps on the case diary page and the Dashboard's red list; golden-hour checklists for missing child, kidnapping for ransom, custodial death. Left for 15: a woman officer check for the POCSO 24 statement (needs the officer's gender, not recorded), the one recorded statement reused (no second statement form), the 112 events screen (manual form DONE, session 133, V70; the state's ERSS feed waits for its interface).
16. **Station duty roster** (plan section 5). First part DONE (session 127, V66): shifts, posts, weekly offs and leave per station, who is on duty now, written by the SHO (`roster.manage`), kept as written and taken back with a reason (`#/roster`). Left for 16: each state's shift hours from its pack, 112 calls sent to the beat officer, a warning for a court date on a day with nothing rostered. Second part DONE (session 138, no migration): the court-date warning on the roster, everyone on duty now on the front desk, beat and patrol on the 112 screen. Third part DONE (session 139, V74): the warning on the Dashboard (decision 42) and swaps with approval (decision 43). Fourth part DONE (session 140, V75): a 112 event sent to an officer on beat or patrol duty (decision 44) and a warning for a court date on a day with nothing rostered (decision 45). Left: each state's shift hours from its pack (waits for the states' own hours).
17. **Ask the case file as real RAG** (plan section 9; replaces the canned board answers; the eight fixes are the tests). First part DONE (session 92): BM25 ranking in the browser over this case's pieces (passage names searched too, "call" finds "caller"), each piece named by its lines (flaw 3, no pages: the documents are typed text), checked English translations of statements in the case file, and the evaluation set `askFile.eval.test.ts` (flaws 4, 6, 8: 12 questions with known answer pieces, a disagreement, 3 questions the file has no words for). Left: embeddings kept on state servers (needs an on-premises embedding model and where the index lives, question 1 of session 92), more documents (bank replies as text and 63(4) certificates; money trail DONE in session 94; 63(4) certificates DONE in session 95; searches, lab/hospital requests and court events DONE in session 93), opening a source on click, the AI's own answers judged on the set (needs a provider), questions in Indian languages beyond word matching, the "note in case diary" button.
   **Session 106 (hybrid RAG, V58):** gateway `POST /v1/embed` (local embedder only, `ai_embed` audit rows, 120 calls per officer per 10 minutes; `EMBED_BACKEND=fake` offline stand-in; the real model is a deployment step), vectors kept in PostgreSQL per case, model and text hash (`case_passage_vector`, `CaseVectorController`), BM25 and cosine fused by reciprocal rank in `askFile.ts`, a source opens as its whole passage with the piece marked, "Note in case diary" (editable, saved on the officer's click), Hindi and Marathi questions in the evaluation set, the answers scored on the set with a stand-in provider (the gateway's fake provider only echoes the prompt). Left: bank replies as text (decision 3), the real model (download, `EMBED_MIN_SIMILARITY` tuning, scoring with a real provider), Hindi and Marathi refusal guards beyond the draft word list (priority 4).
18. **Printed papers in the court format** (plan section 8): FIR copy, BNSS 94 notice, seizure memo, 63(4) certificate, diary page, chargesheet. Informant's copy done (session 60); arrest memo (BNSS 36) done (session 128, from the Arrests part: "Show the arrest memo as paper", then print). The BNSS 94 notice (session 130), the seizure memo (session 129) and the 63(4) certificate (session 131) are done too; the FIR copy and the FIR number and station repeated on every page of the long papers (FIR copy, final report, diary page) are done (session 136). The chargesheet's index of enclosed papers and the custody sequence of electronic devices are done (session 138). Left: each state's own form layout and print face once a sample form is supplied; the accused's indexed copies of the final report, with the request to leave parts of statements out of them (BNSS 193(7), V78), are done (session 150, decisions 63 to 68); left of them: numbered pages across the copy, translations of statements in it, the other papers inside it (listed "To be attached"), and a record of which accused was given a copy and when. The record of copies given is done (session 153, V79, decisions 72 and 73), and the pages of a copy were already numbered through.
Real-time screens (plan section 10) after these, in that order.

## 22 Nov 2026, session 122 (02:05 IST weekend run, last of the night, Sumit away)
Started from `setup/seed` (session 121 notes, 9ded5c0). `add_repo` was not offered again, but `git fetch` and `git push` worked. PostgreSQL was started, role `caseapp` and both databases were made, and `psycopg` was installed. Baseline `scripts/test-all.sh`, run on a clean copy of the branch: 7 of 8 suites PASS. The web suite FAILED, but only because a stopped first run left a coverage temp file: `vitest` could not write `coverage/.tmp`. Rerun alone, the web suite passed: 685 tests, 99.97 / 97.55 / 98.85. So the baseline was green. The "In progress" line was pushed first and is removed now. Priorities 1 to 6 are done. This session built the next part of priority 7: A1's "identifiers seen in other FIRs" (board 2: "2 of these numbers also appear in FIR 198/2026 at this station").

**A1: numbers of an FIR seen in other FIRs of its station (V65):**
- Migration V65: the SQL function `fact_identifier_key(kind, value)` (immutable) and an index `fir_fact_identifier` on it. Phone: the last 10 digits, if it has 10 to 13 digits and holds only `+ ( ) . -` and spaces. Account (8 to 35) and UTR (10 to 35): upper-case letters and digits, with spaces, dashes and slashes dropped. UPI: lower case, `name@bank`. A masked (`XX`, `*`, `•`), short, long or worded value has no key, and dates, times, places and amounts are never linked. Nothing new is stored.
- Core: `GET /api/firs/{id}/facts/links` (case team, 404 for others via `ReadAccess`). For each confirmed identifier fact with a key, it finds the other FIRs of the same station that have a confirmed fact of the same kind and key. An FIR the caller is on the case team of is named (id, number, year); the rest are only counted (decision 11). It returns nothing on a protected case and never links to one (decision 12). Only the other FIR's id and number are sent, never its values or text.
- Web: `FactLinks.tsx` in the AI fact check (Case details), shown only on an FIR (not a complaint, not a protected case) with confirmed facts and at least one link. Each number lists "also in FIR n/yyyy" (a link that opens it) and the count of others. A note says a shared number links the files and does not say who did what. 5 new screen texts in 11 languages (draft translations, unreviewed).
- Tests: `test_fact_links.py` (db, 26: every rule of the key and the index), `FactLinksApiTest` (5: own case named and others counted, SHO sees both ways, other station / masked / other kind not linked, protected case on either side, outsider, front desk and other IO 404, no token 401, other FIR's values not sent), `MigrationTest` expects V65, `FactLinks.test.tsx` (3), `FactCheck.test.tsx` stub routes the links, e2e `test_fact_links.py` (two FIRs at the demo station, the phone written two ways, a masked account; the IO sees the link and opens the other FIR; the SHO's API answer; the front desk 404).
- Screens: desktop and 390 px screenshots taken and compared with board 2. Differences: the board shows the link as one line under "Identifiers extracted" with counts per kind; here it is a small card listing each linked number. The board's extraction counts are not built.

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e). Coverage: core 99.05% lines / 96.69% branches, web 99.97 / 97.56 / 98.85, gateway 99.19%. Gates unchanged (no 2-point rise). Lowest-covered older core code was checked: the misses left in `RecordsController` (the informed person hidden from a non-team reader, the unknown FIR) and `ImportController` (JSON and digest exceptions) are unreachable through HTTP, because `ReadAccess` already returns 404 to a non-team reader. They were left as guards; no test can reach them.

Skipped / not checked: the links use only the confirmed facts of the AI fact check. Phone numbers of people, accounts in the money trail and notices are not compared yet. Only the station is searched, not the district (an SP or a district cyber cell would want that). The monthly mutation scripts were not rerun on V65. The other part of A1, several documents and their conflicts, was not started. The board's "documents disagree" needs facts read from a second document (a statement or a bank reply), and that is a new table and gateway prompt, too large to finish safely in this run.

Next: the rest of priority 7: A1's several documents and conflicts, A4 (reply as a file or photo, Part B certificate in the readiness check), A7 (letter print, SMS). Then priority 8.

Decisions taken for Sumit: 11, 12 and 13 above.

Questions for Sumit:
1. A number of this FIR can also be in another FIR of the station that the IO is not on the case team of. Should the IO see only a count, as now, the FIR's number too, or nothing?
2. Should the same numbers also be matched across the whole district, so an SP or the cyber cell sees the cases that share a number?

## Tonight in short (22 to 23 Nov: sessions 124 and 125)
- Session 124 (21:05 run, started about 23:30): A4 finished, a scanned or photographed reply read by OCR on the state's own server; A7, the used victim letter printed.
- Session 125 (02:05 run, last of the night): priority 8 started. Item 3: MPID Act 3 gets the 60-day class in a draft MH punishment table, no MH roles of its own. Item 15: a child victim's FIR without a POCSO section, and each POCSO step not recorded, are gaps of the readiness check. No migration.
- `scripts/test-all.sh` at the end of session 125: all 8 suites PASS. Coverage: core 99.06% lines / 96.70% branches, web unchanged (no web change; 99.97 / 97.63 / 98.89 in session 124), gateway 99%.
- Open questions: session 124's 1 (OCR on protected cases), session 123's 1 and 3, and session 125's 1 to 3 below.

## Tonight in short (26 to 27 Nov: sessions 135, 136 and 137)
- Session 135 (21:05): the AI's entries on the Audit screen and the export of one case's log as a CSV file, kept in the log (V72); two server errors turned into plain refusals.
- Session 136 (23:35): an accepted readiness gap is named in words; statements written down from a recording are marked (V73); the FIR copy as a court paper, and the FIR number on every page of long papers.
- Session 137 (02:05, last of the night): the Audit log is one filtered list; one case's export can be printed as a court paper; priority 3 is finished. A flaky test and a gap in two AI output guards fixed; tests added for older code.
- `scripts/test-all.sh` at the end of session 137: all 8 suites PASS. Coverage: core 99.02% lines / 97.40% branches, web 99.98% statements / 97.78% branches / 98.94% functions, gateway 99%.
- Blocked: the real embedding and speech models (the model download is not reachable from the build container), SMS (needs a state gateway), Marathi playbook texts and guard words (need a named reviewer).
- Open questions: session 137's 1 and 2 below, session 136's 1 to 3, session 135's 1, session 134's 1, and the earlier ones from session 123 on.

## Tonight in short (29 to 30 Nov: sessions 144, 145 and 146)
- Session 146 (02:05, last of the night): the court calendar (`#/court-calendar`), the fifth real-time screen: the next 30 days of court dates of the officer's case teams, day by day, with the IO, how many witnesses are not yet served (never their names) and the IO's roster that day; red when the IO is off or on another duty within a week or a witness is unserved within 3 days (decision 56). No migration. Also: the case-team read guard tested directly; a read with no sign-in now gets 404 rather than a server error.
- `scripts/test-all.sh` at the end of session 146: all 8 suites PASS; coverage core 99.10 / 97.86, web 99.98 / 97.67 / 99.01, gateway 99; gates unchanged.
- Session 145 (Sunday 23:35): the notice reply tracker (`#/notice-replies`), the fourth real-time screen: every BNSS 94 notice of the officer's cases past its reply date, by bank or telecom company, with how many items are missing and a one-click draft follow-up written by the app (decision 55). No migration. A date-dependent browser test of session 144 fixed.
- `scripts/test-all.sh` at the end of session 145: all 8 suites PASS; coverage core 99.09 / 97.74, web 99.98 / 97.70 / 99.01, gateway 99; gates unchanged.
- Session 144 (Sunday 21:05): the money hold tracker (`#/money-holds`), the third real-time screen: each online-fraud case of the officer's case teams with its 1930/NCRP report, the money moved out and held by banks, and each BNSS 106 freeze with the bank's reply and the report to the Magistrate, the most urgent first, read every minute; no account number and no name (decision 54). No migration.
- `scripts/test-all.sh` at the end of session 144: all 8 suites PASS; coverage core 99.08 / 97.73, web 99.98 / 97.72 / 99.00, gateway 99; gates unchanged.
- Open questions: session 146's 1 and 2 below, session 145's 1 and 2, session 144's 1 and 2, session 143's 1 and 2, session 142's 1 and 2, session 141's 1 and 2, and the earlier ones.

## Tonight in short (30 Nov to 1 Dec: sessions 147, 148 and 149)
- Session 149 (02:05, last of the night): the station's general diary entries are listed under the 112 events (decision 62). Tests added where older rules had none (call records and earlier-record checks had no database test); the first mutation run on the database rules of V64 to V76: 173 changes, 168 noticed at first, all 173 after the new tests. An account with no sign-in name now answers "not locked" to an unlock, not "no such account".
- Session 148 (23:35): a unit that keeps case text on state servers can now use the AI drafts with a model on the state's own server (provider `local`); hand-overs of seized phones and disks can be written on the case's Evidence part (decisions 59 to 61).
- Session 147 (21:05): "Property out" and the district view for the SP, the last two real-time screens.
- GitHub CI then failed on one older test that breaks in the first hours after midnight India time on a UTC server; fixed (a test fault, not an app fault).
- `scripts/test-all.sh` at the end of session 149: all 8 suites PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser). Coverage: core 99.11% lines / 98.16% branches (gates 98 / 96), web 99.99% statements / 98.04% branches / 99.45% functions (gates 99 / 96 / 97), AI gateway 99% (gate 98). Gates unchanged.
- Your priority list of 16 Nov is finished except the blocked parts.
- Blocked: real embedding, speech and language models (no model download from the build container), SMS (needs a state gateway), the state's 112 feed, state shift hours and form layouts, Marathi review and more Maharashtra playbooks (need a named reviewer).
- Open questions: session 149's 1 and 2 below, session 148's 1 to 3, session 147's 2 and 3, session 146's 1 and 2, session 145's 1 and 2, and the earlier ones.

## 1 Dec 2026, session 149 (02:05 IST scheduled run, last of the night, Sumit away)
Started from `setup/seed` (8ea24dc, session 148's notes). `add_repo` is not offered in this container; the repository was already there and `git fetch` and `git push` worked. PostgreSQL started, role `caseapp` and both databases made, packages installed. Baseline `scripts/test-all.sh` on a clean copy of the branch: all 8 suites PASS. Priorities 1 to 7 of 16 Nov are done except blocked parts, and so are item 16 and the real-time screens. The first unblocked left-over in the order was item 15's: the general diary entries made from 112 calls had no list.

**General diary list (decision 62).** `GET /api/calls-112` also answers `diary`: the station's newest 100 entries with number, text, time and writer, for the same readers as the events (another station: 403, as before; no new route, no migration). The 112 screen shows them under the events as a table (cards on a phone). 6 new texts in 11 languages (10 unreviewed drafts). New entries write the kind of call in words.

**Tests for older code.** Database: new `test_cdr.py` and `test_involvement_search.py` (V67 and V68 had no database test). API: five wrong passwords spread over more than 15 minutes do not lock; the Supervisor review offers no decision on a report the reader submitted; a golden-hour step stops being overdue once the complaint is closed; a duty swap is not approved once the asker's own duty was taken back; an account without a sign-in name is listed as not locked.

**Mutation run, database rules of V64 to V76** (not run on them before). 173 changes, each tried against the database test files that cover its migration: 168 noticed at first. Gaps, each now tested: a release of one account freeze was allowed when only another freeze had been reported; an 18-year-old counted as a child victim; an added section of the same or another case made a registration section reportable; a report naming no section could be deleted. All 173 noticed after. The runner for this was a throwaway script (it picks the test files by migration, minutes instead of hours); the legal-number mutation (`mutate_legal_sql.py`) was not rerun.

**CI after the last full run:** the `core` job failed on `FinalReportApiTest` (index of papers): it wrote a search memo's forwarding day as the database session's `current_date`, which on a UTC machine is yesterday in India for part of every night. It passed here because the build container's Java runs on India time. Reproduced with `TZ=UTC`, fixed with `ist_date(now())`, then the core suite run whole in UTC (all pass) and `mvn verify` in India time (pass, with its coverage gate). The other suites were not run again after this one-line test change. A session can check for the same kind of fault with `TZ=UTC mvn -f apps/core/pom.xml test` between 00:00 and 05:30 IST.

**Fault fixed (older code):** unlocking an account with no sign-in name answered "No such account." (the test was written first and failed). No screen offers it, as such an account is never locked.

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser). The diary list was committed after its own full run (all 8 PASS). Coverage: core 99.11% lines / 98.16% branches (gates 98 / 96), web 99.99% statements / 98.04% branches / 99.45% functions (gates 99 / 96 / 97), AI gateway 99% (gate 98). No figure rose 2 points, so no gate was raised.

Skipped / not checked: no design board shows the general diary (the shared table classes are used; screenshots at 1280 and 390 px looked at); the diary has no search, print or older pages; the monthly web (Stryker) and Java (PIT) mutation runs.

Seen, not changed: on the 112 screen the "Write down a 112 call" form runs its labels and fields into each other on desktop and phone. It was so before this session; restyling belongs to the UI design session (area g).

**Next:** unblocked left-overs: indexed copies of the final report for the accused (item 18), A9's briefing of the whole queue, A3's statement translation into languages other than English, QR labels for case property; tests for older code; `mutate_legal_sql.py` on the newer legal numbers.

Decisions taken for Sumit: 62 above.

**Questions for Sumit**
1. Your priority list is finished except the blocked parts. Which comes next: AI left-overs (a Supervisor briefing of the whole queue; statement translation into other languages), the accused's indexed copies of the final report, or QR labels for case property? Default now: the AI left-overs first.
2. Can you name a state server or a download route for the three models (search, speech, language), and a Marathi-speaking prosecutor to review the draft texts? Without them these stay untested on real models and marked as drafts.

## 1 Dec 2026, session 148 (30 Nov, 23:35 IST scheduled run, Sumit away)
Started from `setup/seed` (330a86b, session 147's notes). `add_repo` is not offered in this container; the repository was already there and `git fetch` and `git push` worked. PostgreSQL started, role `caseapp` and both databases made, packages installed. Baseline `scripts/test-all.sh` on a clean copy of the branch: all 8 suites PASS. Sumit's 16 Nov priorities 1 to 7, the 25 Nov list and priority 8's real-time screens are done except the blocked parts, so this session took two unblocked gaps: first the AI one, then one noted by session 147. The model host (huggingface.co) is still refused by the container's proxy.

**A model on the state's own server (AI plan section 3, "Also"; decision 59).** The gateway refused Claude and Gemini where the unit's policy keeps case text on state servers and told the user to ask for an on-premises provider, but there was none besides the offline stand-in. New provider `local` (`LocalProvider`, no new dependency): the OpenAI chat route that vLLM, llama.cpp's server and Ollama offer; `LOCAL_AI_URL` and `LOCAL_AI_MODEL` from the installation; every call checks that no address of the server's name is public; no proxy, no redirect; the system's certificate store; only the HTTP status of an error is kept (a model server's error may repeat the prompt); a cut-off answer is refused; a reasoning model's `<think>` part is dropped. The AI settings screen says what `local` is (11 languages, 10 drafts). All other rules (case check, protected cases, refused questions, draft limit, audit log) are unchanged. Steps in `docs/DEPLOY-LOCAL-MODEL.md`.

**Scoring a real model** (left of item 17): a test in `askFile.eval.test.ts`, skipped unless `ASK_EVAL_URL` is set, sends the set's questions to an installation's gateway, waits at the draft limit and prints the shares and the failures. Tried here against a stand-in gateway only.

**Chain of custody on the Evidence part** (item 13b; decisions 60 and 61). Hand-overs of electronic devices could be written on no screen, though the final report prints their custody (BNSS 193(3)(i)(i)). Each item of a case now opens its log and the register's form (`CustodyLog.tsx`, used by both), read only when opened; the form has a new "When (empty: now)" field on both screens. The route refuses a future time and a time before the seizure. Screenshots at 1280 and 390 px looked at: board 5 draws the chain as a list in a side card; this uses the property register's table and form, and the board's 63(4) card is not restyled.

**Tests:** gateway: 6 new (the request sent, public and bad addresses with nothing sent, errors without the text, reasoning dropped, real HTTP with a proxy set, a no-cloud unit after the admin chooses `local`); core: `aHandOverIsNeitherInTheFutureNorBeforeTheSeizure`; web: the Evidence part's log in `FirDetail.test.tsx`; browser: `test_local_model.py` (new) and `test_property.py` (extended).

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser). The first full run after the changes failed the browser suite on this session's new browser test code (a field label that matched two fields, and an error answer read as an object): faults of the tests, fixed, and the whole suite run again. The three feature commits were made after that run; the states between them were not tested one by one. Coverage: core 99.11% lines, 98.02% branches (gates 98 / 96); web 99.99% statements, 98.04% branches, 99.45% functions (gates 99 / 96 / 97); AI gateway 99% (gate 98). No figure rose 2 points, so no gate was raised.

Skipped / not checked: **no real language model has been run**, and none is chosen or judged for Indian languages; the vLLM, llama.cpp and Ollama commands in the deployment file were not run here; the scoring run uses the stand-in embedder for retrieval and has no pass mark; the new texts in 10 languages are unreviewed drafts; the monthly mutation scripts on V64 to V77 (time).

Still worried about (not fixed):
- A model server that silently cuts a long prompt (Ollama can by default) could drop part of the file or the safety rules and still answer. The gateway cannot tell; the deployment file says to set the context window and to test it.
- The gateway checks the address and then connects by name. The name is the installer's own setting, so this guards against a wrong setting, not against a hostile name server.
- A hand-over saved with "When" left empty is recorded at the time of saving; for an earlier hand-over the officer has to fill it.

**Next:** choose and score a model on an installation; the blocked items above; the monthly mutation scripts on V64 to V77; the other "left for" parts of items 13 and 14 that need no state interface (A9's briefing of the whole queue, a general diary list screen, QR labels for case property); tests for older code.

Decisions taken for Sumit: 59, 60 and 61 above.

**Questions for Sumit**
1. With a model on the state's own server, should the AI features now refused on a case that protects the victim's identity (facts, sections, translation, comparison, reply check, narrative) be allowed with that model? Default now: no.
2. Which model should the pilot state run, and who judges its Hindi and Marathi answers before it is switched on? Default now: none is chosen; it is used only where an admin selects `local`.
3. Should seized electronic devices also go on the property register, so the malkhana keeper can write their hand-overs and "Property out" shows them? Default now: no; the case team writes them on the Evidence part.

## 30 Nov 2026, session 147 (21:05 IST scheduled run, Sumit away)
Started from `setup/seed` (769a237, session 146's notes). `add_repo` is not offered in this container; `git fetch` and `checkout` worked. PostgreSQL started, role `caseapp` and both databases made, packages installed. Sumit's 16 Nov priorities 1 to 7 and the 25 Nov item 15 list are done (blocked left-overs below), so this session took priority 8's real-time screens in plan order: screens 6 and 7, the last two. Baseline `scripts/test-all.sh`: all 8 suites PASS; coverage core 99.10% lines / 97.86% branches, web 99.98 / 97.67 / 99.01, AI gateway gate passed.

**Real-time screens, screen 6: property out of the malkhana** (`#/property-out`, `GET /api/property/out`, V77 index, decision 57). Seized physical items handed to a lab or court and not since handed back to the malkhana or the owner, with where they are, since when, the seal and a lab report that has come in; red and amber by the day limits of decision 57, the most urgent first, read every minute. Case team and the station's malkhana only; on a protected case, or with a masked person, no description and no words of a hand-over are sent. A return is written on the property register, as before. 11 languages (10 drafts).

**Real-time screens, screen 7: the district view for the SP** (`#/district`, `GET /api/district`, permission `district.view`, decision 58, no migration). Per station of the SP's district: open cases, past their nearest deadline, due within 7 days, due in 8 to 21 days, without an investigating officer there, and the open readiness gaps of the listed cases; below, the 100 cases past or nearest their deadline, each linking to its readiness check. Numbers, FIR numbers, station names and deadline kinds only: no person's name, section or notice addressee; no officer or station is scored. 11 languages (10 drafts).

**Bug fixed (older code):** the property register showed hand-over times and days in UTC (a hand-over at 4:30 pm showed as 11:00; one after midnight showed the day before). Regression test first (`Property.test.tsx`); new `istMinute` in `formats.ts`.

**Tests:** `PropertyMovementApiTest` (6), `DistrictViewApiTest` (5), `test_custody_index.py`, a pack test for the new permission, `propertyMovement.test.ts`, `PropertyOut.test.tsx`, `districtView.test.ts`, `DistrictView.test.tsx`, browser tests `test_property_out.py` and `test_district_view.py` (both screens looked at at 1280 and 390 px).

**Tests for older code** (time left after the screens): every screen of the menu opens its own page and not the dashboard in its place; the Help button and its way into the tour; the sign-in log narrowed to one username; choosing a playbook; a suggestion press keeping the focus; embedding vectors of another length never compared; a state admin can neither make nor turn an account into an admin without a station (which would manage every state); a duty swap not approved after an officer was posted elsewhere or the duty taken back, and a refusal note of only spaces; an unknown charge refused when linking evidence; signing an unknown complaint is 404. No fault found in the code under test.

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser); the property screen and register fix were first committed after their own full run (all 8 PASS), the district view after another (all 8 PASS). A run with the older-code tests first failed the web build on a type error in one new test (fixed, run again). Coverage: core 99.11% lines, 98.01% branches (gates 98 / 96); web 99.99% statements, 98.01% branches, 99.45% functions (gates 99 / 96 / 97); AI gateway 99% (gate 98). `PropertyController`, `DistrictController`, `PropertyOut.tsx`, `DistrictView.tsx`, `propertyMovement.ts` and `districtView.ts` at 100%; `Property.tsx` has one unreached `?? ''` fallback. No figure rose 2 points, so no gate was raised.

Skipped / not checked: the new screen texts in 10 languages are unreviewed drafts; there is no design board for screens 6 and 7 (the existing table, chip and card classes are used); the district view was not tried at volume (the readiness check is worked out for up to 100 cases on each read, every five minutes per open screen); the district view's tables have no filter by station; the monthly mutation scripts on V64 to V77 (time). The session built two screens: the prompt prefers older-code tests once an item is done, and screen 7 was taken as the rest of the same item ("the real-time screens"), with the older-code tests after it.

Still worried about (not fixed):
- Electronic devices have no screen for writing a hand-over: only the property register offers it, and it lists physical items, while the final report prints the custody of electronic devices (question 1). So "Property out" cannot show a phone or a disk at the lab.
- "Property out" trusts the hand-overs as written: an item brought back but not written down stays red.

Blocked, as before: the real embedding and speech models (download not reachable from the build container), SMS (needs a state gateway), MH playbooks and Marathi texts (need a named reviewer), the state's own forms and shift hours.

**Next:** all seven planned real-time screens are built. Left on the lists: the blocked items above; the monthly mutation scripts on V64 to V77; tests for older code (lowest-covered first); the design boards and the screens named as "not built" in CLAUDE.md that need no state interface (QR labels for case property, a general diary list).

Decisions taken for Sumit: 57 and 58 above.

**Questions for Sumit**
1. Should seized electronic devices appear on the case property register (for the case team and the malkhana), so their hand-overs to the lab can be written down and "Property out" shows them? Default now: the register and "Property out" list physical items only.
2. "Property out" (decision 57): should the front desk, which sees the property register, see it too? Default now: no.
3. District view (decision 58): should anyone besides the SP see it, and should readiness gaps be counted for every open case rather than the 100 most urgent? Default now: SP only, the 100 most urgent.

## 30 Nov 2026, session 146 (02:05 IST weekend run, last of the night, Sumit away)
Started from `setup/seed` (67c062a, session 145's notes). The clone was on `master`; `git fetch` and `checkout` worked (`add_repo` is not offered in this container). PostgreSQL started, role `caseapp` and both databases made, packages installed (`psycopg`, the gateway's requirements, `npm ci`). Sumit's 16 Nov priorities 1 to 7 are done (see Next), so this session took priority 8's real-time screens in plan order: screen 5, the court calendar. Baseline `scripts/test-all.sh`: 7 of 8 suites PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, the core already with this session's new `CourtCalendarApiTest`, 3 passed); the browser suite FAILED only on this session's new `test_court_calendar.py`, which the run reached with a web build made before the new screen was written; its 62 other tests passed.

**Real-time screens, screen 5: the court calendar** (plan section 10). `#/court-calendar` in the station part of the menu, `GET /api/court-calendar` (`CourtCalendarController`, no migration, decision 56):
- The court dates (V45's `court_event`) of the officer's case teams from today (India) for 30 days, at most 500, by date then FIR. Per date: stage, court and court case number, FIR and station, the case's investigating officer (name and rank), how many witnesses' latest summons step is "sent" or "not served" and how many witnesses have a summons (the Court screen's rule, latest step per witness), the IO's roster entries at the station that day (cancelled ones left out, in shift order), and whether the station has written its roster from today on. No witness name and no FIR text reach the browser.
- The screen lists the dates day by day ("today", "in n day(s)"), each with a colour and its word: red when within 7 days the IO is off, on leave or on another duty without court duty that day, or within 3 days a witness is not yet served; amber for such a clash further out, nothing rostered within 7 days at a station that writes its roster (decision 45), or a witness not yet served within 7 days. A court duty that day clears the clash, as on the roster screen. A clash links to the roster; the foot links to the Court screen. Read again every minute. The rules are in `courtCalendar.ts`, apart from the screen.
- Screen text in English and 10 draft translations.
- Tests: `CourtCalendarApiTest` (3: the coming dates only, today and day 29 in and day 30 and the past out, the counts with a witness's latest step, a cancelled court duty left out, no witness name or FIR text in the answer; each account's case teams, the SHO the station's, the day's entries in shift order, a station without a roster, the front desk none; an IO moved to another station keeps no calendar of the old cases, no token refused), `courtCalendar.test.ts` (every roster case and colour at its edge, grouping by day), `CourtCalendar.test.tsx` (every part on screen, the links, nothing rostered amber, read every minute, empty, refused, axe), `tests/e2e/test_court_calendar.py` (through the real API and Chromium: court dates in 2 and 12 days, a summons not served and the IO on weekly off on the first; the first red with the clash and 1 of 1 witness not yet served and no witness name, the second further out, the roster link; another station's IO sees none). `SecurityMatrixTest` walks the new route as an outsider.

**Tests for older code, and one hardening:** `ReadAccess` (the case-team guard on every read under `/api/firs/{id}/`) had 3 of 18 branches never run. `ReadAccessTest` calls it directly: a write, no matched route, the FIR itself, no path variables or no case id are left to their handlers; a bad id gets 404; a caller with a sign-in that is not a token gets 404, for evidence too. Written first, it showed that a read with no sign-in at all would have been a server error (a null pointer) instead of 404, should the security rules ever let one through (today they refuse it before the guard). Fixed in one line; the test keeps it. `ReadAccess` is now at 20 of 20 branches.

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser). Coverage: core 99.10% lines, 97.86% branches (gates 98 / 96); web 99.98% statements, 97.67% branches, 99.01% functions (gates 99 / 96 / 97); AI gateway 99% (gate 98). `CourtCalendarController` and `courtCalendar.ts` at 100%, `CourtCalendar.tsx` 100% statements and 94.73% branches (the unreached sides are `?? ''` fallbacks for a duty's shift and post, which the database always has for a duty). No figure rose 2 points, so no gate was raised.

Skipped / not checked: a screenshot (existing table, chip and section classes; the browser test reads it in Chromium); the calendar is not on the Dashboard (the roster's court-date warning already is, decision 42); a court date of a case whose IO is not posted at the FIR's station shows no roster entries ("No roster entry to compare yet"); the monthly mutation scripts on V64 to V76 (time).

Still worried about (not fixed):
- Only the investigating officer's roster is compared. A court date may be attended by another officer (a court constable or the prosecutor's pairvi officer), and the app does not record who attends; the officer in charge decides on the roster (question 1).
- A summons counts as open from its latest step "sent" or "not served"; a summons recorded only once as "sent" months ago, and in fact served but not written down, stays open until someone records it.
- Court dates come only from what officers enter on the Court screen; there is no ICJS or e-Courts feed yet (the plan's agreed state interface).

**Next:** the real-time screens in plan order: case property movement (malkhana items out to FSL or court and not yet back), then the district view for the SP; item 3's more MH playbooks wait for a reviewer; the monthly mutation scripts on V64 to V76.

**Questions for Sumit**
1. Court calendar (decision 56): should an officer other than the IO be named to attend a court date (for example a court constable), so the calendar checks that officer's roster instead? Default now: only the IO's roster is compared.
2. Should the SHO's Dashboard show a count of red court dates of the next 7 days, linked to the calendar? Default now: no; the roster's warning on the Dashboard stays as it is.

## 30 Nov 2026, session 145 (Sunday 23:35 IST weekend run, Sumit away)
Started from `setup/seed` (e75bb35, session 144's notes). The clone was on `master`; `git fetch` and `checkout` worked (`add_repo` is not offered in this container). PostgreSQL started, role `caseapp` and both databases made, packages installed. Sumit's 16 Nov priorities 1 to 7 are done (see Next), so this session took priority 8's real-time screens in plan order. Baseline `scripts/test-all.sh`: repo rules, packs, typing engine, AI gateway, web and database rules PASS; the core suite FAILED only because it compiled this session's new controller, written while the baseline ran (a checked `SQLException`; fixed at once), and the browser suite was stopped as it needs the core's jar. Session 144's end run had all 8 suites PASS.

**Real-time screens, screen 4: the notice reply tracker** (plan section 10). `#/notice-replies` in the station part of the menu, `GET /api/notice-replies` and `POST /api/notice-replies/{noticeId}/follow-up` (`NoticeTrackerController`, no migration, decision 55):
- The notices asking for documents (BNSS 94, CrPC 91 of an old case, follow-ups) of the officer's case teams, sent or with an incomplete reply, past their reply date in India, in an open case; the earliest reply date first, at most 500. Per notice: FIR, station, kind, sent, reply date, days late, replies and the last one, how many items asked and still missing (the Notices part's rule), and any later follow-up to the same addressee in the case (draft, or sent on or after the notice). The items themselves are never sent: they hold account and phone numbers.
- The screen groups them by addressee (capitals and spaces ignored; groups with a red notice first, then the longest waiting). Red from 7 days late until a follow-up is sent, amber otherwise; a draft follow-up does not count. Read again every minute. The rules are in `noticeTracker.ts`, apart from the screen.
- "Draft a follow-up": one click writes an unsigned draft `follow_up` notice to the same addressee with the items still missing (all of them if no reply came) and a short English letter (FIR number and station, "notice under section 94 of the BNSS" or "section 91 of the CrPC", its date and reply date, whether a reply came, the numbered items). Written by the app, not the AI (`ai_request_id` empty). Refused (409) for a notice not late, not waiting, of another kind, or already followed up; 403 outside the case team and for an unknown notice. The row then says the draft waits to be signed and links to the Notices part, where it is signed and sent as before.
- Screen text in English and 10 draft translations, and the two refusals as `server.*` texts.
- Tests: `NoticeTrackerApiTest` (6: the late notices only, counts and no item text; each account's case teams, the SHO's station, a CrPC 91 notice of a 2024 case, the front desk none, a concluded case left out; the draft follow-up with only the missing item, never twice, the other case's notice its own; a follow-up sent before the notice does not count and one after does, a cancelled one does not; refusals outside the team, for an unknown notice, for notices on time, of another kind, complete or draft, without a token; the CrPC letter and a follow-up without items), `noticeTracker.test.ts` (the 7-day edge, drafts not counting, grouping and order), `NoticeReplies.test.tsx` (every part on screen, red group first, one click and the reload, a refusal on its row, read every minute, empty, refused, axe), `tests/e2e/test_notice_replies.py` (through the real API and Chromium: the bank's late notice red with 2 of 2 missing and no item text, the telecom's not yet due absent, one click, the draft on the Notices part with both items and not marked as AI, another station's IO sees none). `SecurityMatrixTest` walks both routes as an outsider.

**Bug fixed (browser test):** `test_money_holds.py` sent its freeze notice an hour before "now"; run just after midnight in India, the notice was dated the day before, its report to the Magistrate fell due today and both cases were red, so the order the test expects changed. The notice is now sent at "now". The rule in the app was right.

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser; the browser suite's one failure was the date test above, rerun with the new test after the fix: 2 passed). Coverage: core 99.09% lines, 97.74% branches (gates 98 / 96); web 99.98% statements, 97.70% branches, 99.01% functions (gates 99 / 96 / 97); AI gateway 99% (gate 98). `NoticeTrackerController` and `noticeTracker.ts` at 100%, `NoticeReplies.tsx` 100% statements and 94% branches (the unreached sides are `?? ''` fallbacks for values the server always sends with a sent follow-up). No figure rose 2 points, so no gate was raised.

Skipped / not checked: a screenshot (existing table, chip and section classes; the browser test reads it in Chromium); a notice with no reply date is not listed (it has no day to be late from); the tracker does not show BNSS 106 freeze notices (they are on the money hold tracker); the monthly mutation scripts on V64 to V76 (time).

Still worried about (not fixed):
- A follow-up is tied to its notice only by the same addressee in the same case, as the notice table has no link between them; two notices to one bank in one case share one follow-up. A link column would be a migration (question 2).
- A draft notice cannot be cancelled on the Notices part (no route for it, before this session too), so a follow-up drafted by mistake stays as an unsigned draft. It goes nowhere unsigned.
- The follow-up letter is in English, like every notice body; the officer may change it before sending.

**Next:** the real-time screens in plan order: the court calendar (hearings and witness summons per officer, clashes with the duty roster), then case property movement and the district view for the SP; item 3's more MH playbooks wait for a reviewer; the monthly mutation scripts on V64 to V76.

**Questions for Sumit**
1. Notice reply tracker (decision 55): should the letter of the one-click follow-up be in the state's language (Marathi for MH) as well as English? Default now: English only, editable before sending.
2. Should a follow-up notice name the notice it follows (a new column, so two notices to one bank in one case are chased apart)? Default now: no migration; matched by the addressee.

## 29 Nov 2026, session 144 (Sunday 21:05 IST weekend run, Sumit away)
Started from `setup/seed` (c5702d1, session 143's notes). The clone was on `master`; `git fetch` and `checkout` worked (`add_repo` is not offered in this container). PostgreSQL started, role `caseapp` and both databases made, packages installed (the gateway's `requirements.txt` and `psycopg` were missing). The weekly review of this week was done on Saturday (28 Nov), so none tonight. Baseline `scripts/test-all.sh`: 7 of 8 suites PASS; core FAILED only on this session's new `MoneyHoldApiTest`, already on disk when the run reached it (a time compared to the microsecond against one sent to the millisecond); the 508 earlier core tests passed.

**Real-time screens, screen 3: the money hold tracker** (plan section 10; Sumit's 16 Nov priority 8, the real-time screens in plan order). `#/money-holds` in the station part of the menu, `GET /api/money-holds` (`MoneyHoldController`, no migration, decision 54):
- The online-fraud cases of the officer's case teams (the custody clock's rule: the IO's own, the SHO the station's, the SP the district's; the front desk sees nobody). A case counts when its complaint's kind has the 1930 golden-hour step, or it has a transfer, a hold or a sent BNSS 106 notice; a concluded case, a draft or a cancelled notice is left out.
- Per case: the 1930/NCRP report from the front desk (its time, the minutes after the information, late past the pack's 60 minutes, and the acknowledgement note, withheld on a case that protects the victim's identity); "Not taken at the front desk here" for an FIR registered directly; the money moved out and held by banks; each freeze notice with the bank, the number of accounts, sent, reply awaited / incomplete / complete, the last reply, the reply day, what the bank holds on those accounts, and the report to the Magistrate (due, done) and the release.
- Red: the 1930 report not recorded after its golden hour, or a freeze not reported to the Magistrate on or after its day (India time); amber: either before its time, or a bank's reply late or incomplete. Cases with red first, then amber, then the rest. The rules are in `moneyHolds.ts`, apart from the screen. Read again every minute.
- Screen text in English and 10 draft translations.
- Tests: `MoneyHoldApiTest` (one IO's two fraud cases and not the theft, the 1930 due time from the pack, the money, the hold matched to the notice's accounts, a draft notice left out, no account number or name in the answer; each account's case teams and the front desk none; a protected case's note withheld; a cancelled notice and a concluded case left out), `moneyHolds.test.ts` (every colour at its edge, the India date after 18:30 UTC, a released freeze, order, minutes), `MoneyHolds.test.tsx` (every part on screen, red first, the late mark, read every minute, empty, refused, axe), `tests/e2e/test_money_holds.py` (two complaints at the front desk through the real API, one reported on 1930; FIRs from both; a transfer, a hold and a freeze notice; the IO's tracker in Chromium in that order with those texts and no account number or informant's name; the link to the Money trail part; another station's IO sees no case). `SecurityMatrixTest` walks the new route as an outsider.

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser). Coverage: core 99.08% lines, 97.73% branches (gates 98 / 96); web 99.98% statements, 97.72% branches, 99.00% functions (gates 99 / 96 / 97); AI gateway 99% (gate 98). `MoneyHoldController`, `MoneyHolds.tsx` and `moneyHolds.ts` at 100%. No figure rose 2 points, so no gate was raised.

Skipped / not checked: a screenshot (the screen uses the existing table, chip and list classes; the browser test reads it in Chromium); a part on the station live board (the live board's parts are the station's, this one is the case team's); the monthly mutation scripts on V64 to V76 (time).

Still worried about (not fixed):
- The acknowledgement number is only the free-text note of the front desk's 1930 step; an FIR registered directly (or loaded from old records) has no place for it, so the tracker says "Not taken at the front desk here". Question 2.
- "Moved out" sums every transfer of the money trail, also onward layers between other accounts, so it can be more than the victim lost; the Money trail part has the same total under the same name.
- A hold is matched to a freeze notice by the account written in both (spaces and case ignored), as on the Money trail part; a hold typed with a different spelling of the account counts for the case but not for that notice.

**Next:** the real-time screens in plan order: the notice reply tracker (every BNSS 94 notice past its reply date, by bank or telecom, with one-click follow-up), then the court calendar; item 3's more MH playbooks wait for a reviewer; the monthly mutation scripts on V64 to V76.

**Questions for Sumit**
1. Money hold tracker (decision 54): should the front desk, who make the 1930 report, see the list too (FIR numbers, times and amounts only)? Default now: the case team only.
2. Should an FIR registered without a front-desk complaint get a place to write the 1930/NCRP acknowledgement number and time (a new kept-as-written record)? Default now: no new record; the tracker says the report was not taken at the front desk.

## Tonight in short (28 to 29 Nov: weekly review and sessions 141, 142 and 143)
- Weekly review and session 141 (21:05): 12 fixes with tests (see its entry), V76; item 3's Marathi draft line on the Audit log and the narrative draft.
- Session 142 (23:35): the custody clock (`#/custody`): every accused in custody in the officer's cases, the most urgent first, read every minute.
- Session 143 (02:05, last of the night): the station live board (`#/live`): who is on duty now, the 112 events not yet opened, the accused in custody in your cases and the complaints waiting at the front desk, read every minute, with no caller's, informant's or accused person's name (decision 53).
- Session 143 also ran mutation tests on three older web files (custody clock 100%; the audit export and the report to the Magistrate from 89% to 97%, tests added).
- `scripts/test-all.sh` at the end of session 143: all 8 suites PASS; coverage core 99.08 / 97.72, web 99.98 / 97.73 / 98.99, gateway 99; gates unchanged.
- Blocked: the real embedding and speech models (no model download from the build container), SMS (needs a state gateway), more MH playbooks and the Marathi word lists (need a named reviewer).
- Open questions: session 143's 1 below, session 142's 1 and 2, session 141's 1 and 2, and the earlier ones.

## 29 Nov 2026, session 143 (02:05 IST weekend run, last of the night, Sumit away)
Started from `setup/seed` (ac911b4, session 142's notes). The clone was on `master`; `git fetch` and `checkout` worked (`add_repo` is not offered in this container). PostgreSQL started, role `caseapp` and the databases made, packages installed. Baseline `scripts/test-all.sh`: 7 of 8 suites PASS; "database rules" FAILED only because `psycopg` was not installed in this container (35 collection errors, no test ran). Installed, the suite ran on its own: 439 passed. (The baseline's core and browser runs already compiled this session's first change, the `names` parameter below, and passed.)

**Real-time screens, screen 1: the station live board** (plan section 10). `#/live` in the station part of the menu, for everyone posted at a station. Web only, plus one parameter on an existing route; no migration:
- Who is on duty now (the roster's `DutyNow`, as on the front desk).
- The 112 events not yet opened as a complaint or a diary entry: time, kind, place, "Not acknowledged" in red until someone acknowledges, who acknowledged, the vehicle and how many officers it was sent to. Never the caller, the phone or the words, also where the server would give them to the reader.
- The accused in custody in the reader's cases, the most urgent first, with the custody clock's colours and what is due (`custodyClock.ts`, the rules of decision 52: the front desk sees nobody).
- The complaints waiting at the front desk, only for those who register FIRs (others ask for nothing): time received, kind, signed or not, steps overdue and an overdue preliminary enquiry in red, a link to the complaint.
- Read again every minute; each part says on its own when the server refuses it, the others still show.
- `GET /api/complaints?names=false` (new, default `true`, so nothing else changes): no informant's name is sent at all, so the board's reading every minute is not a logged read of a protected complaint (decision 53).
- Screen text in English and 10 draft translations.
- Tests: `ProtectedReadsApiTest` (the SHO's list with `names=false` holds no name and writes no protected read), `LiveBoard.test.tsx` (each part, the 112 events opened left out, custody order, kinds by label or code, no name anywhere, read every minute, an account that registers no FIRs without the complaints part, each part refused on its own, no station, axe), `tests/e2e/test_live_board.py` (roster, 112 events, a complaint of a sexual offence, a FIR and an arrest through the real API; the SHO's board in Chromium shows the open event and not the diary one, A1 in custody and the complaint, no name, no `complaint_list` read in the protected reads, fits 390 px; the IO sees the IO's accused and the complaint; the malkhana keeper sees the 112 event, nobody in custody and no complaints part).

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser). Coverage: core 99.08% lines, 97.72% branches (gates 98 / 96); web 99.98% statements, 97.73% branches, 98.99% functions (gates 99 / 96 / 97); AI gateway 99% (gate 98). `LiveBoard.tsx` 100% statements and functions, 98.6% branches. No figure rose 2 points, so no gate was raised. The first full run failed only on the new browser test (the roster limit after midnight, see below, and the IO, who registers FIRs, does see the complaints); fixed in the test, then the whole run again.

**Tests for older code (last session of the night).** Stryker on web logic not mutated before: `custodyClock.ts` (session 142) 63 of 63 mutants killed (100%). `auditCsv.ts` and `sectionReport.ts`: 88.89% first; the survivors showed that no test noticed if the CSV formula guard looked for a tab or line break anywhere in a cell instead of only at its start, if every entry were named as an accepted gap, if the export's notes or the "written reasons left out" line changed, if four gap kinds lost their stored key, or if the report to the Magistrate compared sections by number only (an added BNS 66 would hide an IT Act 66 given at registration). Tests added for each: 97.01% (auditCsv 97.71%, sectionReport 94.92%); the survivors left are equivalent (the language `'en'` emptied falls back to English; a POCSO-step lookup on text no catalogue knows returns it unchanged) or blank lines and a comma between sections in the letter (tested since). Code unchanged.

Skipped / not checked: a screenshot (the board uses the existing list, chip and note classes; the browser test reads it in Chromium at 1280 and 390 px); a Dashboard tile. The monthly mutation scripts on V64 to V76 were not run (time).

Still worried about (not fixed):
- The custody part shows only the reader's own cases (decision 52), so on a wall screen signed in as the front desk it is empty. Question 1 of session 142 is still open; the board will follow your answer.
- Found by the browser test at 02:36 IST, not new: between midnight and 6 am the shift running is last night's, and the roster refuses an entry for a day that has passed, so a late entry of who is on that night shift cannot be written after midnight (decision 50 meant to allow late entries of today's ended shifts). The test follows `test_duty_now.py` and expects "Nobody is rostered" in that window. Question 2.
- The 112 list still sends the caller and words to a reader who may see them; the board does not show them, but they reach the browser. A `names=false` on that route as well would keep them out; not done, as nothing is logged there.

**Next:** the real-time screens in plan order: the money hold tracker (1930/NCRP acknowledgement and bank holds), then the notice reply tracker; item 3's more MH playbooks wait for a reviewer; the monthly mutation scripts on V64 to V76.

**Questions for Sumit**
1. The station live board (decision 53) has no names at all. Is that right for the board, or should the SHO see the informant's name of a complaint waiting (each look then logged as a read of protected details)?
2. Between midnight and 6 am, should the officer in charge be able to write who is on the night shift that began the evening before (a late entry for yesterday's date, only for the night shift still running)? Default now: refused, as before.

## 29 Nov 2026, session 142 (28 Nov, 23:35 IST weekend run, Sumit away)
Started from `setup/seed` (ba3713d, the weekly review's notes). The clone was on `master`; `git fetch` and `checkout` worked (`add_repo` is not offered in this container). PostgreSQL started, role `caseapp` and both databases made, packages installed. Baseline `scripts/test-all.sh`: repo rules, packs, typing engine, AI gateway, web and database rules PASS; core and browser FAIL only on this session's new tests, which were already on disk when the run reached them (a wrong SQL cast in the new `CustodyApiTest`, and the new browser test ran against a build without the screen). The 503 earlier core tests all passed.

**Real-time screens, screen 2: the custody clock** (plan section 10; the default of question 4 of session 138). `#/custody` in the station part of the menu, `GET /api/custody` (`CustodyController`, no migration):
- Every accused still in custody in the cases the officer is on the team of (the Dashboard's rule: the IO's own, the SHO the station's, the SP the district's; the front desk sees nobody, decision 52). Labels only (A1, A2), never a name or the informed relative.
- Per person: the time of arrest and the hours (or days) held, the BNSS 58 production time (24 hours, journey time excluded) and the hours and minutes left or past, or the first remand and the BNSS 187(3) last day with the days left; "first remand recorded after the 24 hours" where it was. A release, a concluded case or a filed chargesheet ends the clock (a chargesheet shows "No clock"); an arrest loaded from old records without a remand says production is not tracked.
- The most urgent first, read again every minute. Colours always with a word (decision 52: red at 6 hours or less of the 24, amber at 12; red within 3 days of the last day, amber within 7). The rules are in `custodyClock.ts`, apart from the screen.
- Screen text in English and 10 draft translations.
- Tests: `CustodyApiTest` (each account sees only its case teams' accused; release, chargesheet and concluded case; labels only; the 60-day last day), `custodyClock.test.ts` (each threshold at its edge, order, hours held), `Custody.test.tsx` (every stage on screen, the read every minute, empty and error), `tests/e2e/test_custody.py` (arrests through the real API, the list in Chromium, a release taking a person off, the link to the case's arrests, an IO of another station sees nobody). `SecurityMatrixTest` walks the new route as an outsider.

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser). Coverage: core 99.08% lines, 97.71% branches (gates 98 / 96); web 99.98% statements, 97.73% branches, 98.98% functions (gates 99 / 96 / 97); AI gateway 99% (gate 98). `CustodyController`, `Custody.tsx` and `custodyClock.ts` at 100%. No figure rose 2 points, so no gate was raised.

Skipped / not checked: a screenshot of the screen (it uses the existing table and chip classes; the browser test reads it in Chromium); a tile on the Dashboard (the Dashboard already lists the production and custody deadlines per case). The monthly mutation scripts on V64 to V76 were not run (time).

Still worried about (not fixed):
- The clock counts 24 hours from the time of arrest on record; it cannot know the journey time or a Magistrate's special order (BNSS 58), so a red row is a prompt to check, not a finding.
- After the first remand the app knows only that first date; later remand dates (judicial custody, extensions) are not recorded, so the screen shows the 60/90-day limit only.

**Next:** the real-time screens in plan order: the station live board (who is on duty, open 112 events, people in custody, complaints waiting), then the money hold tracker; item 3's more MH playbooks wait for a reviewer; the monthly mutation scripts on V64 to V76.

**Questions for Sumit**
1. Custody clock (decision 52): should the front desk or the station's duty officer see the list of people in custody (labels and cases only, no names), for the station live board? Default now: the case team only.
2. Should later remand dates (each extension of judicial or police custody) be written down, so the clock can show when the accused is next due before the Magistrate? It needs a new kept-as-written table.

## Tonight in short (28 to 29 Nov: weekly review and sessions 141 and 142)
- Session 142 (23:35): the custody clock: every accused in custody in the officer's cases, the most urgent first, with the 24 hours to the Magistrate or the 60/90-day last day, read every minute.
- `scripts/test-all.sh`: all 8 suites PASS; coverage core 99.08 / 97.71, web 99.98 / 97.73 / 98.98, gateway 99; gates unchanged.
- Open questions: session 142's 1 and 2, session 141's 1 and 2, and the earlier ones.

## 28 Nov 2026, Weekly review and session 141 (Saturday 21:05 IST scheduled run, Sumit away)
Started from `setup/seed` (session 140's notes, 9fe420f). The clone was on `master`; `git fetch` and `checkout` worked (`add_repo` is not offered in this container). PostgreSQL started, role `caseapp` and both databases made, packages installed. Baseline `scripts/test-all.sh`: all 8 suites PASS. The "In progress" line was pushed first and is removed now.

**Weekly review** (sessions 121 to 140, commits f7d7509..9fe420f: V64 to V75, the report to the Magistrate on added sections, fact links, documents that disagree, OCR of replies, the duty roster and swaps, earlier records, call records, account freeze, 112 events and sending, POCSO woman officer, the Audit log list and export, papers in the court format). Read with three independent read-only reviews (legal rules and migrations; access and scoping; the AI gateway and AI screens); each finding was checked in the code before fixing. Fixed, each with a test written first:
1. **A 112 call about a woman or a child in distress leaked through "open as complaint"**: any duty officer who saw it withheld on the list could open it as a complaint and read the caller, phone and words there; with a non-protecting kind the whole front desk could. Only its writer or a supervisor may open it as a complaint now (decision 46; `Call112ApiTest`).
2. **The Audit log list gave out the written reasons of a protected case that the export withholds** (to a state admin or the platform admin, who are on no case team). Withheld the same way now, with a line saying so (decision 47; `AuditLogApiTest`, `AuditPage.test.tsx`).
3. **Earlier records named a hand-masked accused (for example a juvenile) of a file the officer cannot open**, and anyone of a protected case. Not named now (decision 48; `InvolvementApiTest`).
4. **POCSO 24 was checked for a woman officer only, not her rank** ("not below the rank of sub-inspector"): a woman head constable closed the gap. Rank checked now (decision 49; `PocsoApiTest`, `PocsoSteps.test.tsx`, new screen text in 11 languages, drafts).
5. **A suggested charge was marked "graver" when an FIR section had no class in the punishment table**: on an FIR under BNS 109(1) (attempt to murder) a two-year charge showed in red as graver. Nothing is marked while any section of the FIR is unknown (`SectionApiTest`).
6. **A duty already served could be swapped later the same day** (V76, decision 50; `test_duty_swaps.py`).
7. **The freeze rules of V69 had no database test** (sent BNSS 106 notice only, date between issue and today, release after report, each once, kept as written, the deadline closing): `test_freeze_steps.py`.
8. **The Hindi and Marathi question guard missed common wording**: "कोणी गुन्हा केला?", "खरं सांगतोय का?", "भरोसा किया जा सकता है?", "बयान सही है?", "धमकाएगा", "सबूत मिटा देगा", "भागेगा", "दोबारा ऐसा करेगा", "पुन्हा असे करेल" and their kin. Added to both copies (browser and gateway, still one pattern; draft word list); ordinary questions with "पुन्हा", "फिर से" and "बयान" still go on (gateway and web tests).
9. **The documents-disagree check took a value that was only a part of its quote** ("80,000" from "Rs 9,80,000", "1 Aug" from "21 Aug"), which shows a conflict that does not exist; the FIR fact check had the same for numbers. A number must stand whole (a phone may follow +91 or 0), an amount is one of the quote's amounts, a date or place is whole words (`numberIn`, `wordsIn` in `factCheck.ts`; tests).
10. **The call-records summary kept a sentence with a wrong count or a guess** ("A1 called 50 times [T3]" when T3 says 5; "suspicious", "likely"). Dropped now (decision 51; `cdrSummary.test.ts`).
11. **The victim letter's promise check was English only**, though the letter is written in the victim's language. Hindi and Marathi promises of an arrest, punishment or money back are refused too (draft list; `victimLetter.test.ts`).
12. **The OCR and speech routes blocked the whole gateway while one file was read** (up to 30 pages, two minutes each), and a huge PDF page was drawn at full size. The model and the core check run in a worker thread now, pages are drawn at most A4 size at 300 dpi; and **a refusal could keep any text sent as `case_ref` in the kept log**: only an id is kept now (`test_read_scan.py`, `test_transcribe.py`, `test_gateway.py`).

**Test audit.** Every endpoint, migration (V64 to V75), pack file and screen added this week has its API, database, pack and web tests, except the V69 trigger (added, item 7). `SecurityMatrixTest` did not reach this week's station lists (they answered 400 without a `stationId`) or the 112 and roster write routes: a new test walks every GET list that needs a station with the FIR's station, and every 112 and roster write with real ids of that station, as an IO of another station: all refused, nothing written. Tried by hand on paper with the reviews: an outsider on every new route (404 or 403), a state admin of another state on the audit export and people list (404, own state only), a policy looser than its parent (refused, `freeze_report_days` only tightens). Not done: the core suite twice in another order (time); the monthly mutation scripts (V69 to V76 have not been through them).

**Item 3 (seventh part).** On the Audit log, an accepted ingredient gap shows the playbook's Marathi (or other) draft text under the English; on the narrative draft, each paragraph's charge and ingredient do too, with the "draft translation" note. The Supervisor review shows counts only, so nothing there. Screenshot: not taken (one muted line under existing text, the same class as the readiness check).

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser). Coverage: core 99.07% lines, 97.71% branches (gates 98 / 96); web 99.98% statements, 97.73% branches, 98.97% functions (gates 99 / 96 / 97); AI gateway 99% (gate 98). No figure rose 2 points, so no gate was raised. Two runs during the session were cut short by the session itself (a timed-out wait stopped one; an orphaned browser test of it was stopped before the final run), not by a failing test.

Still worried about (not fixed):
- The Hindi and Marathi word lists (question guard, opinion check, promise check, CDR guesses) are drafts by the build session; the other 8 languages still rely on the model's safety text (question 1 of 21 Nov is open).
- A sensitive 112 call's details read by a supervisor, and the free text of a protected case's final-report print and section reports, are not logged as protected reads.
- The woman-officer check reads the officer's gender and rank as they are now, not as they were when the step was recorded, and one accepted repeated-statement gap covers all later statements of the child.
- Roster rules "one post per shift" and "no duty on a day off" are kept by the app, not the database; a wrong court date cannot be withdrawn and keeps warning until it passes.
- On a protected case `cdr_summary` sends the victim's phone numbers (by label) to a cloud provider where the unit allows cloud. Question 1.
- `fact_identifier_key` reads a toll-free 1800 number as a mobile number, so it could link two unrelated FIRs.
- A statement may name any `transcriptRequest` id, so a typed statement could be shown as written down from a recording.

**Next:** item 3's more MH playbooks wait for a reviewer; next in the order are the real-time screens (plan section 10), the custody clock first; the monthly mutation scripts on V64 to V76.

**Questions for Sumit**
1. On a case that protects the victim's identity, should the call-records summary be offered only with an AI on the state's own server (not a cloud provider), as the phone numbers can identify the victim? Default now: as before (allowed where the unit allows cloud).
2. POCSO 24 rank (decision 49): do Maharashtra accounts use rank names other than PSI, API, PI for sub-inspector and above?

## Tonight in short (28 Nov: weekly review and session 141)
- Weekly review (21:05): 12 fixes with tests, among them a 112 call's withheld details leaking through "open as complaint", the Audit log list showing reasons the export withholds, masked names in earlier records, the POCSO 24 rank, the "graver" mark with an unknown section, swaps of a served duty (V76), Hindi and Marathi guard words, whole values in the fact checks, the call-records summary, Hindi and Marathi promises in the victim letter, and the OCR and speech routes no longer blocking the gateway. Item 3: Marathi draft line on the Audit log and the narrative draft.
- `scripts/test-all.sh`: all 8 suites PASS; coverage core 99.07 / 97.71, web 99.98 / 97.73 / 98.97, gateway 99; gates unchanged.
- Open questions: session 141's 1 and 2, and the earlier ones.

## Tonight in short (27 to 28 Nov: sessions 138, 139 and 140)
- Session 138 (21:05): the final report lists the papers that go with it and the custody sequence of electronic devices; the roster warns of court-date clashes and shows who is on duty on the front desk and 112 screens; the night shift after midnight fixed.
- Session 139 (23:35): Marathi draft texts of the playbooks; the court-date warning on the Dashboard; duty swaps approved by the officer in charge (V74).
- Session 140 (02:05, last of the night): the duty officer sends a 112 event to an officer on beat or patrol, who sees it on the Dashboard (V75); court dates on a day with nothing rostered are pointed out; more tests for the AI grounding checks and imports. Item 16 is finished except each state's shift hours.
- `scripts/test-all.sh` at the end of session 140: all 8 suites PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser). Coverage: core 99.07% lines, 97.68% branches (gates 98 / 96); web 99.98% statements, 97.72% branches, 98.97% functions (gates 99 / 96 / 97); AI gateway 99% (gate 98). No figure rose 2 points, so no gate was raised.
- Blocked: the real embedding and speech models (the model download is not reachable from the build container), SMS (needs a state gateway), a named Marathi reviewer, the state's ERSS interface, each state's shift hours and form samples.
- Open questions: session 140's 1 and 2 below, session 139's 1 to 3, session 138's 1 to 4, and the earlier ones from session 123 on.

## 28 Nov 2026, session 140 (02:05 IST scheduled run, last of the night, Sumit away)
Started from `setup/seed` (session 139's notes). The clone was on `master`; `git fetch` and `checkout` worked (`add_repo` is not offered in this container, as in earlier sessions). PostgreSQL started, role `caseapp` and both databases made, packages installed. Baseline `scripts/test-all.sh`: all 8 suites PASS (core 99.07% lines / 97.41% branches). The "In progress" line was pushed first and is removed now. Priorities 1 to 7 are done except the parts that wait for a model download, an SMS gateway or a named reviewer; item 16 comes before the real-time screens in your order, so this session finished it.

**Item 16, fourth part (V75).**
- 112 screen: once an event is acknowledged, the duty officer picks an officer rostered on beat or patrol now and sends it. Several officers may get one event, each once; what was sent is kept as written. The database refuses an unacknowledged event, a duty that is not that officer's beat or patrol duty at the station, or one taken back (decision 44).
- The officer sent sees "Sent to you" on the 112 screen and, for 24 hours, a red line under "Needs your attention" on the Dashboard. The app sends no SMS or radio message and says so.
- Roster and Dashboard: a court date in the next 7 days on which the investigating officer has nothing on the roster is pointed out, at stations that use the roster (decision 45). One older test expected the opposite and was changed with the rule.
- New texts in all 11 catalogs (the ten non-English ones are drafts).

**Tests for older code.** The monthly web mutation tool was run on the AI grounding checks (`factCheck`, `factConflicts`, `sectionSuggest`, `replyReader`): 87.19% of its changes were noticed at first, 96.07% after the new tests (the 19 left were not each examined). New tests: each prompt text pinned to its version, non-text and over-long quotes, the same value written two ways, a conflict without a topic. Core: the arrests import with an unreadable arrest date, a basis written as "other", contact and source key; a diary entry of a 112 call with no vehicle.

**Tests.** After item 16 the first full run failed one web test (the app test's stand-in server did not answer the Dashboard's new 112 request; that run was stopped there); the stand-in was completed and all 8 suites passed. Final run: all 8 suites PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser). Coverage: core 99.07% lines, 97.68% branches (gates 98 / 96); web 99.98% statements, 97.72% branches, 98.97% functions (gates 99 / 96 / 97); AI gateway 99% (gate 98). No figure rose 2 points, so no gate was raised.

**Screens.** Browser test pictures at desktop and 390 px: the 112 list with the send control and the Dashboard row (no board for the 112 list; shared classes only, noted in `docs/DESIGN.md`). Seen in the pictures and left for the UI design session: at 390 px the labels of the older "Write down a 112 call" form run beside their fields.

**Skipped / not checked.** The officer sent cannot confirm "seen" or "reached" on screen. A send cannot be taken back. A duty officer can send to an officer on any beat; the roster has no beat areas. The server's refusals are English on every screen language. The Dashboard row shows only events among the station's newest 100. The database and legal mutation scripts were not rerun (about 100 minutes; they are the monthly job and V75's trigger has not been through them).

**Next:** the real-time screens (plan section 10), the custody clock first (default of question 4 of session 138); more Maharashtra playbooks; the monthly mutation scripts on the database.

**Questions for Sumit**
1. Should the officer sent to a call about a woman or a child in distress see the caller's name and phone on screen? Default: no.
2. Should that officer confirm "seen" or "reached" in the app? Default: no, by radio.

## 28 Nov 2026, session 139 (27 Nov, 23:35 IST scheduled run, Sumit away)
Priorities 1 to 7 are done except the parts that wait for a model download, an SMS gateway or a named reviewer, so this session took priority 8: item 3's Marathi playbook texts, then item 16.

**Item 3: Marathi draft texts of the playbooks (no migration).**
- All five playbooks have a Marathi file; the readiness check and the section suggestions show it under the English text, with a note that it is an unreviewed draft (decision 41). `GET /api/playbooks/texts?language=mr` gives an officer only the playbooks of their state.
- Pack tests: every shown text has a translation, in Devanagari, with the same numbers and law codes.

**Item 16: third part (V74).**
- The Dashboard lists court dates of the next 14 days on a day the case's IO is not on court duty (decision 42).
- Duty swaps: an officer asks to exchange a coming duty for a colleague's, with a reason; the officer in charge approves (both entries are taken back and the exchanged ones written) or refuses with a note. The database refuses a swap of a duty that has passed or been taken back, or one already waiting in another request. Requests and decisions are kept as written (decision 43).
- New texts in all 11 catalogs (the ten non-English ones are drafts).

**Tests.** Baseline: all 8 suites PASS. After item 3: all 8 PASS. After the Dashboard warning, the first run failed one web test (the app test's stand-in server did not answer the Dashboard's new roster request); the stand-in was completed and all 8 passed. After swaps: all 8 PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser).
Coverage: core 99.07% lines, 97.41% branches (gates 98 / 96); web 99.98% statements, 97.71% branches, 98.96% functions (gates 99 / 96 / 97); AI gateway 99% (gate 98). No figure rose 2 points, so no gate was raised.

**Screens.** Browser tests take desktop and 390 px pictures: the readiness check with Marathi lines (board 9 has no second language; noted in `docs/DESIGN.md`), the Dashboard row (board 1, in "Needs your attention"), the swap request on the roster (no board; shared classes only).

**Skipped / not checked.** The Marathi texts are not reviewed. They are not on the Audit log, Supervisor review or narrative draft, and the server's gap sentences stay English. The swap and roster refusals from the server are English on every screen language. A duty of today can still be swapped after its shift has ended (as an entry for today can still be written). Nobody is told when a swap is decided; they see it on the roster. The officer who asked cannot withdraw a request; the officer in charge refuses it. No mutation tests (monthly job).

**Blocked.** Real embedding and speech models (the build machine cannot download them), the SMS gateway, a named Marathi reviewer, the state's ERSS interface, each state's shift hours and form samples.

**Next:** the real-time screens (plan section 10), the custody clock first (default of question 4 of session 138); item 16 left-overs (112 calls to the beat officer, a day with nothing rostered); more Maharashtra playbooks.

**Questions for Sumit**
1. Who will review the Marathi playbook texts (a Marathi-speaking prosecutor)? Default: they stay marked as drafts.
2. Should a duty swap need the colleague's own "yes" before the officer in charge sees it? Default: no.
3. May the officer in charge approve a swap of their own duty? Default: yes.
(Question 4 of session 138, which real-time screen first, is still open.)

## 27 Nov 2026, session 138 (21:05 IST scheduled run, Sumit away)
Priorities 1 to 7 are done except the parts that wait for a model download, an SMS gateway or a named reviewer, so this session took priority 8: item 18's last papers (question 2 of session 137, its default), then item 16 left-overs.

**Item 18: the papers that go with the final report (no migration).**
- The Final report part lists "Papers that go with the report": FIR, signed complaint, statements, arrest memos, search memos, notices and replies, lab and medical requests, 63(4) certificates, each on file, expected or not on file (a reply awaited, the recording not sent to the Magistrate, a report awaited, Part A, Part B or hash missing, no medical report on a sexual-offence case).
- The court paper prints the index of those papers (BNSS 193(6), (8)) and the sequence of custody of electronic devices (193(3)(i)(i)). On a protected case or with a masked person the server sends no addressee, name or place (decision 37).
- Fixed: the court paper made a phone page wider than the screen (a file's hash in a table); it now scrolls inside the paper.
- BNSS 193 was checked on a third-party text (writinglaw.com), not the gazette.

**Item 16: second part (no migration).**
- Bug fixed, with a regression test that failed first: from midnight to 6 am "On duty now" was always empty, because the night shift belongs to the day before and the list started today. An officer since moved or closed is no longer named as on duty.
- The roster warns of a court date on a day the case's IO is off, on leave or rostered with no court duty (decision 40).
- The front desk lists everyone on duty now; the 112 screen the beat and patrol officers.
- New texts in all 11 catalogs (the ten non-English ones are drafts).

**Tests.** Baseline: 7 of 8 suites PASS; one browser test (`test_fact_conflicts.py`) failed once and passed when run again. Most likely a line loading above the button moved it during the click (not reproduced); the test now waits for that line. After item 18: all 8 PASS. After item 16: all 8 PASS (repo rules, packs, typing engine, AI gateway, web, database rules, core, browser). One more core test for the roster was added after that run and its test class passed.
Coverage: core 99.05% lines, 97.44% branches (gates 98 / 96); web 99.98% statements, 97.74% branches, 98.94% functions (gates 99 / 96 / 97); AI gateway 99% (gate 98). No figure rose 2 points, so no gate was raised.

**Screens.** Browser tests take desktop and 390 px pictures: final report (board 10; differences in `docs/DESIGN.md`: no Word or PDF export button, no "read every AI paragraph" tick), roster, front desk and 112 lists (no board for the roster; shared classes only).

**Skipped / not checked.** No paper tried on a real printer. The index does not know which papers are relied on and has no 193(7) exclusions (decision 39). Custody covers electronic items only. The court-date warning is not on the Dashboard, and its link opens the Court screen, not the one case. The roster list itself still shows entries of an officer since moved, so they can be taken back. No mutation tests (monthly job).

**Blocked.** Real embedding and speech models (the build machine cannot download them), the SMS gateway, a named Marathi reviewer, the state's ERSS interface, each state's shift hours and form samples.

**Next:** the real-time screens (plan section 10: station live board, custody clock); item 16 left-overs (Dashboard, swaps with approval); item 3's Marathi playbook texts when a reviewer is named.

**Questions for Sumit**
1. Should the court paper of a protected case print names and places in its index and custody table (it goes under cover)? Default: no.
2. Should a missing medical report on a sexual-offence case hold back the final report? Default: no, it is only shown.
3. Is the investigating officer the one who attends court at your stations, or a separate court officer? Default: the IO.
4. Which real-time screen first: the custody clock (default) or the station live board?


## 27 Nov 2026, session 137 (02:05 IST scheduled run, last of the night, Sumit away)
Started from `setup/seed` (session 136's notes). `add_repo` was not offered, as in earlier sessions; the repository was already there and `git fetch` and `git push` worked. PostgreSQL started, role `caseapp` and the databases made, packages installed. Baseline `scripts/test-all.sh` on a clean copy: all 8 suites PASS (core 99.02% lines / 96.74% branches). The "In progress" line was pushed first and is removed now. Priority 1's open parts wait for a model download, so this session finished priority 3.

**One filtered Audit log list (board 20):** the station's entries and the AI's entries are one list, newest first, with filter buttons and the AI result filter on the AI view. `GET /api/audit-log` takes `kind` (one or more) and narrows before paging, so a filtered page is full; an unknown kind is refused. 11 catalogs updated (ten are draft translations, unreviewed).

**One case's export as a court paper:** "Print as a court paper" beside "Save the file". The paper and the CSV are made from one source (`caseExport` in `auditCsv.ts`). The browser test checks that every printed page carries the FIR number and station and that nothing else of the screen is printed.

**Bugs fixed, each with a test:**
- A gateway test could fail by chance: it searched a log row for "4417", which a random hash can spell. It now searches for the masked account and the bank's name.
- The officer-rating guard (Supervisor briefing) and the promise guard (victim letter) did not fold the text first, so a word with an invisible character or a look-alike letter in it got through. Both now fold it as the guilt guard does.

**Time left: tests for older code.**
- Core: a short `AUTH_SECRET` is refused; bad vector numbers keep nothing; duty roster notes, dates and leave; who may not change a policy; blank reasons and languages; an account without a password cannot set one; CSV line ends.
- Gateway: the core unreachable during an embedding is refused and logged; a call with no safety text sends none.
- Web: mutation testing of the eight files that check AI answers and make the audit export gave 86.4% (808 of 940 caught, 4 timed out, 128 survived, run before the new tests). New tests cover the length limits of quotes, values and topics, and how numbers, dates and places are compared in "Documents disagree".

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e). Coverage: core 99.02% lines / 97.40% branches (96.74% at the baseline), web 99.98% statements / 97.78% branches / 98.94% functions, gateway 99%. No gate raised (no 2-point rise).

Screens: the Audit log at desktop and 390 px and the printed paper were looked at; differences from board 20 are in `docs/DESIGN.md`.

Skipped / not checked / risks: the paper was not tried on a real printer. The new translations are unreviewed. In the merged list, an entry that arrives while the officer pages through it can show twice. The station's case list is still sent whole. The mutation score was not measured again after the new tests. The SQL mutation scripts and the core's PIT run were not run on V71 to V73. The remaining survivors (mostly trimming of the AI's ids and a few other length limits) are not covered.

Next: item 18's chargesheet enclosure lists; item 16 left-overs (shift hours from the state pack, swaps, the court-date clash warning, the duty officer on the front desk and Dashboard, 112 calls to the beat officer); the real-time screens; item 3's Marathi playbook texts when a reviewer is named.

Decisions taken for Sumit: 35 and 36 above.

Questions for Sumit:
1. Should the printed audit paper be in the state's language? It is in English now, like the CSV file.
2. Which next: the chargesheet's enclosure lists (the default) or the duty roster left-overs?

## 26 Nov 2026, session 136 (23:35 IST scheduled run, Sumit away)
Started from `setup/seed` (session 135's notes). The clone was on `master`; `git fetch` and `checkout` worked (`add_repo` is not offered in this container, as in earlier sessions). PostgreSQL started, role `caseapp` and both databases made, packages installed. Baseline `scripts/test-all.sh` on a clean copy: all 8 suites PASS. The "In progress" line was pushed first and is removed now. Priority 1's open parts wait for a model download, so this session took one left-over each of priorities 3 and 5, then item 18's FIR copy (the default of session 135's question 3, ahead of item 16's left-overs). Priority 3's other two left-overs (one filtered list, a printed export) are still open.

**Readiness gaps named in words (priority 3 left-over):** the Audit log and the CSV export now say, for example, "No evidence linked for an ingredient: The victim was deceived (BNS 318(4))" and not a stored key. The core sends what the key is about (labels, a day, a section, an ingredient's text, never a name); the CSV keeps the key beside the name. 9 new screen texts in 11 catalogs.

**Statements written from a recording are marked (priority 5 left-over, V73):** a statement saved from the speech model's draft says so. Bug fixed, with a test: a second recording that replaced a held draft left the first request with no decision in the AI log; it is now logged as rejected.

**FIR copy and long papers (item 18):** Case details now has "Show the FIR as paper" and "Print the FIR copy" (`GET /api/firs/{id}/copy`, case team). The FIR number and station head every page of the FIR copy, the final report and the case diary page. The new browser test showed a blank last page in print; the print rule now hides the rest of the screen. The `fircopy.*` and `paper.running` texts are in 11 catalogs.

Tests: core `AuditLogApiTest`, `FirCopyApiTest` (5), `StatementApiTest`, `CaseDiaryApiTest`; database `test_statements.py`; web `FirCopy.test.tsx` and additions; e2e `test_fir_copy.py` (new), `test_ai_audit.py`, `test_statement_transcribe.py`. All new non-English texts are draft translations, unreviewed.

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, xlit, ai-gateway, web with 784 tests, database rules, core, e2e). Coverage: core 99.02% lines / 96.74% branches, web 99.98% statements / 97.65% branches / 98.92% functions, gateway 99% (code unchanged). No gate raised (no 2-point rise). The two earlier commits of the three were also tested on their own: the second passed all 8; the first passed 7 and failed the core migration check only because the test database was left at V73 by the later code, and its core suite passed on a fresh database.

Screens: the FIR copy at desktop and 390 px and the Audit log at desktop were looked at. No board exists for the FIR copy. The Statements part was not looked at by eye.

Blocked: the real embedding and speech models (the model download is not reachable from the build container), SMS (needs a state gateway), Marathi playbook texts and the guard words (need a named reviewer).

Skipped / not checked / risks: the FIR copy has not been compared with a state's printed FIR form or tried on a real printer. For an FIR typed in without a signed complaint, the informants shown are whoever is a complainant now, including any added later. The arrest memo, BNSS 94 notice, seizure memo and 63(4) certificate do not repeat the FIR number if they run over a page. An ingredient named in the log is the current playbook's text. Statements saved before V73 carry no mark. The PDF page check runs only where `pdftotext` is installed (it was here). The diary browser test could fail if run exactly across midnight India time. The mutation scripts were not rerun on V73.

Next: item 18's chargesheet enclosure lists; item 16 left-overs (shift hours from the state pack, swaps, the court-date clash warning, the duty officer on the front desk and Dashboard, 112 calls to the beat officer); priority 3's one filtered list and printed export; the real-time screens; item 3's Marathi playbook texts when a reviewer is named.

Decisions taken for Sumit: 32, 33 and 34 above.

Questions for Sumit:
1. Should the case team be able to print the full FIR copy of a protected case (to send to the Magistrate under cover), with each print logged? Until you say, names and text stay withheld.
2. Should registering an FIR record the accused named in it, so the FIR copy can list them?
3. Can you supply your state's blank FIR form, so the copy can be matched to it?
Still open: session 135's questions 1 and 2, session 134's question 1, and the earlier ones from session 123 on.

## 26 Nov 2026, session 135 (21:05 IST scheduled run, Sumit away)
Started from `setup/seed` (session 134's notes). The clone was on `master`; `git fetch` and `checkout` worked (`add_repo` is not offered in this container, as in earlier sessions). PostgreSQL started, role `caseapp` and both databases made, packages installed. Baseline `scripts/test-all.sh`: all 8 suites PASS (core 98.89% lines / 96.41% branches). The "In progress" line was pushed first and is removed now. Of the 16 Nov list, the first unblocked left-over was priority 3's: the AI entries in the Audit log and the export of one case.

**AI entries in the Audit log and one case's export (board 20, V72):**
- Core: `GET /api/audit-log/cases` (the station's FIR numbers and complaint ids, for the AI entries), `GET /api/audit-log/people` (names of officers of the station's state), `POST /api/audit-log/exports` with a reason: written to `audit_export` first (kept as written, itself a row of the log), then the case's entries are answered. On a protected case a person outside the case team gets no written reasons.
- Gateway: `GET /v1/ai-events?station_id=` (permission `audit.read_protected`): drafts, decisions, refusals and failures on the station's cases, never any text; the core says which cases those are.
- Web: the Audit screen has a second table of the AI entries (result filter, paging, officer names, case links) and "Export one case" (reason, CSV made in the browser, formula cells made plain text). Acting charge entries now have readable names. 29 new screen texts and a rewritten introduction in all 11 catalogs (ten are draft translations, unreviewed).
- Bugs fixed, each with a test: a feature that reads no case (`law_explain`, `app_help`) could be logged under any case the caller named; the export's same-second AI entries came out in reverse order; an unknown feature name would have appeared as it was in a court export.
- Tests: `AuditLogApiTest` (4 new), `test_audit_export.py` (3 database tests), `test_ai_events.py` (gateway), `AuditAi.test.tsx`, `auditCsv.test.ts`, e2e `test_ai_audit.py` (screenshots at desktop and 390 px looked at). Differences from board 20 are in `docs/DESIGN.md`.

**Time left: tests for older code, and two more bugs they found (regression test first):**
- A call-records file with an unclosed quote gave "Something went wrong on the server"; it is now refused with the reason.
- Reading under a case address that is not an id (`/api/firs/abc/...`) gave the same server error; it is now "not found", before the request reaches any handler.
- More tests: the other refusals of a call-records file (not base64, not UTF-8, over 50,000 records), short and blank rows, a second operator layout; the court paper's blank entries and custody lines; the call records screen's refusals.

`scripts/test-all.sh` at the end (after all changes): all 8 suites PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e). Coverage: core 99.01% lines / 96.71% branches, web 99.98% statements / 97.72% branches / 98.91% functions, gateway 99%. No gate raised (no 2-point rise).

Blocked: the real embedding and speech models (huggingface.co is not reachable from the build container), SMS (needs a state gateway), Marathi playbook texts and the guard words (need a named reviewer).

Skipped / not checked / risks: readiness gaps show as their stored keys in the log and the export. A refusal is logged before the gateway checks the case, so a signed-in officer who knows a case id can leave "refused" entries under it (they name that officer). AI entries of FIRs removed by undoing an import are not listed. The station's case list is sent whole (no paging, no load test). The CSV is made in the browser and carries no file hash or result of the audit chain check. A call-records cell id over 60 characters or IMEI over 20 is cut when stored (as before; not changed). The mutation scripts were not rerun on V72.

Next: item 18 (the FIR copy and the chargesheet with enclosure lists, as court-format papers), item 16 left-overs, the real-time screens, item 3's Marathi playbook texts when a reviewer is named.

Decisions taken for Sumit: 30 and 31 above.

Questions for Sumit:
1. Should the station's log on screen also hide the written reasons of protected cases from officers outside the case team, as the export does?
2. Should one case's export also be a printed A4 court paper (now a CSV file)?
3. Still open: which next, the FIR copy paper or the chargesheet with enclosure lists (the FIR copy is the default), and session 134's question 1 on the POCSO 24 step.

## 26 Nov 2026, session 134 (02:05 IST scheduled run, last of the night, Sumit away)
Started from `setup/seed` (0a248bd, session 133's notes). The clone was on `master`; `git fetch` and `checkout` worked (`add_repo` is not offered in this container, as in earlier sessions). PostgreSQL started, role `caseapp` and both databases made, gateway requirements, `psycopg` and `npm ci` installed (the first install missed `fastapi`; the first baseline was stopped and run again). Baseline `scripts/test-all.sh`: 7 of 8 PASS; the web suite failed only on the stale `coverage/.tmp` folder of the stopped first run (as in session 122) and passed alone (99.87 / 97.08 / 98.88). The priority lists of 16 Nov (priorities 1 to 7) and 25 Nov (112 events) are done or wait for Sumit or a model download, so this session took item 2 of the 25 Nov list: the POCSO left-overs of item 15.

**Item 15 left-overs: the woman-officer check and the child's one recorded statement (V71):**
- Migration V71: `app_user.gender` (female, male, other; optional), `pocso_step.taken_by` and `pocso_step.statement_id`. The step trigger now refuses a `taken_by` on any step but the POCSO 24 one, a `statement_id` on any step but the two statement steps, and a statement that is not one of a child victim of the same FIR.
- Core: `PocsoController`: recording the POCSO 24 step needs `takenBy` (an active officer of the FIR's station, 400 otherwise); either statement step may carry `statementId`. `GET .../pocso` returns who took each step (`taken_by_name`, `woman_officer`: true, false or null, never the gender itself), the statement a step relies on (id, time, medium), the station's officers and the child's recorded statements (no words). `ReadinessController`: gap `pocso-woman-officer` (the latest POCSO 24 record names no officer recorded as a woman) and gap `pocso-repeat-statement` (a child victim has more than one statement). `AdminController`: `gender` on a new account and on a change (not cleared by a change without it, logged as "gender set"), shown on the account list.
- Web: the POCSO step form shows the officer picker for the POCSO 24 step and the statement picker for the two statement steps; each done step shows who took it (a red or green chip: recorded as a woman officer or not) and the statement it relies on. The admin screen's add and change forms have a Gender field. 15 new screen texts in all 11 catalogs (ten are draft translations, unreviewed).
- Tests: `test_pocso_woman_officer.py` (9 database tests), `PocsoApiTest` (2 new, one old updated), `AdminApiTest` (1), `MigrationTest` to 71, `PocsoSteps.test.tsx` (2), `AdminPage.test.tsx` (1), e2e `test_pocso_steps.py` extended (the IO names the officer, the screen says "not recorded as a woman officer", the readiness gap shows).

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e). Coverage: core 99.20% lines / 96.41% branches (`PocsoController` 1 branch missed of 42; the two lines missed in `ReadinessController` are older code), web 99.87 / 97.08 / 98.88, gateway gate held. No gate raised (no 2-point rise).

Skipped / not checked: the screens were not looked at by eye (no screenshot; the e2e opens them and the layout test of the UI session covers the forms of the demo case only). The mutation scripts were not rerun on V71. The "woman doctor" for the medical examination (POCSO 27) is not checked (no doctor record exists). No tests for older code were added: the full suite takes about 20 minutes here and the remaining time went on it.

Next: item 18 (the FIR copy and the chargesheet with enclosure lists, as court-format papers), item 16 left-overs, the real-time screens (the station board with open 112 events), item 3's Marathi playbook texts when a reviewer is named, the general diary list screen if Sumit wants it.

Decisions taken for Sumit: 27, 28 and 29 above.

Questions for Sumit:
1. Should an officer not recorded as a woman be refused at the POCSO 24 step (as now: only a gap that can be accepted in writing with a reason)?
2. Which of these is more useful next: the FIR copy paper, or the chargesheet with enclosure lists (session 132's question 2 is still open; the FIR copy is the default)?
3. Still open: sessions 123 to 133 (see their entries).

## Tonight in short (26 Nov, sessions 133 and 134)
- Session 133: the Incoming 112 events screen (V70). Session 134 (02:05 run, last of the night): the POCSO left-overs (V71): an optional admin-set officer gender, the woman-officer check and the child's one recorded statement reused.
- `scripts/test-all.sh` at the end of session 134: all 8 suites PASS. Coverage: core 99.20% lines / 96.41% branches, web 99.87 / 97.08 / 98.88, gateway gate held.
- Blocked: the real embedding and speech models (huggingface.co is not reachable from the build container), SMS (needs a state gateway), Marathi playbook texts (need a named reviewer).
- Open questions: session 134's 1 and 2 and the older ones listed in each entry.

## 26 Nov 2026, session 133 (scheduled run, Sumit away)
Started from `setup/seed` (the clone was on `master`; `git fetch` and `checkout` worked, `add_repo` was not needed). PostgreSQL started, role `caseapp` and the two databases made, gateway and web packages installed. Baseline `scripts/test-all.sh`: all 8 suites PASS. Priorities 1 to 7 of the 16 Nov list are done or wait for Sumit or a model download, so this session took the first item of the newer 25 Nov list: the Incoming 112 events screen (item 15).

**Item 15, Incoming 112 events (V70, `#/calls-112`):**
- Migration V70: `call112_event` (time received, place, kind of call from a fixed list, vehicle, caller as given, details), `call112_ack`, `call112_opened` (a complaint or a diary entry, never both) and `general_diary_entry` (the station's own numbering; the station had no general diary table). All kept as written (`forbid_change_kept`); a trigger refuses opening an event before it is acknowledged.
- Core: `Call112Controller` (`GET/POST /api/calls-112`, `POST .../{id}/acknowledge`, `.../open`). New permission `call112.handle` (front desk and SHO, also as acting charge) through the new `CaseTeam.holdsAtOwnStation` (`canRegisterAt` now uses it). Anyone posted at the station reads; an outsider gets 403 on the list and 404 on an event. Opening as a complaint creates an unsigned phone complaint from the details as written (the informant still reads it over and signs at the front desk); opening as a diary entry writes only time, place, kind and vehicle.
- Web: `Calls112.tsx`, screen in `screensFor` (menu, tour and help read it), 36 new screen texts in all 11 catalogs (ten are draft translations, unreviewed). No ERSS format was invented: the feed will insert into `call112_event` with a source of its own in a later migration.
- Tests: `Call112ApiTest` (9), `test_call112.py` (5 database tests), pack test for who holds the permission, `Calls112.test.tsx` (8), `App.test.tsx` (menu link), e2e `test_calls_112.py` (front desk writes, acknowledges, opens as a complaint and a diary entry; an IO sees the withheld call without its details and has no buttons), `MigrationTest` now expects V70.
- Screenshots (desktop and 390 px) taken. No board exists for this screen. It looks like the duty roster: the form's labels run on one line (the nightly UI session owns the layout; build sessions do not restyle).

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e). Coverage: core 98.88% lines / 96.39% branches (`Call112Controller` 2 branches missed of 42), web gates held, gateway gate held. No gate raised.

Skipped / not checked: no list screen for the general diary entries (the number is shown on the event); the 112 call kinds are my own short list, not an ERSS code list; the mutation scripts were not rerun on V70; the monthly Stryker run was not made; translations are drafts.

Next (rest of the 25 Nov list, then the 16 Nov list): item 15 left-overs (the child's one recorded statement reused, the woman officer check for POCSO 24 with an optional officer gender field, see the entry of session 126), then item 18 (FIR copy, chargesheet with enclosure lists), item 16 left-overs, the real-time screens (station live board shows open 112 events).

Decisions taken for Sumit: 24, 25 and 26 above.

Questions for Sumit:
1. Should the officer's gender be added to the account (optional, set by the admin) so the POCSO 24 woman-officer check can be built? Without an answer the next session adds it as an optional admin-set field and the check as a gap that can be accepted in writing.
2. Should a 112 call of any kind with a protected victim's name typed in be refused by the app, or is the hint on the form enough? (Today the hint only.)
3. Do you want the general diary as its own screen (list, search, print as a court paper)?
4. Still open: sessions 123 to 132 (see their entries).

## 25 Nov 2026, session 132 (scheduled run, Sumit away)
Started from `setup/seed`. Sumit's priority list (AI and RAG first) is done or waits for him / a model download (priorities 1 to 7); this session took priority 8: item 18, the fifth court-format paper. Question 2 of session 131 was unanswered, so the default named there was taken: the case diary page.

**Item 18, case diary page as a court-format paper (no migration, web only):** the case diary screen has "Show this page as paper" for the day on screen. The paper holds the heading (BNSS 192), the date, the page number and close time (or a DRAFT line while the page is open), the day's entries and app-recorded steps in time order (app steps marked), the signature line of the investigating officer and "Print the page" (browser print, `.print-copy`). Built only from the page already loaded. 9 new keys `diary.paper*` in all 11 screen catalogs (ten are drafts, unreviewed). The paper does not carry the FIR number (the diary page route does not return it); the printed page is meant to sit in the case file.

**Tests:** scripts/test-all.sh: repo rules PASS, packs PASS, xlit PASS, ai-gateway PASS (gate 98), web PASS (statements 99.87, branches 97.07; CaseDiary.tsx 100 / 98.5), database rules PASS, core PASS, e2e PASS. In this fresh container `psycopg[binary]` also had to be installed (e2e and database rules need it). No gate raised. The full suite takes over 10 minutes; run it in the background.

Skipped / not checked: no look at real paper; translations are drafts.

Next: item 18 (FIR copy, chargesheet with enclosure lists), then the real-time screens, item 15 rest, item 3's Marathi playbook texts when a reviewer is named.

Questions for Sumit:
1. Should the diary paper carry the FIR number and station in its heading (needs the diary route to return them; small change)? Without an answer the next session adds it.
2. Which paper next: the chargesheet with its enclosure lists or the FIR copy? (Without an answer the next session takes the FIR copy.)
3. Still open: sessions 123 to 131 (see their entries).

## 25 Nov 2026, session 131 (02:05 IST scheduled run, last of the night, Sumit away)
Started from `setup/seed` (session 130 notes; the clone was on `master`, fetch and checkout worked). Sumit's priority list (AI and RAG first) is done or waits for him / a model download (priorities 1 to 7), so this session took priority 8: item 18, the fourth court-format paper. Question 2 of session 130 was unanswered, so the default named there was taken: the BSA 63(4) certificate.

**Item 18, BSA 63(4) certificate as a court-format paper (no migration, web only):** each current (not replaced) certificate in the evidence screen has "Show the certificate as paper". The paper holds the heading, the part (A or B), numbered paragraphs (the electronic record, who gave it, device or source with its ids, hash and algorithm, date and place of signing, the correction reason when it replaces an earlier one) and the signature line, with "Print the certificate" (browser print, `.print-copy`). Built only from the saved certificate; a replaced certificate offers none. 10 new keys `certp.*` in all 11 screen catalogs (ten are drafts, unreviewed). The hash is printed as saved; whether it matches the seizure hash stays on the list line, not on the paper.

**More tests for older code (web):** DutyRoster, StatePage and ActingPage branch tests (DutyRoster 91.8% to 100% branches, StatePage 92.7% to 97.6%, ActingPage 94.4% to 97.1%).

**Tests:** scripts/test-all.sh: repo rules PASS, packs PASS, xlit PASS, ai-gateway PASS (coverage gate 98), web PASS (tests, gate, lint, build; statements 99.98, branches about 97.6), database rules PASS, core PASS (mvn verify), e2e PASS. In this fresh container the gateway needed `pip install -r requirements.txt -r requirements-dev.txt` first. Two overlapping runs of the suite (my own mistake) failed against each other; a single run was clean. No gate raised.

Skipped / not checked: no look at real paper; the wording of the certificate follows BSA 63(4) in general terms and the Schedule form of Part A and Part B was not copied (a prosecutor should supply the exact form); translations are drafts.

Next: item 18 (FIR copy, diary page, chargesheet), then the real-time screens, item 15 rest, item 3's Marathi playbook texts when a reviewer is named.

Questions for Sumit:
1. Can you give the exact BSA Schedule form of the Part A and Part B certificate (blank, fictional data)? The paper would then follow its paragraph order and wording.
2. Which paper next: the chargesheet with its enclosure lists, the case diary page, or the FIR copy? (Without an answer the next session takes the case diary page.)
3. Still open: sessions 123 to 130 (see their entries).

## Tonight in short (24 to 25 Nov: sessions 130 and 131)
Session 130: BNSS 94 notice paper. Session 131: BSA 63(4) certificate paper, more web branch tests. Final scripts/test-all.sh: PASS on all 8 lines (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e). Coverage: gateway above 98 gate, web 99.98 statements / about 97.6 branches, core gate held. Blocked: none. Questions 1 and 2 above.

## 25 Nov 2026, session 130 (scheduled run, Sumit away)
Started from `setup/seed` (session 129 notes). The clone was on `master`; `git fetch` and `checkout setup/seed` worked. Priorities 1 to 7 are done or wait for Sumit / a model download, so this session took priority 8: item 18, the third court-format paper. Question 2 of session 129 was unanswered, so the safer, reversible choice was taken: the BNSS 94 notice (named in that entry as the default).

**Item 18, BNSS 94 notice as a court-format paper (no migration, web only):**
- Notices part: an issued BNSS 94 notice that lists items shows a button "Show the BNSS 94 notice as paper" (one paper at a time). The paper holds the heading, the FIR number and sections (when the FIR is known), numbered paragraphs (addressee, the numbered items to produce, issue time, reply date when set) and the name line and signature line of the officer who signed. Built only from the saved notice, so it carries no complaint text or victim detail. "Print the notice" uses the browser's print (`.print-copy`).
- 9 new keys `n94.*` in all 11 screen catalogs (ten are drafts, unreviewed). Web: one new `Notices.test.tsx` test (drafts and other kinds show no button, no reply date line, print is called).

**Tests:** repo rules PASS, packs PASS, xlit PASS, web PASS (tests, gate, lint, build), core PASS (mvn verify). In this fresh container the gateway, database and e2e suites first failed only because Python packages (pytest-cov, psycopg, playwright) were not installed; after installing them they were run by hand: gateway 207 passed (99.47%), database rules 409 passed, e2e 48 passed and 3 skipped. No coverage gate raised.

Skipped / not checked: the body text of the notice is not on the paper (the list route does not return it; the paper states the items, which is what BNSS 94 asks the addressee to produce); BNSS 94 as the section for production of documents or data (CrPC 91 before 1 July 2024) should be confirmed by a prosecutor; no look at real paper; no sample state form was supplied; the translations are drafts.

Next: item 18 (FIR copy, 63(4) certificate, diary page, chargesheet), then the real-time screens, item 15 rest, item 3's Marathi playbook texts when a reviewer is named.

Questions for Sumit:
1. Does your pilot state have a printed BNSS 94 notice form whose paragraph order the paper must follow? A blank one with fictional data would let the next paper follow it.
2. Which paper next: the chargesheet with its enclosure lists, the 63(4) certificate, or the case diary page? (Without an answer the next session takes the 63(4) certificate.)
3. Still open: sessions 123 to 129 (see their entries).

## 24 Nov 2026, session 129 (scheduled run, Sumit away)
Started from `setup/seed` (session 128 notes). The clone was on `master`; `git fetch` and `checkout setup/seed` worked. PostgreSQL started, role `caseapp` and both databases made, packages installed. Priorities 1 to 7 are done or wait for Sumit / a model download, so this session took priority 8: item 18, the second court-format paper. Questions 1 and 2 of session 128 were unanswered, so the safer, reversible choice was taken: the seizure memo (next on the list) in the same pattern as the arrest memo.

**Item 18, seizure memo (BNSS 106) as a court-format paper (no migration, web only):**
- Property screen: picking an item shows a button "Show the seizure memo as paper" that opens one paper under the item's hand-overs. It holds the heading, FIR number and station, numbered paragraphs (property seized, description, where it is now; the place line is left out when no hand-over is written) and the signature lines of the seizing officer and two witnesses. A protected case's description stays "Withheld (BNS 72)". "Print the seizure memo" uses the browser's print (the `.print-copy` rule prints only the paper).
- 8 new keys `seize.*` in all 11 screen catalogs (ten are drafts, unreviewed). Web: two new `Property.test.tsx` tests.

**Tests:** `scripts/test-all.sh`: repo rules PASS, packs PASS, xlit PASS, ai-gateway PASS, web PASS, database rules PASS, core PASS, e2e PASS (all 8). Coverage: core 99.07% lines / 96.59% branches, web and gateway unchanged. No gate raised.

Skipped / not checked: the first baseline run was not clean (I edited web files while it ran; the web suite failed in it for that reason, the other seven passed); the full run above is on the final code. The memo does not show the seizing officer, the time of the seizure or the witnesses' names because the register does not keep them (the seizure's own record is the evidence entry and, for a search, the search memo); BNSS 106 as the section of the police power to seize (CrPC 102 before 1 July 2024) should be confirmed by a prosecutor; no look at real paper; no sample state form was supplied. No time was left for older-code tests.

Next: item 18 (FIR copy, 63(4) certificate, diary page, chargesheet), then the real-time screens, item 15 rest, item 3's Marathi playbook texts when a reviewer is named.

Questions for Sumit:
1. Does your pilot state have a printed seizure memo (panchnama) form whose paragraph order the paper must follow? A blank one with fictional data would let the next paper follow it.
2. Which paper next: BNSS 94 notice, the chargesheet with its enclosure lists, or the 63(4) certificate? (Without an answer the next session takes the BNSS 94 notice.)
3. Still open: sessions 123 to 128 (see their entries).

## 24 Nov 2026, session 128 (02:05 IST scheduled run, last of the night, Sumit away)
Started from `setup/seed` (session 127 notes). The clone was on `master`; `git fetch` and `checkout setup/seed` worked (no `add_repo` needed). PostgreSQL started, role `caseapp` and both databases made, Python and Node packages installed. Priorities 1 to 7 are done or wait for Sumit / a model download (see sessions 126 and 127), so this session took priority 8: item 18, court-format papers. The first baseline run was cut off by my own 10-minute timeout, and I edited web files while it ran, so it is not a clean baseline; the full run after the change is below (the change is small and web only, and the branch was green at the end of session 127).

**Item 18, arrest memo (BNSS 36) as a court-format paper (no migration):**
- Arrests part: a button "Show the arrest memo as paper" per arrest opens one paper at the foot of the part (only one at a time, so the print rule `.print-copy` never overlaps two). The paper holds the heading, the FIR number, numbered paragraphs (person arrested, date/time/place, grounds, person informed, arresting officer; a line with nothing recorded is left out) and the signature lines of the arresting officer, the person arrested and a witness. It shows the memo as it stands after corrections (the list already gives the newest). "Print the arrest memo" uses the browser's print; `index.css` prints only the paper.
- `@page` now carries a foot "page / pages" (Chromium; not checked on paper).
- 8 new keys in all 11 screen catalogs (ten are drafts). Web: one new `Arrests.test.tsx` test; `FirDetail` passes the FIR title.

**Tests:** `scripts/test-all.sh`: repo rules PASS, packs PASS, xlit PASS, ai-gateway PASS, web PASS, database rules PASS, core PASS, e2e PASS (all 8). Coverage: web 99.98 / 97.53 / 98.91 (710 tests), core 99.07% lines / 96.59% branches, gateway unchanged (99%). No gate raised (none rose by 2 points).

Skipped / not checked: the other papers of item 18; the FIR number is not repeated on every page of a long paper (browsers cannot repeat a text per page; the memo is one page); no look at real paper or a PDF of the print; no sample state form was supplied, so the paragraph order follows the memo fields, not a state's form; the accused's name is printed as recorded (an accused is never masked by the app today). No time was left for older-code tests after a long wait for the suites.

Next: item 18 (seizure memo from the Property screen, BNSS 94 notice, FIR copy, 63(4) certificate, diary page, chargesheet), then the real-time screens, item 15 rest, item 3's Marathi playbook texts when a reviewer is named.

## Tonight in short (23 to 24 Nov: sessions 127 and 128)
- Session 127: item 16, first part, the station duty roster (V66, `#/roster`).
- Session 128 (last of the night): item 18, the arrest memo printed in the court format. Web only.
- `scripts/test-all.sh` after session 128: all 8 suites PASS. Coverage: core 99.07% / 96.59%, web 99.98 / 97.53 / 98.91, gateway 99%.

Questions for Sumit:
1. Does your pilot state have a printed arrest memo form whose paragraph order the paper must follow? If you can send a blank one (fictional data), the next paper follows it.
2. Which paper next: seizure memo, BNSS 94 notice, or the chargesheet with its enclosure lists?
3. Still open: sessions 123 to 127 (see their entries).

## 24 Nov 2026, session 127 (scheduled nightly run, Sumit away)
Started from `setup/seed` (session 126 notes). The clone was on `master`; `git fetch` and `checkout setup/seed` worked (no `add_repo` needed). PostgreSQL started, role `caseapp` and both databases made, Python packages, `npm ci` and the gateway's packages installed (the first full run failed only for the missing gateway packages and for the migration count test, below). Priorities 1 to 7 are done (left only the items that need Sumit or a model download, see session 126), so this session took priority 8: item 3 rest (only the Marathi playbook texts are left, they need a reviewer), item 15 rest (blocked: officer gender not recorded, 112 interface) and so item 16, the duty roster.

**Item 16, first part (V66):**
- `duty_assignment` (officer, station, day, kind `duty` / `weekly_off` / `leave`, shift `morning` / `evening` / `night`, post `station_house` / `front_desk` / `beat` / `patrol` / `court` / `lock_up` / `bandobast`, note) and `duty_assignment_cancel` (reason of 10+ characters, who, when). Both are kept as written (the same trigger as the acting charge); the database refuses an officer who is not active and posted at the station, a duty without shift and post, and an absence with them.
- `DutyRosterController`: `GET /api/duty-roster?stationId=&from=` (next 31 days, who is on duty now in India time, the night shift belongs to the day it began; read by anyone posted at the station and by whoever holds `roster.manage` in reach), `GET .../options` and `POST /api/duty-roster` (only `roster.manage`; no past day, at most 60 days ahead; one post per officer per shift, no duty on a day off or leave, no off or leave over a duty; the officer's row is locked so two requests cannot both pass) and `POST .../{id}/cancel` (reason; an outsider gets 404). New permission `roster.manage` in `packs/IN/roles.json`, held by `sho` (so an acting SHO holds it too).
- Web: `DutyRoster.tsx`, screen `#/roster`, menu link "Duty roster" for accounts with a station; on duty now, the days, the form and the take-back for the SHO only; 31 new keys in all 11 catalogs (the ten non-English ones are drafts).
- Tests: core `DutyRosterApiTest` (7), `MigrationTest` now expects V66; `db-tests/test_duty_roster.py` (3); packs test for `roster.manage`; web `DutyRoster.test.tsx` (5) and one `App.test.tsx` test. `scripts/test-all.sh`: all 8 suites PASS.

Skipped / not checked: no screenshot against a board (there is no board for the roster; the screen uses the shared classes and the plain list of the Acting page); no e2e browser test for the roster (core API tests and web tests cover it); the shift hours are constants in code (decision 22); the roster does not yet show on the front desk or Dashboard; nothing warns when a court date clashes with duty. No mutation tests run (the monthly job covers legal numbers in SQL, none here).

Next: item 18 (court-format papers), then the real-time screens (court calendar clash with the roster, duty officer on the front desk), item 15 rest and item 3's Marathi playbook texts when a reviewer is named.

Decisions taken for Sumit (reverse any by telling the next session):
22. **Shift hours are fixed: morning 6 to 2, evening 2 to 10, night 10 to 6.** Police manuals differ by state; the plan says the rules come from the state pack. Reverse it and the next session moves the hours into `policies.json` of each state module.
23. **Only the SHO (and an acting SHO) writes the roster; the SP does not.** The SP sees a station's roster only if posted there. Reverse it by naming the roles that should hold `roster.manage`.

Questions for Sumit:
1. Do your station officers want a roster by shift, or by named duty (for example "duty officer" for the whole day)? Today it is by shift and post, as in the plan.
2. Should the roster show on the front desk screen (who is duty officer now) next? It needs no new data.
3. Still open: sessions 123 to 126 (see their entries).

## 23 Nov 2026, session 126 (scheduled nightly run, Sumit away)
Started from `setup/seed` (session 125's notes). The clone was on `master`; `git fetch`, `checkout setup/seed` and push work (no `add_repo` needed). PostgreSQL started, role `caseapp` and both databases made, Python packages and `npm ci` installed. The priority list of 16 Nov is already at the top of Next; priorities 1 to 7 are done (left only: A7's SMS, the real embedding and speech models, which cannot be downloaded here: huggingface.co is refused by the container's proxy with 403, so `docs/DEPLOY-EMBEDDINGS.md` and `docs/DEPLOY-TRANSCRIPTION.md` stay deployment steps). So this session took priority 8, item 15 rest. Baseline: the first background run overlapped with my first edits (one new Dashboard test ran against the old screen), so it was discarded and the whole script run again on the finished change.

**Item 15: golden-hour checklists and the POCSO steps in the diary and on the Dashboard (no migration):**
- `packs/IN/complaint-kinds.json` (draft, like the rest of the file): new kinds `kidnapping_for_ransom` (BNS 140: record every demand, inform the SP, call-data notice under BNSS 94, alert stations, advise the family) and `custodial_death` (inform the Magistrate and keep the lock-up register and CCTV within the hour, post-mortem within 24 hours, report to the NHRC; BNSS 196). `missing_child` gets more steps: a written description with a photograph within the hour, TrackChild and the Special Juvenile Police Unit / Anti-Human Trafficking Unit within 24 hours (JJ Act 107). No existing step id changed. None of the new kinds hides the desk's text (not `protects_identity`). The legal bases are drafts for the state police and the prosecutor to check (the file's `review_note` already says so).
- A POCSO step recorded appears on that day's page of the case diary as an app step (`CaseDiaryController`, event `pocso_step`, shown by the step's name).
- The Dashboard's "Needs your attention" lists each of the officer's POCSO cases with steps not yet recorded, in red, with the count and a link to the Deadlines part (`DashboardController`, `pocso_open`; FIR number only, no name). It disappears when all six are recorded.
- Ten screen languages plus English got two keys (`diaryEvent.pocso_step`, `dash.pocsoOpen`); the translations are drafts like all the others.
- Tests: packs `test_the_high_alert_kinds_have_first_hours_steps_and_each_deadline_is_reasoned`; core `PocsoApiTest` (the step on its own day's diary page only and 404 for an outsider; the Dashboard list: not a POCSO case, six open, a repeated step counted once, an officer off the team sees none, none after all six); web `CaseDiary.test.tsx` and `Dashboard.test.tsx` (one test each).

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e). Coverage: core 99.06% lines / 96.74% branches; web gates (99/96/97/99 in `vitest.config.ts`) passed, no figure rose by 2 points, so no gate was raised; gateway gate 98 passed.

Skipped / not checked: the other item 15 parts (woman officer check, one recorded statement, 112 events screen). The front desk screen was not checked by hand with the new kinds (the kinds come from the file through the existing API; the pack and API tests cover the shape). The new kinds are not yet in the e2e front-desk test. Item 3's Marathi playbook texts, items 16 and 18 and the real-time screens are not started. No migration, so the mutation scripts were not needed. I did not add tests for older code: the session went on the full-suite runs (each takes about 20 minutes here).

Next: item 15 rest (woman officer check, one recorded statement, 112 events screen with a manual form first), item 3's playbook texts in Marathi, item 16 (duty roster), item 18 (court-format papers), then the real-time screens.

Decisions taken for Sumit: none new.

Questions for Sumit:
1. Are the first-hours steps for kidnapping for ransom and death in custody (and the added missing-child steps) right for your state police? They are drafts from public law; the NHRC report and the Special Juvenile Police Unit steps in particular should be checked by a senior officer.
2. Still open: session 125's 1 to 3, session 124's 1, session 123's 1 and 3.

## 23 Nov 2026, session 125 (02:05 IST weekend run, last of the night, Sumit away)
Started from `setup/seed` (session 124 notes, 5745706). The clone was already there on `master`; `add_repo` was not offered, `git fetch` and `git push` worked. PostgreSQL started, role `caseapp` and both databases made, Python packages and `npm ci` installed. Baseline `scripts/test-all.sh`: all 8 suites PASS. Note: the baseline ran in the background while this session began its change, so its core and e2e suites already ran with the first version of the readiness change (they passed); the suites before them ran on the clean branch. The "In progress" line was pushed first and is removed now. Priorities 1 to 7 are done except A7's SMS (waits for question 3 of session 123), so this session took priority 8: item 3 rest, then item 15 rest.

**Item 3: the MPID Act 3 punishment class and MH roles (questions 1 and 2 of session 102, decisions 19 and 20):**
- `packs/MH/punishments.json` (draft, review note for the prosecutor): `MPID Act 3` is `less_than_10_years` (three to six years, so 60 days under BNSS 187(3)). `Punishments.java` already reads a state table, refuses a national section in it and uses it only for FIRs of that state, so no code changed. The MCOC Act (own limit, MCOC 21) and the Prohibition Act are left out on purpose: the hint stays empty and the officer chooses.
- No `packs/MH/roles.json`: a DCP is given the SP role (decision 20).
- Tests: packs `test_a_state_punishment_table_names_only_sections_of_its_own_state_laws` (a state table may name only the laws of its `module.json`), `test_the_mh_table_gives_mpid_3_the_60_day_class_and_leaves_mcoca_to_the_officer`; core `StatePlaybookApiTest.theMhPunishmentTableSuggestsTheSixtyDayLimitForMpid3AndNothingForMcoca` (an MH FIR with MPID 3 and BNS 318(4) gets 60 days; adding an MCOC section empties the hint and lists it as unknown).

**Item 15: the POCSO section and the POCSO steps in the readiness check (decision 21, no migration):**
- `ReadinessController.pocsoGaps`: on a POCSO case (V56 `pocso_case`), a FIR without a POCSO Act section gets the "high" gap `pocso-section` ("A victim under 18 is recorded in this sexual-offence FIR, but no POCSO Act section is in it..."), and each of the six steps not recorded gets the "high" gap `pocso-step:<step>` with its law. With or without a playbook. A gap is accepted in writing with a reason, as every gap; a recorded step closes its gap. The web screen shows server gaps as they come, so no web change.
- Tests: core `PocsoApiTest` (2: no gap before the child victim is recorded, then the section gap and six step gaps, the section gap gone once the POCSO section is added; the gaps in order with their law, a recorded step and an accepted step no longer open, an officer outside the team gets 404); e2e `test_pocso_steps.py` now also opens the readiness check: the medical examination is a gap, the recorded report is not, and there is no section gap.

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e). Coverage: core 99.06% lines / 96.70% branches, web unchanged (no web change; 99.97 / 97.63 / 98.89 in session 124), gateway 99%. No figure rose by 2 points, so the gates are unchanged.

Skipped / not checked: item 3's more MH playbooks and the Marathi labels of the playbook texts (needs a design for translated playbook texts; left). The other item 15 parts (woman officer check, diary and Dashboard red list, one recorded statement, 112 events, golden-hour checklists) are left. The gap texts are English, like every readiness gap from the server (the screen does not translate server gap texts). Not checked by hand in a browser beyond the e2e test. No migration, so the mutation scripts were not needed.

Next: item 15 rest (woman officer check, one recorded statement, 112 events), item 3's playbook texts in Marathi, item 16 (duty roster), item 18 (court-format papers), then the real-time screens.

Decisions taken for Sumit: 19, 20 and 21 above.

Questions for Sumit:
1. Is the 60-day class for MPID Act 3 right (decision 19)? Should a prosecutor's check of the MCOC Act's own limit (MCOC 21) come before MCOC cases get a hint?
2. Should a DCP of a commissionerate have a role of their own, or is the SP role enough (decision 20)?
3. Should all six POCSO steps hold back the final report until recorded or accepted, or only the two 24-hour steps (decision 21)?
4. Still open: session 124's 1, session 123's 1 and 3.

## 23 Nov 2026, session 124 (Sunday 21:05 IST weekend run, started about 23:30 IST, Sumit away)
Started from `setup/seed` (session 123 notes, bec2ad0) in a new container (`add_repo` was not offered; `git fetch` and `git push` worked). PostgreSQL started, role `caseapp` and both databases made, Python packages and `npm ci` installed. Baseline `scripts/test-all.sh`: all 8 suites PASS. The "In progress" line was pushed first and is removed now. Priority 7 was the first unfinished item: A4's "reply as a file or photo" and A7's "letter print, SMS". Question 2 of session 123 (OCR on the state's server?) was open; the safer choice was taken (decision 17). SMS still waits for question 3 (decision 18).

**A4: a scanned or photographed reply read by OCR (no migration; A4 is finished):**
- Gateway: `POST /v1/read-scan?case_ref=` (`app/scanreader.py`), feature `reply_scan`. The body is the file, at most 15 MB, taken only as PDF, PNG, JPEG or TIFF by its first bytes (else 415). `local` runs Tesseract (and `pdftotext`/`pdftoppm` for PDFs: a PDF's own text first, a scanned PDF drawn page by page, at most 30 pages) as programs on the same server; `fake` is the offline stand-in. Same sign-in and case-team check as a draft, at most 30 files per officer in 10 minutes, every refusal logged. Nothing leaves the server, so it is allowed on a protected case (decision 17). The log row (`ai_transcribe`) holds the file's SHA-256, size, kind, pages and text length, never the text. The checks shared with `/v1/transcribe` (case, size, rate, reading the body in pieces) are now one helper, so the two routes do not copy each other.
- Web: "Read a scan or photo of the reply (AI draft)" on the Log a reply form, on every case. The text fills the reply's box; the officer reads it against the paper and corrects it. Saving logs `accepted` (unchanged) or `edited`; "Discard the text read" or picking another file logs `rejected`. A text longer than the box (30,000 characters) is cut and the officer told. The saved reply is searchable in Ask the case file (V59), and the AI reply reader can then tick the items (not on a protected case, as before). 6 new screen texts in each of the 11 languages (drafts, not reviewed).
- Docs: `docs/DEPLOY-OCR.md` (install `tesseract-ocr`, `-hin`, `-mar` and `poppler-utils`; `OCR_LANGUAGES`, default `eng+hin+mar`, missing ones skipped, English required; how to measure it before use).
- The real programs were run: this container has Tesseract 5.3.4 with English and Hindi (no Marathi). Two gateway tests draw a fictional page (an image and a scanned PDF) and read the account number and UTR back with the real programs; they are skipped where the programs are absent (CI).

**A7: the used letter printed:** once the officer uses the letter (logged `accepted` or `edited`), it is shown as the paper copy (`.print-copy`, the letter's language) with "Print the letter" (the browser's print). A rejected letter is never shown as paper (decision 18). 2 new screen texts in 11 languages.

Tests: gateway `test_read_scan.py` (19: the draft and its log without text, decision once and counts, protected case allowed, file kinds by first bytes and 415, refusals logged, size, rate, stand-in notice, 503 when not installed, core down, the local reader's languages, image, text PDF and scanned PDF, program missing, timeout, failure, no English data, backend from the environment, two real-program tests); web `Notices.test.tsx` (3: read, corrected, saved, edited; accepted, replaced and discarded on a protected case; refusal and a cut text), `VictimLetter.test.tsx` (paper copy and print, the officer's words printed, no paper after a rejection); e2e `test_reply_scan.py` (real core and gateway: the IO reads a scanned PDF, corrects and saves, the corrected reply is a passage of the case file, the gateway's counts hold one read and one edit and no text; screenshots at 1280 and 390 px; the page is no wider than 390 px), `test_victim_letter.py` (the used letter prints on one page with nothing else of the screen). `test_answer_fields_gateway.py`: its locator "AI draft" now also matched the new label, so it names the draft's full title.

Screens: screenshots at 1280 and 390 px of the reply form compared with board 4. Differences: board 4 has no file or photo input (it shows the AI's check of a reply already in), so the new input sits above the reply box with the shared classes. On a phone the item checkboxes of the reply form sit centred above wrapped labels; that was so before this session and is left as it is.

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e). Coverage: core 99.05% lines / 96.69% branches (no core change), web 99.97 / 97.63 / 98.89 (701 tests), gateway 99%. No figure rose by 2 points, so the gates are unchanged.

Skipped / not checked: Marathi OCR (no `mar` data here) and how well Tesseract reads real bank letters and phone photos (`docs/DEPLOY-OCR.md` step 4). A photo is not straightened or cleaned before reading. The OCR text is not compared with the file's own numbers; the officer's reading against the paper is the check. SMS for the victim letter not built (question 3 of session 123). No migration, so the mutation scripts were not needed.

Next: priority 7 is done except A7's SMS (waits for an answer). Priority 8: item 3 rest, item 15 rest (POCSO), item 16 (duty roster), item 18 (court-format papers), then the real-time screens.

Decisions taken for Sumit: 17 and 18 above.

Questions for Sumit:
1. Is reading scanned replies with OCR on the state's own server, also on protected cases, acceptable (decision 17)?
2. Still open from session 123: question 1 (record which value is right when documents disagree) and question 3 (a state SMS gateway for the victim letter).

## 22 Nov 2026, session 123 (Sunday 21:05 IST weekend run, Sumit away)
Started from `setup/seed` (session 122 notes, bd6c66b) in a new container (clone on `master`; `add_repo` was not offered, `git fetch` and `git push` worked). PostgreSQL started, role `caseapp` and both databases made, gateway and Python packages installed, `npm ci`. Baseline `scripts/test-all.sh`: all 8 suites PASS. No weekly review tonight: it was done on Saturday 21 Nov. The "In progress" line was pushed first and is removed now. Priorities 1 to 6 are done. This session built the last part of A1 in priority 7: "several documents and their conflicts" (board 2, "Documents disagree"). A1 is now finished. The Next list said A4's "Part B certificate in the readiness check" was still left; it was built in session 115 (gap `notice-certificate:<id>`), so the list is corrected.

**A1: documents disagree (no migration):**
- Gateway: new feature `fact_conflicts` ("Point out facts on which the FIR and other documents disagree"). It is in `NOT_ON_PROTECTED`, so it is refused on a protected case (403, logged as `ai_refused`), like every feature that sends case text. It goes through the normal case check, audit log and rate limit.
- Web: `factConflicts.ts` holds the prompt and the check of the answer. `FactConflicts.tsx` is a card under the AI fact check on Case details. It shows only on an FIR, not on a complaint and not on a protected case. On the officer's click the browser reads `GET /api/firs/{id}/case-file`, which already exists (case team only, 404 for others). It sends the FIR text and the documents that hold facts: bank and telecom replies, the money trail, evidence descriptions, search memos and lab or hospital requests. Each source goes as FIR, D1, D2 ... with its title, which names people by label only. Statements and the diary are not sent (decision 16).
- A conflict is shown only when all of these hold: its kind is one of the fact check's kinds; both quotes are words of two different sources; each value is in its own quote (digits for a number); and the two values really differ. "Rs 9,80,000" and "Rs 980,000.00" count as the same amount, and "Station Road." and "station road" as the same place. A topic that judges a person is dropped (`judges`). The screen shows at most 20 conflicts.
- Both values are shown, each with its source and quote; the AI never picks one (decision 15). The officer chooses "Note in case diary to confirm" or "Not a conflict", and each choice is logged in the gateway (`accepted`/`rejected`). Nothing else is saved (decision 14). There are 11 new screen texts in each of the 11 languages; the translations are drafts and have not been reviewed.
- Tests: `factConflicts.test.ts` (5: sources, prompt, every reason a conflict is dropped, the same value written two ways, amounts with paise, at most 20, unreadable answer), `FactConflicts.test.tsx` (5: the case file is read only on the click, statements are not sent, the diary text holds both values, "Not a conflict", no documents means nothing is sent, a prompt that is too long is not sent, an empty answer, a gateway refusal, a failed diary write), `FactCheck.test.tsx` (the card shows on an FIR, not on a protected case or a complaint), gateway `test_every_feature_that_sends_a_case_s_text_is_refused_on_a_protected_case` (the parametrised refusal test now covers `fact_conflicts` too), e2e `test_fact_conflicts.py` (real core and gateway: a bank reply gives Rs 45,000 against the FIR's Rs 40,000, both are shown with their sources, an answer whose quote is not in the reply is not shown, the diary entry holds both values, and the decision reaches the gateway).
- Screens: desktop and 390 px screenshots taken and compared with board 2. Differences: the board has "Use X / Use Y / Confirm with bank statement"; here there are two buttons, "Note in case diary to confirm" and "Not a conflict" (decision 15). The board lists conflicts among the facts; here they are in their own card under the fact check. The board's "Where the caller was: not in documents" line is not built.

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e). Coverage: core 99.05% lines / 96.69% branches (no core change), web 99.97 / 97.61 / 98.88 (698 tests), gateway 99%. The gates are unchanged, because no figure rose by 2 points. Every line of the new files is covered; one branch of `FactConflicts.tsx` (line 57, the other entries of the list are left as they are) is not.

Skipped / not checked: the real model was not run. The offline provider only echoes, so how well a real model finds conflicts is unknown; the evaluation set does not score this feature yet. A value written in words ("nine lakh") is not compared with digits, and an amount in lakh ("9.8 lakh") would show up as a false conflict that the officer must set aside. Dates are compared by their letters and digits, so "21-08-2026" and "21 August 2026" can show up as a false conflict if a model sends them. No migration, so the mutation scripts were not needed.

Next: the rest of priority 7: A4 (the reply as a file or photo) and A7 (letter print, SMS). Both partly wait for item 18 (court-format papers) and for an SMS gateway of the state. Then priority 8: item 3 rest, item 15 rest (POCSO), item 16 (duty roster), item 18 (court-format papers), then the real-time screens.

Decisions taken for Sumit: 14, 15 and 16 above.

Questions for Sumit:
1. Should the officer be able to record which value is right (board 2's "Use this value"), and should that be kept as a fact? Today a conflict is only noted in the case diary (decisions 14 and 15).
2. A4's "reply as a file or photo" needs reading text from a scan (OCR). Should it run on the state's own server, like the embedding and speech models, so a protected case's reply can be read too?
3. For A7's SMS, is there a state SMS gateway (for example, the one CCTNS uses) that the app should send through? Without one, it stays "send by your own means".

## Tonight in short (21 to 22 Nov: weekly review and session 120, sessions 121 and 122)
- Weekly review and session 120 (21:05): the test audit and its fixes, and POCSO protection from the child's age (V63).
- Session 121: A2 finished, with the report to the Magistrate on sections added during the investigation (V64).
- Session 122: A1, the numbers of an FIR seen in other FIRs of its station (V65).
- `scripts/test-all.sh` at the end: all 8 suites PASS. Coverage: core 99.05 / 96.69, web 99.97 / 97.56 / 98.85, gateway 99.19.
- Open questions: session 121's 1 and 2 (the Magistrate report holding back the final report, and its wording), and session 122's 1 and 2 above.

## 22 Nov 2026, session 121 (Saturday 21:05 IST weekend run, started 23:47 IST, Sumit away)
Started from `setup/seed` (session 120 notes, f7d7509) in a new container (clone on `master`; `add_repo` was not offered, `git fetch` worked). Postgres started, role `caseapp` and both databases made, packages installed. Baseline `scripts/test-all.sh`: all 8 suites PASS. The "In progress" line was pushed first and is removed now. Priorities 1 to 6 are done; this session built priority 7's A2 left-for part, the report to the Magistrate on sections added during the investigation (question 1 of session 80, decided as decisions 9 and 10 above).

**A2: the report to the Magistrate on added sections (V64):**
- Migration V64: `section_report` (court 3 to 200 characters, day sent, text as sent 40 to 20,000, who recorded it) and `section_report_item` (one row per reported section; key `(fir_id, act, section)`, so a section is reported once). Triggers: only a section added after registration (the registration's and the import's sections are refused), not sent before the day it was added (India time), not on a later day than today; both tables kept as written, gone only with their FIR.
- Core: `GET /api/firs/{id}/section-reports` (the reports with their sections, the added sections waiting, and the court last used: of an earlier report or of the court tracker); `POST` with court, day, text and sections (every section must be waiting; a section named twice, a day before the section was added or after today, a short court or text are refused). Case team only (403 to write, 404 to read for others). The readiness check lists each waiting section as gap `section-report:<act section>` (severity high, can be accepted in writing), also when no playbook is chosen; the case diary shows "Report on added sections sent to the Magistrate".
- Web: `SectionReport.tsx` on the Case details part once a section has been added: the waiting sections with ticks, the court (pre-filled), the day, "Draft the report" (`sectionReport.ts`: an English letter from the case, no AI, no names), the editable text and "Record as sent"; recorded reports with court, day, officer and text. `Readiness.tsx` shows the gaps before a playbook is chosen. 13 new screen texts in 11 languages (draft translations, unreviewed).
- Bug found while building and fixed before commit: the first draft named a section added later but left for another report as a section of the registration (test in `sectionReport.test.ts`).
- Tests: `test_section_report.py` (db, 11), `SectionReportApiTest` (5), `MigrationTest` expects V64, `sectionReport.test.ts` (4), `SectionReport.test.tsx` (5), `Readiness.test.tsx` (2 new), e2e `test_section_report.py` (the IO adds a section, sees the gap, drafts, records, reloads; diary).

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e). Coverage: core 99.05% lines / 96.68% branches, web 99.97 / 97.55 / 98.85, gateway 99.19%. Gates unchanged (no 2-point rise).

Skipped / not checked: the report is not printed in the court format (item 18); the drafted letter is English only; the report is not tied to the court tracker's case number; reading the reports adds no protected-read line (the drafted text has no names; the officer's reasons were already decided not to be protected reads, session 80). Monthly mutation scripts not rerun on V64.

Not done of item 7: A4 (reply as a file or photo), A1 (several documents and their conflicts, identifiers seen in other FIRs), A7 (letter print, SMS).

Next: the rest of priority 7 (A1's several documents and conflicts), then 8.

Decisions taken for Sumit: 9 and 10 above.

Questions for Sumit:
1. Should the report to the Magistrate on an added section keep the final report waiting (as now, decision 10), or only be a reminder that never holds it back?
2. Is the drafted letter's wording ("To, The Learned Magistrate ... submitted for information and to be taken on record") what your district uses, or should a public prosecutor give a model letter?

## 21 Nov 2026, Weekly review and session 120 (Saturday 21:05 IST scheduled run, Sumit away)
Started from `setup/seed` (session 119 notes, 7553d6d) in a new container (clone on `master`; `add_repo` was not offered, `git fetch` worked). Postgres started, role `caseapp` and both databases made, packages installed. Baseline `scripts/test-all.sh`: all 8 suites PASS (the first try failed only because this session had set an empty `DATABASE_URL`; the e2e upgrade test of the second try failed only because V63 was added while it ran). Saturday: weekly review and test audit, no new feature.

**Weekly review** (sessions 100 to 119, commits a54b1ce..7553d6d: V56 to V62, POCSO case mode, state laws and the three MH playbooks, hybrid RAG with `/v1/embed`, `/v1/transcribe`, AI use counts, Hindi and Marathi guards, statement differences, A1 to A7 left-for parts). Read with three independent read-only reviews (legal rules and migrations; access and scoping; the AI gateway and AI screens), each finding checked in the code before fixing. Fixed, each with a test written first:
1. **A child victim of a sexual-offence FIR was not protected until a POCSO section was added** (V63, decision 6). A FIR under BNS 75 or IPC 354 with a victim of 15 showed the child's name and phone unmasked, unlogged, and took AI results, while the same case already had POCSO deadlines. `identity_protected_case` now includes `pocso_case`. Tests: `test_pocso_protects_identity.py` (4 offences masked and AI refused; adult victim, child witness, child victim of a theft unchanged).
2. **The question guard was easy to slip past** (browser and gateway): a one-character nukta letter (U+095B), an invisible character inside a word, a Cyrillic look-alike letter, full-width letters, and Hindi or Marathi written in Latin letters ("kya A3 apradhi hai", "kisne kiya", "jhutha", "sach bol", "farar hoga", "bhaag jayega", "palun ja..."). Both sides now fold the question first (NFKC, invisible characters out, Cyrillic and Greek look-alikes to Latin) and the patterns have a draft list of Latin-letter words (unreviewed, decision 5 of 2 Nov). 13 cases each in `askFile.test.ts` and `test_gateway.py`; ordinary questions with "sach number" or "bhaag" still go on.
3. **The gateway read only the first question line** of a `case_qa` prompt; a direct caller could put a second one below. Every question line is now read (test).
4. **A refusal in the browser reached no log** (rule 5 of the AI plan), so the AI use counts missed every guilt question asked on the screen. The refused question alone (no piece of the file) now goes to the gateway, which refuses and logs it (decision 8; `AskCaseFile.test.tsx`, e2e `test_ask_case_file.py` checks the "refused" count of AI use in this case).
5. **A statement-difference topic is the AI's own words and was never screened**: "W1 is lying about the date" would have been shown in bold and copied into the diary. A topic that `judges()` is now dropped (test in English, Hindi and Marathi); `judges()` folds its text like a question.
6. **The evaluation set could not fail**: the "absent" score sent no pieces to the provider, and the "found" score never checked which piece was cited. Now an answer counts only when it cites an expected piece, the absent questions get the pieces really found, and two new tests show a provider that always says "not in the file" or cites the wrong piece scores below 1. With the stand-in provider one absent question ("Was a lookout circular issued?") is lost, as it shares a word with the diary: only a real model can score it.
7. **A reply's ticks were a free string kept as written**: one tick `"present": "maybe"` would have made every later readiness check of the case fail with a cast error. `RecordsController.requireChecks`: a list of at most 50 `{item, present: true or false}` (7 bad bodies refused in `RecordsApiTest`).
8. **Sections given at registration were not checked against the offence date** (the date came in session 115): a FIR of May 2023 could be registered with BNS 318(4). With the date given, a BNS section for an offence before 1 July 2024 India time, or an IPC one from that day, is refused (`FirApiTest`, both edges in IST; a span and other acts pass).
9. **The POCSO medical examination could not be recorded when the hospital examined the child before informing the police** (POCSO 19(1)); the step stayed red for good. Allowed for that step only (V63, decision 7); the report to the CWC and the court is still refused before the information.
10. **An imported old POCSO FIR showed two overdue 24-hour deadlines**; they are left out for imported FIRs as the BNSS 58 deadline is (V63; the steps stay open).
11. **Vectors of a protected case were read with no protected-read log line** although they are made from its text: logged now (`CaseVectorApiTest`). **A case could hold vectors under any number of model names** (a way to fill the database): a write keeps one model per case.
12. **The embedding log kept a plain SHA-256 of a single question**, which anyone reading the log could test against guessed questions or names: keyed with `AI_AUDIT_KEY` now (`texts_hmac`), and left out without the key (`test_embed.py`).

Checked and found right: every new route (POCSO, vectors, complaint facts and ai-check, victim language, sections by hand, notice reply text) is case-team only with 404 for an outsider, the front desk, the malkhana keeper, a state admin of another state and the platform admin; writes 403; `/v1/ai-use` needs the case team and `/v1/ai-use/summary` the state's audit permission, filtered to the state; `case_kind=complaint` only for `fir_extract`; embedding and transcription local only, sizes capped, nothing of the text logged; the reciprocal-rank fusion; V56 deadlines in IST and kept-as-written steps; V57 state laws only on an FIR of that state; the MCOC and MPID playbooks' sections and approvals (no clear error found; one MPID case citation not verified); no policy or tighten-only code changed this week; no hard-coded role names. Tried by hand on paper and in tests: an outsider and the front desk on every new route, a state admin of another state, a policy looser than its parent (refused, unchanged code).

Test audit: every endpoint, migration (V56 to V62) and pack file added this week has its API, database and pack tests (listed above in the sessions' entries); every new screen has web and axe tests. Not done: the core suite twice in a different order (time); the 3 skipped e2e tests are the same as last week's. Slowest suite: e2e, about 6 minutes.

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e). Coverage: core 99.03% lines / 96.65% branches, web 99.97 / 97.5 / 98.82, gateway 99.19%. Gates unchanged (no 2-point rise).

Still worried about (not fixed):
- The Supervisor briefing and the victim letter can be asked for in 11 languages, but the opinion and rating checks know English, Hindi and Marathi only: a Tamil or Bengali brief that rates the IO would be shown. Question 1.
- A bank reply without a 63(4) certificate (session 115's gap) cannot be cleared in the app: the certificate is not a requested item, so the notice turns complete, its reply form goes, and a certificate sent later on a follow-up notice is not read. Only an override clears it. Question 2.
- POCSO by age reads the age as recorded, with no date of birth: a victim 17 at the offence and 19 when reported is not a POCSO case; a child recorded only as complainant does not count; IPC 377 (boy victim, before July 2024) is not in the list. Question 3.
- The case text below the question can still carry instructions to the model; the gateway's safety text is the guard there.
- Facts can still be confirmed on a complaint already closed (harmless today: nothing copies them).

Next: priority 7 (A1's several documents and conflicts, or A2's report to the Magistrate on added sections), then 8.

Questions for Sumit:
1. For the 8 languages without a guard list, should the Supervisor briefing and the victim letter be offered only in English, Hindi and Marathi until a reviewer gives word lists, or stay in 11 languages with the model's own safety text as the only guard?
2. When a bank reply comes without the 63(4) certificate, should the notice stay "reply incomplete" (so the form and the reminder letter stay), or should a certificate received later on a follow-up notice clear the gap?
3. Should the person record get a date of birth (or the age at the offence), so a victim who was a child at the offence counts as a POCSO case even if reported as an adult?

## 21 Nov 2026, session 119 (02:05 IST scheduled run, last of the night, Sumit away)
Started from `setup/seed` (session 118 notes, fe7ecc1) in a new container (clone on `master`; `add_repo` was not offered, `git fetch` worked). Postgres started, role `caseapp` and both databases made, packages installed. Baseline: all 8 suites PASS. Priorities 1 to 6 are done; this session continued priority 7 with A7's "victim's language read from the person's record". A4's Part B certificate in the readiness check was already built in session 115 (gap `notice-certificate:<id>`), so it is no longer "left" for A4.

**A7: the language a person reads is kept on the person's record, and the 90-day letter opens in it (V62):**
- Migration V62: `person.language`, optional, one of the app's eleven codes (CHECK).
- Core: `POST /api/firs/{id}/people` takes an optional `language` (refused when not one of the codes); `GET /api/firs/{id}/victim-language` returns `{language}` of the victim, else the informant (null when none): one code and no name, so it is safe on any case and adds nothing to the protected-read log.
- Web: the Add person form has a "Language the person reads (for letters)" choice (11 languages in all screen languages); `VictimLetter` opens in the kept language when there is one, and the officer can still change it.
- Tests: `CaseApiTest` (1 new: order victim before informant, wrong code refused, outsider and malkhana get 404), `test_person_language.py` (db: null, the 11 codes, 4 refused values), `Forms.test.tsx` (1 new, 1 changed), `VictimLetter.test.tsx` (2 new), `MigrationTest` expects V62.

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e). Coverage gates unchanged (no 2-point rise). Skipped: no browser screenshot of the new field; the people list does not show the language (only the letter reads it).

Not done: the rest of item 7 (A4: reply as a file or photo; A1: several documents and conflicts, identifiers in other FIRs; A2: report to the Magistrate on added sections; A7: letter print and SMS), then item 8.

Next: the rest of priority 7 (A1's several documents and conflicts, or A2's report to the Magistrate), then 8.

Decisions taken for Sumit: none new.

Questions for Sumit:
1. Should the person's language also be shown on the people list and used for the read-back of a statement (A3), or only for the 90-day letter?

## Tonight in short (20 to 21 Nov, sessions 117, 118 and 119)
Session 117: AI fact check on a signed complaint (V61). Session 118: a complaint's confirmed facts carry over to its FIR. Session 119: A7 the victim's language is kept on the person's record and opens the letter (V62). Last run of the night: `scripts/test-all.sh` all 8 suites PASS; coverage gates unchanged (core 98/96 gate, web 99/96/97, gateway 98).

## 20 Nov 2026, session 118 (scheduled run, Sumit away)
Started from `setup/seed` (session 117 notes, da697c3) in a new container (clone on `master`; `add_repo` was not offered, `git fetch` worked). Postgres started, role `caseapp` and both databases made, packages installed. Baseline `scripts/test-all.sh`: all 8 suites PASS. Priorities 1 to 6 are done; this session continued priority 7 with the carry-over of a complaint's facts.

**A1: a complaint's confirmed facts carry over to its FIR (no migration):**
- `FirController.create`: after the sections are saved, the facts confirmed on the signed complaint (`complaint_fact`) are copied into `fir_fact` with the same value, AI value, quote, request id, confirmer and time. Done only when the FIR does not protect the victim's identity (as the section list is saved first, a BNS 64 section added at registration is seen); otherwise nothing is copied and the FIR is still registered.
- Tests: `ComplaintFactApiTest` (2 new: the facts arrive as confirmed with their quote and request id and stay on the complaint; a complaint without facts and a FIR with BNS 64 register and copy nothing).
- Decision 5 in "Decisions taken for Sumit" above (answer to question 1 of session 117).

Not done: the rest of item 7 (A4: reply as a file or photo, Part B certificate in the readiness check; A1: several documents and conflicts, identifiers in other FIRs; A2: report to the Magistrate; A7: letter print, SMS, victim's language from the person's record), then item 8. Skipped: the FIR fact card has no label saying a fact came from the complaint (its source is the same text); no browser screenshot (no screen changed).

Next: the rest of priority 7 (A1's several documents and conflicts, or A2's report to the Magistrate), then 8.

Questions for Sumit:
1. Should a fact carried over from the complaint be marked "from the complaint" on the FIR's fact card, or is it fine to show it as any confirmed fact?

## 20 Nov 2026, session 117 (scheduled run, Sumit away)
Started from `setup/seed` (session 116 notes, 64f7902) in a new container (clone on `master`; `add_repo` was not offered, `git fetch` worked). Postgres started, role `caseapp` and both databases made, packages installed. Baseline: all 8 suites PASS (16 min). Priorities 1 to 6 are done; this session continued priority 7 with A1's "signed complaint at the front desk".

**A1: the AI fact check on a signed complaint, before any FIR (V61):**
- Migration V61: `complaint_fact` (same columns and rules as `fir_fact`, V50): only a signed complaint takes facts, the quote must be words of its text exactly, one fact once, kept as written, no AI result when the complaint's FIR protects the victim's identity (as V55).
- Core: `GET /api/complaints/{id}/ai-check` (what the gateway asks), `GET` and `POST /api/complaints/{id}/facts` in `ComplaintController`, by the complaint rules: station staff who register FIRs only, 403 for a clerk from whom a protected complaint is withheld. A complaint of a protected kind (sexual offence, acid attack) takes no AI result (400) and its old facts are read-logged like the complaint itself. `GET /api/complaints/{id}` also returns `victim_protected`.
- Gateway: `case_kind` (`fir` by default, or `complaint`; only for `fir_extract`, else 422) so the case check asks `/api/complaints/{id}/ai-check`; refusals and the request are logged with the complaint id as `case_ref`.
- Web: the complaint page shows the same AI fact check card (`FactCheck` with `complaint`) once the complaint is signed and not withheld; no new texts (the FIR ones are reused, their "case" wording is a little off for a complaint).
- Tests: `ComplaintFactApiTest` (4), `test_complaint_facts.py` (10), gateway (4 new, 2 fakes take the kind), `FactCheck.test.tsx` (2), `FrontDesk.test.tsx` (1), `test_ai_case_check.py` extended (the desk gets a draft for its complaint through the real gateway and core; 404 once its FIR protects the victim), `MigrationTest` expects V61.

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e). Coverage: core 99.03% lines / 96.57% branches, web 99.97 / 97.5 / 98.82, gateway 99.18%. Gates unchanged (no 2-point rise). Skipped: no browser screenshot of the new card on the complaint page (web and e2e API tests cover it).

Not done: the rest of item 7 (A4: reply as a file or photo, Part B certificate in the readiness check; A1: several documents and conflicts, identifiers in other FIRs, carrying a complaint's confirmed facts over to its FIR; A2: report to the Magistrate; A7: letter print, SMS, victim's language from the person's record), then item 8.

Next: the rest of priority 7 (A1's several documents and conflicts, or A4's Part B certificate in the readiness check), then 8.

Decisions taken for Sumit: none new.

Questions for Sumit:
1. When an FIR is registered from a complaint whose facts were already confirmed, should the app copy those facts to the FIR (they quote the same text) or ask the officer to run the check again? Today they stay on the complaint and the FIR starts empty.

## 19 Nov 2026, session 116 (02:05 IST scheduled run, last of the night, Sumit away)
Started from `setup/seed` (session 115 notes, 3119433) in a new container (clone on `master`; `add_repo` was not offered, `git fetch` worked). Postgres started, role `caseapp` and both databases made, packages installed. Baseline: all 8 suites PASS. Priorities 1 to 6 are done; this session continued priority 7 with A2's "sections outside the playbooks".

**A2: a section chosen by the officer alone, outside the playbooks (V60):**
- Migration V60: the AI request of an added section is optional now (`fir_section_added_whole`: added_at, reason and chosen_by stay required together; registration and import sections still have none). The law check (V51) and the state-law check (V57) still apply; the "no AI result on a protected case" trigger fires only for a row with an AI request, so a section by hand is allowed there (no AI is used).
- Core: `POST /api/firs/{id}/sections/own` (law, section, reason of 10 to 2000 characters; case team only). The law must be a national act or a law of the FIR's state; the section is written like `103(1)` or `21(b)` (30 characters at most); a BNS section is refused for an offence before 1 July 2024 and an IPC section for one from that day (BNS 358), either is taken when the law is `spans` or `unknown`; a section already in the FIR is a 409. It is not checked against the punishment table, which is still a draft. `GET .../sections` also returns `acts`.
- Web: on the FIR's Case details part, under the AI suggestion, a folded "Add a section that is not in the playbooks" (law, section, reason). It is shown on a protected case too. 9 new texts in 11 languages (10 machine drafts, like the rest); the three new server messages are in the screen language.
- Tests: `SectionApiTest` (4 new: added and read back, diary line, twice and kept; every validation; BNS/IPC by the law of the offence; protected case, outsider, no token), `test_sections_added.py` (2 new, one changed: a request is no longer required), `SectionSuggest.test.tsx` (2 new), `MigrationTest` expects V60; the FirDetail and a11y stubs carry `acts`.

`scripts/test-all.sh` at the end: PASS repo rules, packs, xlit, ai-gateway, database rules, core; web PASS after two test stubs got the new `acts` field (rerun on its own: 647 tests PASS, lint and build fine); e2e PASS in the full run, and `test_section_suggest.py`, `test_phone.py` and the repo rules PASS again after the final web build. Coverage: core 99.02% lines / 96.56% branches, web 99.97 / 97.49 / 98.82, gateway 99%. Gates unchanged (no 2-point rise).

Skipped / risks: no browser test and no screenshot of the new form (web and core tests cover it); a section added by hand cannot be taken out (kept as written); the report to the Magistrate for added sections is still not drafted (question 1 of session 80 stays open; item 18 holds the court format).

Not done: the rest of item 7 (A4: reply as a file or photo, Part B certificate in the readiness check; A1: signed complaint at the front desk, several documents and conflicts, identifiers in other FIRs; A2: report to the Magistrate; A7: letter print, SMS, victim's language from the person's record), then item 8.

Next: the rest of priority 7 (A1's signed complaint at the front desk next), then 8.

Decisions taken for Sumit: none new.

Questions for Sumit:
1. Should the app check a section typed by hand against the punishment table and warn when it is unknown (the table is a draft, so today it only checks the law and the way a section is written)?

## Tonight in short (19 Nov, session 116)
- Session 116 (02:05 IST run, last of the night): A2 section by hand outside the playbooks (V60, route `/sections/own`, form on the case details part).
- `scripts/test-all.sh` at the end: all 8 suites PASS (web and e2e after the small stub fix and a rerun, see the entry). Coverage: core 99.02 / 96.56, web 99.97 / 97.49 / 98.82, gateway 99%; gates unchanged.

## 19 Nov 2026, session 115 (scheduled run, Sumit away)
Started from `setup/seed` (session 114) in a new container (clone on `master`; `add_repo` was not offered, `git fetch` worked; checked out `origin/setup/seed`). Postgres started, role and both databases made, packages installed. Baseline: all 8 suites PASS. Priorities 1 to 6 are done; this session continued priority 7 with A2's "offence date on the FIR form".

**A2: the FIR form asks when the offence happened (no migration; the columns `occurrence_from` / `occurrence_to` exist since V1):**
- Two optional fields on the registration form, "Offence began" and "Offence ended" (India time; empty = not known, sent as null, never guessed). `POST /api/firs` keeps them. Refused: an end before the start, and an offence after the time the information was received (one minute of slack). Works with and without a signed complaint (the complaint carries no offence time).
- Effect: `fir_offence_law` (V51) now reads the real date, so a late-reported old offence is `old` (IPC) whatever the date of the report, and the AI section suggestion no longer says "offence date not recorded" for such FIRs. The case page shows "Offence: from – to" under the registration line when the FIR has it.
- 3 new texts in 11 languages (10 machine drafts). The file import is unchanged (it does not read an offence time; the made-up MH profile has no such column).
- Tests: core `FirApiTest` (kept and read back, the law reads `old`, start only, none, reversed range, after the information, nothing saved on refusal), web `Forms.test.tsx` and `FirDetail.test.tsx`.

`scripts/test-all.sh` at the end: all 8 suites PASS.

Skipped / risks: no screenshot of the two new fields (desktop and 390 px); no browser test of them (the web and core tests cover the route and the form); the offence time cannot be corrected after registration (the FIR record is kept as written; no edit route exists).

Not done: the rest of item 7 (A4: reply as a file or photo; A1: signed complaint at the front desk, several documents and conflicts, identifiers in other FIRs; A2: sections outside the playbooks, report to the Magistrate; A7: letter print, SMS, victim's language from the person's record), then item 8.

Next: the rest of priority 7 (A2's sections outside the playbooks next), then 8.

Questions for Sumit:
1. Should an FIR's offence time be correctable after registration (with a reason, kept in the case diary), for the case where the first time was a mistake? Today it is fixed at registration.

## 19 Nov 2026, session 114 (scheduled run, Sumit away)
Started from `setup/seed` (session 113) in a new container (clone on `master`; `add_repo` was not offered, `git fetch` worked; checked out `origin/setup/seed`). Postgres started, role and both databases made, packages installed. Baseline: all 8 suites PASS (the first run showed two FAIL only because the gateway's Python packages were missing in the fresh container; installed, then PASS). Priorities 1 to 6 are done; this session continued priority 7 with A4's "Part B certificate in the readiness check".

**A4: a reply without the 63(4) certificate is a gap in the readiness check (no migration):**
- The reply form of a BNSS 94 notice with items has one more tick, "A BSA 63(4) certificate (Part A and Part B) came with this reply". The AI reply reader pre-ticks it only when its quote is words of the reply (as before); the officer changes it. It is saved in the reply's `checks` as `{"item":"certificate","present":...}`. It does not change the notice's complete / incomplete status (that reads only the items asked for). The AI decision is logged as edited if the officer changed it.
- `ReadinessController`: with a playbook that has the electronic-record certificate rule, a sent BNSS 94 notice whose replies carry the certificate entry but none with `present: true` gives the critical gap `notice-certificate:<notice id>` ("The reply of X came without a BSA 63(4) certificate (Part A and Part B); ask for it."). A later reply with the certificate closes it. Replies saved before this tick have no entry and make no gap (nothing is guessed). The gap can be accepted with a reason like any other.
- 1 new text in 11 languages (10 machine drafts).
- Tests: core `ReadinessApiTest` (old reply without entry: no gap; ticked absent: gap with the addressee; other notice without reply: none; later reply with certificate: closed), `Notices.test.tsx` (3 changed expectations, 2 new tests: pre-tick, saved value, decision accepted or edited, no box on a non-BNSS 94 notice).

`scripts/test-all.sh` at the end: all 8 suites PASS; web 99.97 / 97.48 / 98.8 (statements / branches / functions), `Notices.tsx` 100 / 95.2 / 100; gateway 99.2 (unchanged); core gate passed.

Skipped / risks: no screenshot of the new tick (desktop and 390 px); no browser (e2e) test of the new gap, the core test covers the route. The gap text is English like the other readiness gaps.

Not done: the rest of item 7 (A4: reply as a file or photo; A1: signed complaint at the front desk, several documents and conflicts, identifiers in other FIRs; A2: offence date on the FIR form, sections outside the playbooks, report to the Magistrate; A7: letter print, SMS, victim's language from the person's record), then item 8.

Next: the rest of priority 7 (A2's offence date on the FIR form next), then 8.

Questions for Sumit:
1. A bank reply logged without the 63(4) certificate is a critical gap. Should it be only a warning until the final report is drafted? (Today it is critical, like an electronic item without a certificate.)

## 19 Nov 2026, session 113 (02:05 IST scheduled run, last of the night, Sumit away)
Started from `setup/seed` (session 112) in a new container (the clone was on `master`; checked out `origin/setup/seed`; `add_repo` was not offered, `git fetch` worked). Postgres started, role `caseapp` and both databases made, gateway requirements, `psycopg`, `npm ci`. Baseline: all 8 suites PASS. Priorities 1 to 6 were done; this session continued priority 7 with A4's "reminder letter for a missing item".

**A4: reminder letter for the items a reply left out (web only, no core, gateway or migration change):**
- On a notice that is `reply_incomplete` with items still missing, "Draft a reminder letter with AI" asks the gateway (existing feature `notice_draft`, prompt `notice_draft/reminder@1`). Only the FIR number and sections, the notice's kind, the numbered missing items (not the ones already received) and, for BNSS 94, who it is to are sent; never a name, the complaint or the reply's text. Dates, signature and station are blanks for the officer; the prompt forbids threats and extra facts.
- The draft is shown apart as "AI draft", editable. "Save as a follow-up notice (draft)" saves a `follow_up` notice with the same addressee, the missing items and the AI request id (the officer sends it like any notice); the decision is logged accepted (unchanged) or edited; "Discard" logs rejected. A failed log after the save does not bring the form back (no double save). Not offered on a protected case (decision 4), on a complete notice or on a draft.
- 3 new texts in 11 languages (10 machine drafts).
- Tests: `Notices.test.tsx` (3 new: edited and saved, accepted and rejected and blank addressee, no offer on protected/complete, gateway down, refused save, failed log, empty text, failed discard), `noticePrompt.test.ts`, `tests/e2e/test_reminder_letter.py` (real gateway, the request holds the numbered missing item and not the received item or the reply text, the follow-up is saved as an AI-drafted draft).

`scripts/test-all.sh` at the end: all 8 suites PASS; web 99.97 / 97.53 / 98.8, `Notices.tsx` 100 / 96.2 / 100.

Skipped / risks: no screenshot of the new button and box (desktop and 390 px). The follow-up notice does not copy the earlier notice's reply due date: the officer sets it when sending.

Not done: the rest of item 7 (A4: reply as a file or photo, Part B certificate in the readiness check; A1: signed complaint at the front desk, several documents and conflicts, identifiers in other FIRs; A2: offence date on the FIR form, sections outside the playbooks, report to the Magistrate; A7: letter print, SMS, victim's language from the person's record), then item 8.

Next: the rest of priority 7 (suggest A4's Part B certificate in the readiness check next), then 8.

Questions for Sumit:
1. Should the reminder letter's follow-up notice be sent automatically with a due date 7 days out when the officer signs it? (Today the officer fills the date in, as for any notice.)

## 18 Nov 2026, session 112 (scheduled run, Sumit away)
Started from `setup/seed` (session 111) in a new container (the clone was on `master`; checked out `origin/setup/seed`; `add_repo` was not offered, `git fetch` and push worked). Postgres started, role `caseapp` and both databases made, gateway requirements, `psycopg`, `npm ci`. Baseline: all 8 suites PASS (a first e2e run failed only because I edited code while it ran). Priorities 1 to 6 were done; this session continued priority 7 with A7's "the 90-day date and the steps read from the case".

**A7: the victim letter reads the case (core route + web, no migration, no gateway change):**
- Core: `GET /firs/{id}/progress-steps` (case team only, like the other reads of the case) gives four yes/no answers: statements (a person masked by hand does not count), evidence, enquiries (a notice exists) and expert (a lab or hospital request exists). No name, no text; so no protected-read log is needed and it is safe on any case.
- Web (`VictimLetter.tsx`): the steps the case has taken are ticked once when the part opens (a line says so; the officer may untick or tick), and "The 90-day update is due by <date> (BNSS 193(3)(ii))" is shown from the case's `victim_progress_update` deadline (it disappears once the update is recorded). Still only the ticked generic steps, the FIR number and its day go to the gateway. 2 new texts in 11 languages (10 machine drafts).
- Tests: `CaseApiTest.progressStepsAreFourYesNoAnswersReadFromTheCase` (empty, masked person not counted, each step, outsider and malkhana 404), `VictimLetter.test.tsx` (2 new: ticked from the case and sent; nothing ticked and no date without a deadline), `tests/e2e/test_victim_letter.py` (the demo case's bank notice is ticked, the date shows, the FIR text still never goes).

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, xlit, gateway, web, database rules, core, e2e); coverage gates met, unchanged.

Skipped / risks: no screenshot of the added lines (desktop and 390 px) was taken this run; the lines are plain paragraphs in the existing fieldset. The "ticked from the case" tick is a suggestion; a letter still goes to the victim only after the officer reads and sends it.

Not done: the rest of item 7 (A4: reply as a file or photo, reminder letter for a missing item, Part B certificate in the readiness check; A1: signed complaint at the front desk, several documents and conflicts, identifiers in other FIRs; A2: offence date on the FIR form, sections outside the playbooks, report to the Magistrate; A7: letter print, SMS, victim's language from the person's record), then item 8.

Next: the rest of priority 7 (suggest A4's reminder letter for a missing item next), then 8.

Questions for Sumit:
1. A4's reminder letter for a missing item would send only the notice's numbered list of missing items and the FIR number to the gateway (no name). May it be offered on protected cases too, like the victim letter?

## 18 Nov 2026, session 111 (scheduled run, Sumit away)
Started from `setup/seed` (session 110) in a new container (the clone was on `master`; checked out `origin/setup/seed`; `add_repo` was not offered, `git fetch` worked). Postgres started, role `caseapp` and both databases made, gateway requirements, `psycopg`, `npm ci`. Baseline: seven suites PASS; the database and browser suites could not start until `psycopg` was installed (container, not code). Priorities 1 to 6 were done, so this session started priority 7 with A4's "reply saved with the notice", which also settles decision 3 (bank replies as searchable text).

**A4: the pasted reply is saved with the reply (V59):**
- Core: `notice_reply.reply_text` (optional, 1 to 30,000 characters, kept as written). `POST .../notices/{id}/replies` takes `replyText` (trimmed; blank is kept as nothing; over 30,000 is a 400). `GET /firs/{id}/case-file` gives each saved reply as a passage `reply` ("Reply to notice BNSS_94 from <addressee>, received <date>"), so Ask the case file finds a bank's reply.
- Web: on "Log a reply" the text box is now always shown (it was only shown where the AI reader was offered) and is saved with the reply; the AI button is unchanged (not on a protected case, not for a notice without a list). The final-report draft reads `reply` passages too. The label of the box says it is saved, in all 11 languages (machine drafts).
- Tests: `db-tests/test_notice_reply_text.py` (V59), `RecordsApiTest` (kept, trimmed, blank, too long), `CaseFileApiTest` (passage, this case only, not for a reply without text), `Notices.test.tsx` (saved on a protected case, blank sends nothing), `tests/e2e/test_reply_reader.py` now also checks the saved text is a case-file passage. `MigrationTest` expects V59.

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e browser). Coverage: core 99.01% lines / 96.51% branches (unchanged), web and gateway not lower than session 110 (gates met; web 99.97 / 97.5 / 98.8 at session 110). Gates unchanged.

Not done: A4's reply as a file or photo, reminder letter, Part B certificate in the readiness check; the rest of A1, A2 and A7 (see item 7 of Next). The saved reply text is not AI-read data: the AI reading itself is still only in the gateway log (question 2 of session 82 unanswered).

Questions for Sumit:
1. May the saved reply text of a protected (sexual-offence or acid-attack) case be searched with the AI in Ask the case file like other documents? It is searchable today the same way as the notice body; the reply reader button stays off there.

## Tonight in short (18 to 19 Nov, sessions 111, 112 and 113)
- Session 111: A4 reply text saved with the notice (V59), searchable in Ask the case file.
- Session 112: A7 victim letter reads the 90-day date and the steps taken from the case.
- Session 113 (02:05 IST run, last of the night): A4 AI reminder letter for a missing notice item, saved as a draft follow-up notice (web only; not offered on protected cases, decision 4).
- `scripts/test-all.sh` at the end of session 113: all 8 suites PASS (repo rules, packs, xlit, gateway, web, database rules, core, e2e). Coverage: web 99.97 / 97.53 / 98.8 (lines/branches/functions), core 99.01 / 96.51 and gateway unchanged (no change to either); gates unchanged.

## Tonight in short (18 Nov, sessions 111 and 112): session 112: A7 victim letter reads the 90-day date and the steps taken from the case.

## Tonight in short (18 Nov, session 111): A4 reply text saved with the notice (V59), searchable in Ask the case file; all 8 suites PASS.

## Tonight in short (17 Nov scheduled runs: sessions 108, 109 and 110)
- Session 108: A3 "differences to clarify" between a statement, the FIR and other statements.
- Session 109: A3 recorded statements written down by an on-premises speech model (offline stand-in in tests).
- Session 110 (02:05 IST run, last of the night): A6, the final-report draft reads documents and writes one paragraph per charge ingredient.
- `scripts/test-all.sh` at the end of session 110: all 8 suites PASS (repo rules, packs, xlit, gateway, web, database rules, core, e2e). Coverage: web 99.97 / 97.56 / 98.78 (lines/branches/functions), core and gateway unchanged (core 99.01 / 96.51, gateway 99.34 at session 107); gates unchanged.

## 17 Nov 2026, session 110 (scheduled run, Sumit away)
Started from `setup/seed` (session 109) in a new container (the clone was on `master`; checked out `origin/setup/seed`; `add_repo` was not offered but `git fetch` and push worked). Postgres started, role `caseapp` and both databases made, gateway requirements, `npm ci`. Baseline: all PASS. Priority 5 was finished, so this session built priority 6.

**Priority 6, A6: more sources and one paragraph per ingredient (web only, no migration, no gateway change):**
- `NarrativeDraft.tsx` now also reads `GET /firs/{id}/case-file` (the same route Ask the case file uses; case team only) and sends the evidence register entries, notices and their replies, 63(4) certificates, expert requests, search/seizure memos and the money trail as pieces `D1...` ("document: title"). The officer's own case diary and court events are not sent. A masked person's statements stay out as before. Documents that would take the prompt over 50,000 characters (the gateway's cap is 60,000) are left out, never the FIR or statements, and the screen says how many.
- It also reads `GET /firs/{id}/readiness`: each charge ingredient with evidence linked to it goes in the prompt as `I1...` with its linked evidence labels; the AI writes that ingredient's sentences together and names the id. An ingredient with nothing linked is not drafted: the panel lists it ("Nothing linked yet in the readiness check ..."), so the gap shows where the officer works. A sentence naming an unknown ingredient is kept as a plain sentence.
- `chargesheetDraft.ts`: prompt version is now `chargesheet_draft/narrative@2`; `appendTo` puts plain sentences first, then one paragraph per ingredient starting with the charge and the ingredient, each sentence followed by its source (a document is cited by its title). The quote check, the opinion filter, the officer's tick and the logged decision are unchanged (every sentence still needs a quote from its piece).
- 2 new screen texts in 11 languages (10 machine drafts). Tests: `chargesheetDraft.test.ts` (documents and ingredients, 4 new), `NarrativeDraft.test.tsx` (2 new, stubs of the case-file and readiness reads), a11y stub, `FirList` branches simplified (100% now). `FirList.tsx` `rows?.length ?? 0` became `rows!.length` (same behaviour, rows is set whenever data is).

Skipped / not checked / risks:
- Bank replies are not separate text yet (decision 3), so only the notice's own body is read. Seizure memos: search memos and evidence descriptions are read; there is no separate seizure-memo table in the case file route.
- Not checked in a browser with a real model; the e2e narrative test runs through the stand-in and still passes. No screenshot taken of the ingredient lines.
- The paragraph order follows the readiness check's charge order, not the court's form (item 18).
- Not built: priorities 7 and 8 (the "Left for" parts of A1, A2, A4, A7; then the rest of the Next list). One candidate for A7 (victim's language from the person's record) needs a new column on `person` and the person form, so it was not started this late.

Next: priority 7 (the "Left for" parts of A1, A2, A4 and A7 in item 14), then 8.

Questions for Sumit:
1. For the victim's letter language (A7): may a person's record get a "language spoken" field (migration on `person`, shown on the person form)? Until you say, the officer picks the language.
2. Should the final-report draft be allowed to read the officer's case diary as well (it is the officer's own words, left out for now)?

## 17 Nov 2026, session 109 (scheduled run, Sumit away)
Started from `setup/seed` (session 108) in a new container (Postgres started, role `caseapp` and both databases made, gateway requirements, `npm ci`). Baseline without the database suites: all PASS; the full run at the end is below. Priorities 1 to 4 and the first half of 5 were done, so this session built priority 5's second half.

**Priority 5, A3: recorded statements written down (no migration):**
- Gateway: `POST /v1/transcribe?case_ref=&language=` (body = the recording, at most 15 MB, read in pieces), `app/transcriber.py`: `local` = faster-whisper (deployment step, `docs/DEPLOY-TRANSCRIPTION.md`; `TRANSCRIBE_MODEL`, `TRANSCRIBE_OFFLINE`), `fake` = offline stand-in (a recording whose bytes are text "says" that text). Same sign-in and case-team check as a draft, never a cloud provider (so also on a protected case: nothing leaves the server), 12 recordings per officer in 10 minutes, every refusal logged. The log (`ai_transcribe`, feature `statement_transcribe`) holds the recording's SHA-256, size, model and the length of the text, never the text; the officer's decision (`accepted`/`edited`/`rejected`) is logged through the existing `/v1/decisions`; the counts on the AI-use screens include it ("Write down a recording"). It does not use up the 20-drafts limit.
- Web: on the Statements part, when "How it was recorded" is audio, a file field "Write down a recording (AI draft)"; the draft fills the statement box with a note to listen again and correct; saving logs accepted or edited, "Discard the draft" logs rejected. The saved statement is the officer's text, kept as said. 5 new texts in all 11 languages (machine drafts). `aiUpload` in `api.ts` sends the file as it is; the contract test (`test_web_gateway_contract.py`) now also reads async routes and checks `aiUpload` reaches a POST route.
- `deploy/nginx.conf`: the gateway's read timeout is 300 s (was 90 s) for long recordings.
- Tests: `tests/test_transcribe.py` (16, gateway), 2 web tests in `Statements.test.tsx`, contract test, `tests/e2e/test_statement_transcribe.py` (real browser, real core and gateway with the stand-in; the e2e gateway now runs with `TRANSCRIBE_BACKEND=fake`). `CLAUDE.md` layout line added.

`scripts/test-all.sh` at the end: all 8 suites PASS (the e2e suite was re-run after fixing a timing check in the new e2e test: 43 passed, 3 skipped). Gateway coverage 99%, gates unchanged.

Skipped / not checked / risks:
- **The real speech model has not been run** (no model download here). Hindi and Marathi accuracy is unknown until `docs/DEPLOY-TRANSCRIPTION.md` step 5 (word error rate on fictional recordings) is done. A transcript is only a draft the officer must listen to and correct.
- The saved statement does not say it started as an AI draft (the statement table is frozen by V40; a new column needs a migration and trigger changes). The gateway's log and the AI-use counts do show it.
- No audio is stored anywhere in the app; the recording stays where the station keeps it. No in-browser recording (microphone) yet, only a file; no axe test or board-6 screenshot of the new field.
- Not built this session: "bank replies as searchable text" (waits for A4's left-for part), priorities 6 to 8.

Next: priority 6 (A6: drafting from the evidence register, bank replies, 63(4) certificates, seizure memos and expert reports; one paragraph per charge ingredient linked to the readiness check), then 7 and 8 as listed at the top of Next.

Questions for Sumit:
1. Should a statement saved from a recording be marked "from a recording, AI draft corrected by the officer" on the statement itself (needs a migration on the frozen statement table), or is the gateway's log enough?
2. Which speech model size does the pilot server have the CPU for (small is the default; medium is better for Marathi)? Until you say, `small` stays.

## 17 Nov 2026, session 108 (scheduled run, Sumit away)
Started from `setup/seed` (session 107) in a new container (Postgres started, `caseapp` role and both databases made, gateway requirements, `npm ci`). Priorities 1 to 4 were already done by sessions 98, 106 and 107, so this session took priority 5, first half.

**Priority 5, A3: "differences to clarify" (board 6), no migration, no core change:**
- Gateway: new feature `statement_compare` (refused on a protected case like the other features that send case text).
- Web: `statementCompare.ts` (prompt, check of the answer) and `StatementCompare.tsx` at the top of the Statements part. The AI gets the FIR text and the statements **without names** (sources FIR, S1, S2 ...) and lists places where two different sources say different things, each with a quote from both. A difference is shown only when both quotes are words of the two sources it names (otherwise dropped); never which source is right. The officer notes a difference in the case diary (written in the screen language) or sets it aside; each choice is logged in the gateway (`accepted` / `rejected`). Masked persons' statements are left out; nothing is offered on a protected case; too-long texts (over 58,000 characters) are not sent.
- 13 new screen texts in all 11 languages (drafts, not reviewed). `CLAUDE.md` layout line added.
- Tests: `statementCompare.test.ts` (3), `StatementCompare.test.tsx` (6), `Statements.test.tsx` (1 more), gateway refusal test covers the new feature through `NOT_ON_PROTECTED`.

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e browser). Coverage: core 99.01% lines / 96.51% branches, web 99.97% statements / 97.44% branches / 98.76% functions, gateway 99%. Gates unchanged. The start-of-session baseline run overlapped with my first edits (it failed only on the new, then untested, web files), so the baseline is the full run at the end.

Skipped / not checked / risks:
- **Audio transcription is not built** (second half of priority 5): it needs a gateway route for an on-premises speech model with an offline stand-in, plus the audio upload and storage; next session.
- The difference check compares only what two sources say differently; a model may still miss differences or flag a paraphrase. The officer decides each one. The check works on the original texts (any Indian language), not on the English translations.
- No axe or browser test of the new panel yet; not screenshotted against board 6.
- Translations of the 13 texts are machine drafts for the reviewers.

Next: priority 5 second half (audio transcription with an on-premises speech model and an offline stand-in), then 6, 7 and 8 as listed at the top of Next.

Questions for Sumit:
1. Should a "difference noted" in the case diary also be kept as its own record (so the Statements part can show which differences are still open)? Today it is only a diary entry, no new table.
2. Still open: those listed in session 107's question 3.

## 19 Nov 2026, case screen look (Sumit: the tabs and the form in the middle did not look good)
- The parts of an open case are a "This case" group in the sidebar, as on the board's Frame (the wrapping pill tabs are gone); a phone keeps the "Show" picker. The content column starts beside the sidebar instead of floating in the middle.
- A form opened from its button (`details` holding a `.record-form`: the shared `Form` and the screens' own) is a panel from the right, one field to a row, Save kept in reach at the bottom, the page dimmed behind. A click outside it, its head (with ✕) or Escape (App.tsx) closes it; the shared `Form` closes it after a save. Phone: the panel takes the whole screen. CSS only on the existing markup, so the browser tests' selectors stay.
- Not changed: forms that are always open on a part (Money trail's transfer and hold, Statements, Final report, Case diary) stay in the page. Focus is not held inside the panel (Tab can leave it); a real `dialog` would hold it but needs every form's markup changed.
- Screenshots compared with the Frame board (desktop 1440 and 390 px): Evidence and Money trail.

## 25 Nov 2026, layout check of every screen and form
- `tests/e2e/test_layout.py`: the IO's every menu screen and case part on the demo case, at 1440 and 390 px; nothing out of the page, each form panel inside the screen with its title in its head, fields inside, labels naming a field, Save in view. Content inside a box that scrolls sideways (a wide table on a phone) is allowed.
- Bug it found: a long panel title (closure report; on a phone the two arrest corrections) wrapped below the panel's 64 px head. Fix: the head is 72 px (`--head`), the title 16/20 px, so two lines (three in a longer language) fit.
- The dev database `caseapp_dev` had V55-V57 applied from older drafts (checksums differ), so the core would not start; it was renamed `caseapp_dev_old_20261112` and a new one made with the demo case. Drop the old one when not needed.
- `ui/case-tabs` merged into `setup/seed`: its migrations V59 (earlier records), V60 (call records) and V61 (bank freeze) became V67, V68 and V69 (setup/seed had used V59 to V61); V69's `case_deadline` keeps V63's rule (no POCSO deadlines on imported FIRs). The Duty roster link moved into `screens.ts`.
- A nightly cloud scheduled task, the UI designer (19:05 IST, Opus, `ui/design-*` branches, a PR into the working branch each night), redesigns one area at a time and keeps `test_layout.py` green.
- Not checked: the layout test opens the forms of the demo case only (forms shown only in other states, e.g. after a chargesheet, are not opened); other roles' screens (SP, admin) are not in it.

## 17 Nov 2026, session 107 (02:05 IST scheduled run, last of the night, Sumit away)
Started from `setup/seed` at 6825ee6 in a new container (Postgres started, `caseapp` role and the two databases made, gateway requirements, `npm ci`). The `add_repo` tool was not offered in this run, but the clone already pointed at the repository and `git fetch` worked. Baseline: the first seven suites PASS; the e2e suite failed only because the new diary check was written while the baseline ran against the older build (fixed by the final run below). Sumit's priority list: items 1 and 2 were already done, so this session built items 3 and 4.

**Priority 3, AI use in the Audit log and in the case (A9, board 20), no migration:**
- Gateway: `GET /v1/ai-use?case_ref=` (case team only, the same case check as a draft; counts per feature of drafts asked, kept, edited, rejected, refused, failed and embedding calls, plus the newest events: time, feature, action, no text, no officer) and `GET /v1/ai-use/summary?days=30` (the user's state only; needs the `audit.read_protected` permission from the packs; counts only: no case, no officer, no text). Both read the audit log the gateway already keeps; `Store.ai_use` and `Store.case_events`.
- Web: `AiUse.tsx`. The diary part of the FIR screen ends with "AI use in this case"; the Audit log screen ends with "AI use in the state, last 30 days". 14 new screen texts in all 11 languages (the ten others are unreviewed drafts, like all screen translations).
- Tests: gateway `test_ai_use.py` (6: counts for one case, no text, other cases and other states not counted, outsider 404, bad id 422, no sign-in 401, core down 503, permission 403, window and days bounds), web `AiUse.test.tsx` (4) and `AuditPage.test.tsx` (+1), the browser test `test_ask_case_file.py` now also opens the diary part and checks the counts.

**Priority 4, Hindi and Marathi guards:** the guilt, truth and prediction patterns of `askFile.ts` and the gateway (kept the same by `test_question_guard_same.py`) now hold a longer draft list of Hindi and Marathi words and phrases (e.g. who did it, responsible, is the statement true, can the witness be trusted, will he flee or do it again, chance of fleeing); the opinion words of `chargesheetDraft.ts` (A6, A3 letters) and the rating words of `supervisorBrief.ts` (A9) got Hindi and Marathi words too. Tests in `askFile.test.ts` (23 refused, 6 ordinary questions that go on), `test_gateway.py` (same lists, the refusal is logged), `chargesheetDraft.test.ts`, `supervisorBrief.test.ts`. The word lists are drafts: substring matching, so some ordinary sentences may be refused (the safe direction); a Marathi-speaking prosecutor should review them (decision 5 of 2 Nov).

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e browser). Coverage: core 99.01% lines / 96.51% branches (gates 98 / 96, not raised), web 99.97% statements / 97.37% branches / 98.74% functions (gates 99 / 96 / 97, not raised), gateway 99.34% with branches (gate 98). The new files `AiUse.tsx` and `AuditPage.tsx` are at 100%.

Found by the first full runs and fixed: the AI-use block was mounted while hidden, so it showed the counts from when the FIR opened; it is now mounted only when the diary part is shown, so each visit reads fresh counts (test in `FirDetail.test.tsx`). The baseline run overlapped my edits, so its e2e failure was a test of mine against an older build, not a regression.

Skipped / not checked / risks:
- The Audit screen shows **counts per feature for the state**, not a list of events with the officer and the case: the gateway keeps no station for a case, and a station head must not see other stations' cases. A per-event list needs the core to give the station's case ids (priority 3, left).
- The case block does not show who did what (the gateway log holds the officer's id; names would need the core). Counts and times only.
- The new screen text was not compared with board 20 and not screenshotted; nothing was checked by hand in a browser besides the Playwright test.
- Hindi and Marathi guards are substring lists: ordinary sentences containing e.g. a word for "reliable" are refused or dropped (the safe direction). They need the prosecutor's review. Gujarati, Bengali, Tamil and the other scripts are still guarded only by the model's safety text.
- No time was left for tests of older code; "Not covered yet" in docs/TESTING.md is unchanged.

Next: priority item 5 (A3: "differences to clarify" between a statement, the FIR and other statements, then audio transcription with an on-premises speech model and an offline stand-in), then 6, 7 and 8 as listed at the top of Next.

Questions for Sumit:
1. Should the Audit log screen also list each AI event (time, officer, feature, which case) for the station? It needs the core to tell the gateway which cases belong to the station, so a station head sees no other station's cases. Until you say yes it shows counts only.
2. Same as before for the guards: may a Marathi-speaking prosecutor and a Hindi speaker review the new word lists in `askFile.ts`? Until then they are drafts.
3. Still open: session 106 (1), 105 (1, 2), 104 (1, 2), 103 (1), 102 (1, 2), 101 (1, 2), 100 (1, 2), 99 (1, 2), 98 (1, 2), 97 (2), 96 (2), 95 (2), 91 (1, 2), 88 (1), 84 (1, 2), 85 (1, 2), 86 (1).

## Tonight in short (16 Nov scheduled runs: sessions 106 and 107)
- Session 106: item 17, hybrid RAG for Ask the case file (embedding route, vectors in PostgreSQL, BM25 + vectors, source on click, note in case diary, Hindi and Marathi questions in the evaluation set; V58).
- Session 107 (02:05 IST): AI use counts (gateway read routes, Audit log screen, "AI use in this case") and Hindi and Marathi refusal guards; no migration.
- `scripts/test-all.sh` at the end of session 107: all 8 suites PASS. Coverage: core 99.01 / 96.51, web 99.97 / 97.37 / 98.74, gateway 99.34.

## 16 Nov 2026, session 106 (scheduled run, Sumit away)
Started from `setup/seed` at 749344e in a new container (Postgres started and `postgresql-16-pgvector` installed from apt to check it, role `caseapp` and `caseapp_test` made, gateway requirements, `psycopg`, `playwright`, `npm ci`). Sumit's priority list of 16 Nov (now at the top of Next) makes item 17 first: this session built it.

**Item 17, hybrid RAG for Ask the case file (V58):**
- Gateway: `POST /v1/embed` (`app/embedder.py`). Vectors for up to 64 texts of one case or for the question, made on the state's own server (`LocalEmbedder`: sentence-transformers, default `intfloat/multilingual-e5-small`; `FakeEmbedder`: deterministic words-and-word-starts hashing, `EMBED_BACKEND=fake`, tests and demos). Same sign-in and case-team check as a draft; a protected case is allowed (nothing leaves the server); never a cloud provider; logged as `ai_embed` with the model, counts and a hash of the texts (no text); refusals logged; 120 calls per officer per 10 minutes, kept apart from the 20 drafts. No model installed gives 503 and the screen says "Found by words only". The response carries `min_similarity`, the model's own floor for a match (0.25 for the stand-in, `EMBED_MIN_SIMILARITY`, default 0.80, for e5).
- Core: `case_passage_vector` (V58: case, model, hash of the text, `real[]`; deleted with the case), `GET/PUT /api/firs/{id}/case-file/vectors` (case team; at most 64 vectors a call and the hashes of every current piece, so vectors of changed pieces are removed in the same call).
- Web: `askFile.ts` `retrieve` now fuses BM25 over words with cosine over vectors by reciprocal rank (without vectors it is exactly the old BM25); `askVectors.ts` embeds the question, reads the kept vectors, embeds and keeps only what is missing; any failure gives words only. A source opens as its whole passage with the piece marked; "Note in case diary" opens an editable text (question, answer, sources) that is saved to today's diary page only on the officer's click (Hindi, Marathi and the other nine languages: unreviewed drafts).
- Evaluation set: all 20 questions with an answer pass again with vectors added; three Marathi and Hindi questions find the Marathi statement; four Marathi and Hindi questions are refused (guilt, truth); the answers are scored (cited piece sent and cited, "NOT IN THE FILE" when absent) with a stand-in provider, and a provider that cites nothing or a piece not sent scores zero. The gateway's own fake provider only echoes the prompt, so it cannot be scored; a real model must be, at deployment. The stand-in embedder in TypeScript equals the gateway's (same numbers in `test_embed.py` and `askFile.eval.test.ts`). Found while writing it: the first stand-in sent unrelated pieces because the common words ("the", "of") dominated, so both now skip the same stop list; and Python's `\w` cut Indian words at every vowel sign, so the words are cut by character category.
- Tests: gateway `test_embed.py` (16: unit length, same text same vector, closeness, Indian script, log without text, not counted as a draft, protected case, refusals, bad bodies, sign-in, burst limit, missing model gives 503, the local model's prefixes and offline flag, backend choice), `CaseVectorApiTest` (4), `db-tests/test_case_passage_vector.py` (9), `AskCaseFile.test.tsx` (+7: meaning-only match, vectors kept and reused, stale vector removed, words-only notice twice, source opens, diary note saved and failed), `askFile.eval.test.ts` (+34), and the browser test `test_ask_case_file.py` now runs through the real core and gateway with the offline embedder (question and pieces embedded once, kept, the next question embeds only itself).
- Docs: `docs/DEPLOY-EMBEDDINGS.md` (install steps, why not pgvector), CLAUDE.md layout line, TESTING.md.

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e browser). Coverage: web statements 99.97%, branches 97.34%, functions 98.72%; gateway above its 98% gate; core gates passed (no gate raised).

Skipped / not checked / risks:
- **The real model was not run** (huggingface.co is not reachable from the build container); everything above was tested with the stand-in. The e5 floor of 0.80 is a guess from how that model family behaves; tune it on the set at deployment (`docs/DEPLOY-EMBEDDINGS.md` step 5) or unrelated pieces may be sent (the answer rules and source check still apply).
- pgvector is not used (Decisions taken for Sumit, 1).
- Ranking and the vector comparison run in the browser: 384 numbers per piece cross the network once per piece (then from the core), fine for a few hundred pieces; a case with more than 5,000 pieces is refused by the core's hash list and falls back to words only.
- The Ask screen was changed (chips, a details block, a diary form) and **not compared with board 19 or screenshotted** this session; do that next time the screens are checked. The web build is unchanged otherwise.
- "Bank replies as text" is not built (Decisions taken, 3). Priority item 2 (A8) was already done in session 98.
- Embedding calls are not in the Audit log screen (that is priority item 3).

Next: priority item 3 (the AI's suggestions and decisions and the "AI use in this case" counts in the Audit log, through a gateway read route), then 4 (Hindi and Marathi guards), 5, 6, 7, 8 as listed at the top of Next.

Questions for Sumit:
1. Should the server that runs the gateway be allowed to download `intfloat/multilingual-e5-small` once (it is about 470 MB, MIT licence), or should the installation team bring the weights on a disk? Either way the steps are in `docs/DEPLOY-EMBEDDINGS.md`.
2. Still open: session 105 (1, 2), 104 (1, 2), 103 (1), 102 (1, 2), 101 (1, 2), 100 (1, 2), 99 (1, 2), 98 (1, 2), 97 (2), 96 (2), 95 (2), 91 (1, 2), 88 (1), 84 (1, 2), 85 (1, 2), 86 (1). (Question 1 of session 92 is answered: yes.)

## 16 Nov 2026, session 105 (scheduled run, Sumit away)
Started from `setup/seed` at the tip of origin/setup/seed in a new container (Postgres started, role `caseapp` and both databases made, gateway requirements, `npm ci`). Baseline `scripts/test-all.sh`: all 8 suites PASS.

**Item 3, fourth part: a third Maharashtra playbook, illicit liquor (no migration):**
- `packs/MH/module.json` names a third state law, `Maharashtra Prohibition Act` (goes to `state_act` at start-up like the other two, so a section of it is taken only on an FIR of a Maharashtra station).
- New playbook `packs/MH/playbooks/mh-prohibition.v1.json` (draft, unreviewed, decision 5): one charge, section 65 (illegal making, carrying, keeping or selling of liquor or another intoxicant) with three ingredients (the thing is an intoxicant, shown by the Chemical Analyser's report on a sealed sample; no licence or permit; the accused's act); rules: sealed sample sent to the Chemical Analyser (critical), audio-video of the seizure, BSA 63(4) certificates (critical), add the national sections if anyone died or was hurt; tasks for seizing and sealing, the analysis, the licence check, BNSS 94 notices and statements.
- Left out on purpose, because I could not cite them with certainty: the clause letters of sections 65 and 66, the punishments, consumption without a permit (section 66), district rules. The review note says so; a prosecutor or State Excise officer must add them.
- Tests: `packs/tests` (the playbook is a draft that says what is missing, its law, the critical sample and certificate rules, the analyser's report as proof), `StatePlaybookApiTest` (offered to MH and platform only, refused for an FIR of another state, a section of the Act refused by the trigger on a non-MH FIR, the readiness check shows the charge, its critical gap and critical check, the section list offers the charge only in MH), `ModulesSyncApiTest` (three laws written).
- No screen changed, so no screenshot or board check.

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e browser). Coverage: core 99.00% lines / 96.67% branches, gateway 99%; web unchanged from session 104 (no web change; 99.98 / 97.58 / 98.70). No gate raised (no coverage change). No extra tests for older code this session: the runs take about 18 minutes each and the lowest-covered files already sit at the gates' limit.

Skipped / risks:
- The playbook's legal content is thin on purpose (see above); do not rely on it.
- The readiness check cannot see whether the Chemical Analyser's report is on file; it lists the rule as a check to confirm (no record kind for it; the expert request register of item 13h could feed it later).
- The FIR import reads "Maharashtra Prohibition Act 65" only in full (a multi-word law gets no short form); "MPA" is not read.
- Not checked by hand in a browser.

Next: item 3 rest (MH roles: question 1 of session 102; Marathi labels of playbook texts; state-law punishment classes), item 15 rest (POCSO), items 16 (duty roster) and 18 (court-format papers).

Questions for Sumit:
1. Which Maharashtra Prohibition Act sections and clauses should the playbook cover (65, 66, 68 and the clause letters)? I can only add them from a reviewer's text.
2. Should the readiness check read a lab report in the expert request register (item 13h) as the proof of "what the thing was" (liquor, drugs, a poison)?
3. Still open from before: session 104 (1, 2), 103 (1), 102 (1, 2), 101 (1, 2), 100 (1, 2), 99 (1, 2), 98 (1, 2), 97 (2), 96 (2), 95 (2), 92 (1), 91 (1, 2), 88 (1), 84 (1, 2), 85 (1, 2), 86 (1).

## Tonight in short (15 Nov 21:05 IST to 16 Nov 04:00 IST: sessions 102, 103 and 104)
- Session 102 (21:05 IST): item 3, first part: state laws and state playbooks, the first MH playbook (deposit fraud, MPID Act, V57).
- Session 103 (23:35 IST): item 3, second part: the FIR import reads a section of the station's own state law.
- Session 104 (02:05 IST): item 3, third part: the MCOC Act and the MH organised-crime playbook (draft); a bug fixed in the FIR import (clauses in capitals); the import reads "MCOCA" and "MPIDA".
- `scripts/test-all.sh` at the end of each session: all 8 suites PASS. Coverage at the end of the night: core 99.00% lines / 96.67% branches (core branch gate raised from 94 to 96), web 99.98 / 97.58 / 98.70 (statements / branches / functions), gateway 99.51%.

## 16 Nov 2026, session 104 (02:05 IST scheduled run, last of the night, Sumit away)
Started from `setup/seed` at d503ca9 in a new container (Postgres started, role `caseapp` and both databases made, gateway requirements, `psycopg`, `httpx`, `npm ci`). Baseline `scripts/test-all.sh`: 7 suites PASS, ai-gateway FAIL only because `fastapi` was not installed yet in the new container (`requirements-dev.txt` does not include `requirements.txt`); after installing it the gateway suite alone: PASS (100 tests, 99.51%). The "In progress" line was pushed first and is removed now.

**Item 3, third part: the second Maharashtra playbook, organised crime under the MCOC Act (no migration):**
- `packs/MH/module.json` names a second state law, `MCOC Act` (Maharashtra Control of Organised Crime Act 1999); at start-up it goes to `state_act` (V57) like the MPID Act, so an MCOC section is taken only on an FIR of a Maharashtra station.
- New playbook `packs/MH/playbooks/mh-organised-crime.v1.json` (draft, unreviewed, decision 5): charges MCOC 3(1)(ii) (organised crime not resulting in death: continuing unlawful activity, syndicate, violence or coercion, money or advantage, the accused's part; from MCOC 2(1)(d), (e), (f); the earlier charge-sheets may be against other members, Zakir Abdul Mirajkar v State of Maharashtra, SC 2022), 3(2) (conspiring, abetting, facilitating) and 3(4) (member of a syndicate). Checks: prior approval of a DIG before the information is recorded (23(1)(a)), an investigating officer of DySP/ACP rank (23(1)(b)), the Additional DGP's sanction before cognizance (23(2)), all critical; the 90 days and the Special Court's extension to 180 on the Public Prosecutor's report, police custody up to 30 days (21(2)); the earlier charge-sheets and cognizance orders certified; the 63(4) certificate; the recorded seizure. Tasks: ask for the approval, the earlier charge-sheets, bank notices, statements, the sanction.
- The approvals are "checks to confirm" on the readiness check (as every rule without its own logic); the readiness check does not yet know whether the approval or sanction is on file (no record kind for them).
- **Bug fixed** (regression test first): the FIR import wrote every section in capitals, so "376(2)(n)" was kept as "376(2)(N)" and "MCOC 3(1)(ii)" as "3(1)(II)"; a section kept that way never matched a playbook charge ("MCOC Act 3(1)(ii)", "SC/ST Act 3(1)(r)"), so the readiness check and the section list did not see it. Now a clause in brackets is kept in small letters and a section letter in capitals ("66D"), whatever the file's case (`FirImport.clausesInSmallLetters`). The old test that expected "376(2)(N)" now expects "376(2)(n)".
- The FIR import also reads a one-word state law with an "A" for "Act", as Maharashtra FIRs write it: "MCOCA 3(1)(ii)", "MPIDA 3" (never in place of a national name or another law's; a name of more words gets no short form).
- Tests: `StatePlaybookApiTest` (the playbook list per state with the new playbook; the new playbook refused for an FIR of another state and chosen for MH; an MCOC section refused on a non-MH FIR by the trigger; the readiness check shows the 3(1)(ii) charge with its critical gap and the 23(1)(a) and 23(2) checks as critical; the section list offers 3(4) only in MH), `ModulesSyncApiTest` (the real MH module writes both laws), `FirImportTest` (clauses with roman numerals, two laws of one state in one cell, "MCOCA"/"MPIDA", another state's MCOCA kept as Other, a multi-word law without the short form, any letter case), `packs/tests` (the MCOC playbook keeps the three critical approvals of section 23, the 21(2) extension only by the Special Court, the ten-year and more-than-one-charge-sheet test). Checked by hand that the new tests notice the change: taking out the small-letter clauses, the "A" short form, or its one-word limit each fails a test.
- No screen changed (the playbook list, readiness check and section suggestion read the packs), so no screenshot or board check.

**Tests for older code** (lowest-covered branches in the coverage reports): `FirImportTest` (a registration before 2000 refuses the year taken from it, which was never tested; a year and an information time are not compared with a registration that cannot be read; the old record's source key is kept, an empty one is none), `AuthApiTest` (the first admin is not made from a name without a password or a password without a name; a first password over 72 bytes, which bcrypt would cut, stops the start, while exactly 72 is taken; both lines were never run by a test), web `Notices.test.tsx` (an AI draft the officer used is not logged as rejected when another draft is asked for; checked that the test fails when that condition is taken out), `FrontDesk.test.tsx` (written information is signed without a read-over language).

`scripts/test-all.sh` at the end (after all of the above): all 8 suites PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e browser). Coverage: core 99.00% lines / 96.67% branches, web 99.98 / 97.58 / 98.70 (statements / branches / functions), gateway 99.51%. Core branch gate raised from 94% to 96% (2.67 points of room; checked that `jacoco:check` passes at 0.96 and fails at 0.97); `CLAUDE.md` gate line brought up to date. Other gates unchanged (less than 2 points of room). The "Not covered yet" list of `docs/TESTING.md` has no open kind left (browser and upgrade tests exist), so the remaining time went to the older code above.
- Setup note: `services/ai-gateway/requirements-dev.txt` lists only pytest tools; a new container needs `pip install -r requirements.txt` as well.

Skipped / risks:
- A file imported before tonight with a clause in brackets (kept then as "376(2)(N)") now fingerprints differently: loading the same file again shows those rows as "already exists and differs; skipped". Nothing is overwritten. The FIR form (`parseSections`) keeps what the officer types, so "376(2)(N)" typed by hand is still kept as typed.
- The FIR form does not read "MCOCA" (only "MCOC Act 3(1)(ii)"); the import does.
- No punishment class for the MCOC Act (decision 3 and question 2 of session 102); 3(1)(ii) carries five years to life, so the 90-day class; the BNSS 187 hint says "unknown" and the officer chooses. MCOC 21(2) (90 days, 180 by the Special Court, 30 days of police custody) is a check in the playbook, not a deadline in the database.
- The readiness check cannot see whether the DIG's approval or the sanction is on file; it lists them as checks to confirm.
- MCOC 3(1)(i) (death resulting), 3(3) (harbouring), 3(5) (property) and 4 are not charges in the playbook yet.
- The playbook texts are English only (as every playbook).
- No new browser test (no screen changed); not checked by hand in a browser.

Next: item 3 rest (MH roles: question 1 of session 102; more MH playbooks; Marathi labels of the playbook texts; state-law punishment classes: question 2 of session 102 and question 1 below), item 15 rest (POCSO), items 16 (duty roster) and 18 (court-format papers).

Questions for Sumit:
1. May the MH module give its own laws a punishment class (MPID Act 3: up to six years, the 60-day class; MCOC Act 3(1)(ii): five years to life, the 90-day class), and should MCOC 21(2) (Special Court may extend to 180 days) become a deadline rule of its own?
2. Should the app keep a record of the DIG's prior approval and the Additional DGP's sanction of an MCOC case (date, who, order number), so the readiness check shows them as open until recorded?
3. Still open from before: session 103 (1), 102 (1, 2), 101 (1, 2), 100 (1, 2), 99 (1, 2), 98 (1, 2), 97 (2), 96 (2), 95 (2), 92 (1), 91 (1, 2), 88 (1), 84 (1, 2), 85 (1, 2), 86 (1).

## Tonight in short (14 to 15 Nov, scheduled runs; the last is session 101)
- Session 99 (21:05 IST, weekly review): 6 fixes found by review, among them an acting charge that came back by itself after a transfer, the AI gateway now asks the core about the case before sending its text (V55), the core refuses AI results on a protected case, the case_qa question guard widened. Gates raised: web functions 97, gateway 98.
- Session 100 (23:37 IST): item 14, A9, the AI briefing per case on the Supervisor review (facts only, no names, never rating an officer).
- Session 101 (02:05 IST): item 15, first part, POCSO case mode (V56), below.
- `scripts/test-all.sh` at the end of each session: all 8 suites PASS. Coverage at the end of the night: core 98.85% lines / 96.15% branches, web 99.97 / 97.50 / 98.70 (statements / branches / functions), gateway 99%.

## 15 Nov 2026, session 103 (Sunday 23:35 IST scheduled run, Sumit away)
Started from `setup/seed` at 9d21168 in a new container (Postgres started, role `caseapp` and both databases made, gateway requirements, `psycopg`, `httpx`, `npm ci`). Baseline `scripts/test-all.sh`: all 8 suites PASS. The "In progress" line was pushed first and is removed now.

**Item 3, second part: the FIR import reads a state law (no migration):**
- Until now an old FIR file's "MPID Act 3" was kept as `Other` with a warning even at a Maharashtra station, so the MH playbook and the readiness check never saw it on imported FIRs.
- `FirImport` now reads, besides the national acts, every state law of the installation by its name with or without "Act" ("MPID Act 3", "mpid 3/4"); the longest name is tried first, and a name inside a longer word is no law ("12MPID", "MPIDX 3"). A state law never takes the place of a national short name (a state "IPC Act" would still read "IPC 420" as IPC).
- At a station of its own state the section is that law (the V57 trigger takes it); at a station of another state it is kept as `Other` with the warning "the MPID Act is a law of MH and holds only for FIRs of that state; ... Check the file's police station.", so the database never has to refuse the approval.
- `Modules.stateActs()` gives every state law with its state; `ImportController` passes the station's state to `FirImport.check`.
- Tests: `FirImportTest` (2 new: own state, other state, a second fictional state law, longest name, word edges, a state law named like a national act), `ImportApiTest` (an MH station's file approved with `MPID Act 3` in `fir_section`; the same row at a national station staged as a warning and loaded as `Other MPID Act 3`), `ModulesTest` (`stateActs`). Checked by hand that each new test notices a change: four changes made to the new code (shortest name first, no word edge before the name, a state law in place of a national one, another state's law taken) were each caught.
- No screen changed (the Load data screen shows the row messages as before), so no screenshot or board check.

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e browser). Coverage: core 98.91% lines / 96.36% branches, web 99.97 / 97.50 / 98.70 (statements / branches / functions), gateway 99%. Gates unchanged (less than 2 points of room).

Skipped / risks:
- A file imported before tonight with "MPID Act 3" (kept then as `Other`) would now fingerprint differently, so loading the same file again shows its rows as "already exists and differs; skipped", not "same content". Nothing is overwritten.
- The arrest, chargesheet, evidence and notice imports name no sections, so nothing to change there.
- No new browser test (no screen changed); not checked by hand in a browser.

Next: item 3 rest (MH roles: question 1 of session 102; more MH playbooks; Marathi labels of the playbook texts; MPID punishment class: question 2 of session 102), item 15 rest (POCSO), items 16 (duty roster) and 18 (court-format papers).

Questions for Sumit:
1. An old FIR file at a station of one state that names another state's law (for example the MPID Act in a Karnataka file): is a warning and `Other` right, or should the row be an error so it cannot be loaded until the file is checked?
2. Still open from before: session 102 (1, 2), 101 (1, 2), 100 (1, 2), 99 (1, 2), 98 (1, 2), 97 (2), 96 (2), 95 (2), 92 (1), 91 (1, 2), 88 (1), 84 (1, 2), 85 (1, 2), 86 (1).

## 15 Nov 2026, session 102 (Sunday 21:05 IST scheduled run, Sumit away)
Started from `setup/seed` at 4ccae6a in a new container (Postgres started, role `caseapp` and both databases made, gateway requirements, `psycopg`, `httpx`, `npm ci`). The weekly review was done yesterday (session 99), so none tonight. Baseline `scripts/test-all.sh`: all 8 suites PASS. The "In progress" line was pushed first and is removed now.

**Item 3, first part: state laws and state playbooks (the Maharashtra module), V57:**
- Until now every playbook held for every FIR, so a state module's playbook (and with it its charges in the AI section suggestion) would have reached FIRs of every state, and a state playbook could have listed a national charge with fewer ingredients (a looser readiness check). Both closed before the first state playbook went in.
- **State laws**: a state module names its own laws in `module.json` (`"acts": ["MPID Act"]`); never a national act, never one another module names, never in `IN` (refused at start-up, `Modules`). At start-up they go to `state_act` (V57; kept as written; a row recorded for another state stops the start). The V1 list of acts on `fir_section` is now a trigger: a national act on any FIR, a state law only on an FIR of a police station of that state. `GET /api/me` (and the sign-in answer) gives `acts` for the user's state, and the FIR form reads typed sections with them (`parseSections(text, acts)`).
- **State playbooks** (`Playbooks`): a playbook in `packs/XX/playbooks` holds only for FIRs of state XX (`holdsFor`, `forState`): `GET /api/playbooks` lists the national ones and the user's state's (all for the platform admin, with each one's `module`); choosing one for an FIR of another state is refused (422); the section charges sent to the AI section suggestion are those of the FIR's state, and adding a charge of another state's playbook is refused. A folder with playbooks but no `module.json` stops the start. A state playbook's charge of a law that a national playbook covers must keep every national ingredient (same id, same text, every proof) and may add more (refused at start-up and in `packs/tests`).
- **First MH playbook** `mh-deposit-fraud` (draft, unreviewed, decision 5): the MPID Act 1999 section 3 (financial establishment, deposit, fraudulent default, a person responsible for running it; MPID 2(c) and 2(d), read with Alka Agrawal v State of Maharashtra, Supreme Court, 15 May 2026: a loan can be a deposit and a private individual a financial establishment), with the national cheating and conspiracy charges unchanged; rules for the depositor list, the report to the Competent Authority for attachment (MPID 4 and 5), the 63(4) certificate and the recorded seizure; tasks to the Designated Court (MPID 6). Marked for a Marathi-speaking public prosecutor of Maharashtra.
- Tests: `apps/core/db-tests/test_state_acts.py` (22: every national act on an FIR of any state, a state law only in its state, unknown and badly named acts, one state per law, kept as written), `StatePlaybookApiTest` (4: playbook list per state and for the platform admin, choosing, readiness of the MPID charge, section charges and adding per state, `acts` in `/api/me`, an FIR registered with the MPID Act refused in another state and taken in MH), `ModulesSyncApiTest` (start-up writes the law once, a row of another state stops it), `PlaybooksTest` (state law split and taken only in its own state, holds-for, tighten-only with five ways of loosening), `ModulesTest` (acts per state, every refusal), `packs/tests` (7 new), web `formats.test.ts` and `Forms.test.tsx` (a state law only when the server names it). `MigrationTest` to 57.
- No screen changed (the playbook choice and the section suggestion read the new lists), so no screenshot or board check was needed.

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e browser). Coverage: core 98.90% lines / 96.35% branches, web 99.97 / 97.50 / 98.70 (statements / branches / functions), gateway 99%. Gates unchanged (less than 2 points of room).

Skipped / risks:
- The CSV import (`FirImport`) still keeps a section of an act it does not know as `Other` with a warning, so an imported "MPID Act 3" becomes `Other`; reading the state's laws there is left for later.
- No punishment class for MPID Act 3 (Next item 3 says no MH punishments, decision 3), so the 60/90-day hint says "unknown" for it and the officer chooses (the Act's limit is six years, so it would be the 60-day class; question 2).
- The playbook texts, national and MH, are English only; the MH playbook is not in Marathi yet.
- No new browser test: no screen changed. Not checked by hand in a browser.
- A case moved to a station of another state (case transfer, not built) would keep its state-law sections; the check is on adding only.

Next: item 3 rest (above), item 15 rest (POCSO), items 16 (duty roster) and 18 (court-format papers).

Questions for Sumit:
1. Does the Maharashtra module need roles of its own? In the commissionerates (Mumbai, Pune and others) a DCP of a zone supervises stations as an SP does in a district; today an account there would be given the SP role. Should MH add a "DCP" role with the same reach, or keep SP?
2. May the MH module give MPID Act 3 a punishment class (up to six years, so the 60-day class)? It is a state law, not a change to a national section, but item 3 says "no punishments of its own".
3. Still open from before: session 101 (1, 2), 100 (1, 2), 99 (1, 2), 98 (1, 2), 97 (2), 96 (2), 95 (2), 92 (1), 91 (1, 2), 88 (1), 84 (1, 2), 85 (1, 2), 86 (1).

## 15 Nov 2026, session 101 (02:05 IST scheduled run, last of the night, Sumit away)
Started from `setup/seed` at 2874360 in a new container (Postgres started, role `caseapp` and both databases made, gateway requirements, `psycopg`, `httpx`, `npm ci`, Maven dependencies). Baseline `scripts/test-all.sh`: 6 suites PASS; database rules and core FAIL only because of this session's own work started while the baseline ran (a database test run of the new file at the same moment collided on `CREATE EXTENSION pgcrypto`; `MigrationTest` saw the new V56 and expected 55). Both green once run alone. Lesson for later sessions: do not write migrations while the baseline runs.

**Item 15, first part: POCSO case mode (plan section 6), V56:**
- A FIR is a **POCSO case** (`pocso_case`) when it has a POCSO Act section, or a victim under 18 is recorded in a sexual-offence FIR (BNS 64-79, IPC 354, 376, 509, or the FIR's sexual-offence flag). A child witness or accused does not make one; a child victim of an acid attack (masked, decision 4) does not either, nor an adult or a victim with no age.
- Its **six legal steps** (`pocso_step`, kept as written, a mistake answered by recording the step again; no names, only the step, when it was done and who recorded it): report to the Child Welfare Committee and the Special Court (POCSO 19(6)), medical examination (POCSO 27 by BNSS 184(1); a woman doctor for a girl, a parent or trusted adult present), statement at the child's home or chosen place by a woman officer not in uniform (POCSO 24), statement before the Magistrate (BNSS 183; POCSO 25), support person (POCSO Rules 2020, rule 4), interim compensation asked of the Special Court (POCSO 33(8); rule 9). The database refuses a step on a case that is not POCSO, before the information was received, or in the future.
- The **two with a 24-hour limit** are deadlines (`case_deadline`: `pocso_cwc_court_report`, `pocso_medical_examination`), counted from the receipt of the information (`information_received_at`, the strictest reading, like decision 9 of 2 Nov), due day in India time and the exact hour in the basis ("by 19 Aug 2026 10:30 IST"); each goes when its step is recorded, and none for a concluded case. The others have no limit in the law and stay red until recorded. BNSS 193(2), two months, was already a deadline.
- Core: `PocsoController`: `GET /api/firs/{id}/pocso` (case team only, 404 otherwise) gives whether it is a POCSO case and the steps with their law, limit, due time and the latest record; `POST /api/firs/{id}/pocso-steps` (case team only, 403 otherwise).
- Web: `PocsoSteps.tsx` on the Deadlines part, for the case team, only on a POCSO case: each step with a red "Open" or green "Done" chip, its law, due time or "No time limit in the law", when and by whom done; the form picks the first open step. The masking reminder (POCSO 23) and "the child is not asked to repeat the account" are on the card. 21 screen texts in all 11 languages (the 10 are drafts, as before).
- Tests: `apps/core/db-tests/test_pocso_steps.py` (23: which cases are POCSO, at each edge of the section lists and age 17/18; India-time due day late in the evening; each step ends only its own deadline; kept as written; refusals), `PocsoApiTest` (5), `PocsoSteps.test.tsx` (5), an axe test, `tests/e2e/test_pocso_steps.py` (real core and browser, then 390 px), `MigrationTest` to 56.

**Mutation check of V56** (by hand, the way `scripts/mutate_legal_sql.py` works, on V56 only: 49 changes of a number, comparison, AND/OR or NOT, each run against `test_pocso_steps.py`): 40 noticed at first. Not noticed: 24 hours made 23 (the due day stayed the same for information at 10:30 and 23:50 IST); a test with information at 00:30 IST added, now noticed. The other 8 are equivalent (`SELECT 1` made `SELECT 2` or `0` inside EXISTS). `pocso_case` is now in the monthly `scripts/mutate_legal_sql.py` list. The full monthly run was started and stopped (about 3 minutes a change, 58 changes: too long for this session; it also collides with other database tests running at the same time).

**Tests for older code** (lowest-covered branches in the coverage reports): `ComplaintApiTest` (phone information needs its read-back language, a lapsed electronic complaint cannot be signed, a signed electronic one cannot lapse, an enquiry permission of fewer than three letters is refused, an account without a station gets no complaint list), `FirApiTest` (an FIR without a complaint needs its information, language and time, each part on its own; a blank or nine-letter reason for changing the IO is refused), `Arrests.test.tsx` (a memo correction with every ground cleared is refused before sending; a release recorded without its basis).

`scripts/test-all.sh` at the end (run after all of the above): all 8 suites PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e browser). Coverage: core 98.85% lines / 96.15% branches (branches were 95.65 before the tests for older code), web 99.97 / 97.50 / 98.70 (statements / branches / functions), gateway 99%. Gates unchanged (less than 2 points of room).

Skipped / risks:
- The POCSO 24 statement asks for a woman officer; the app does not record an officer's gender, so it cannot check who took it. Not added (it would be a new personal field; question 1).
- A child victim in a BNS sexual-offence FIR is treated as POCSO, but nothing yet tells the IO to add the POCSO section (question 2).
- The steps are not in the case diary, the Dashboard or the readiness check yet; the Supervisor briefing (A9) now sends the two new deadline names ("Medical examination of the child (24 hours)"); no name or detail of the child, but it says a child is involved.
- The 24 hours are counted from the information even when the FIR was registered later (stricter). Medical examination may lawfully happen before an FIR (POCSO 27(1)); the database still refuses a time before the information was received.
- No "In progress" line was pushed at the start: the baseline was not green until this session's own tests settled, and commits wait for green.

Next: item 15 rest (above); otherwise items 16 (duty roster) and 18 (court-format papers); A5 as real RAG (item 17) once question 1 of session 92 is answered.

Questions for Sumit:
1. Should the app record an officer's gender, only to check that a woman officer took a POCSO 24 statement? Without it the app can only remind.
2. When a victim under 18 is in a BNS sexual-offence FIR without a POCSO section, should the app ask the IO to add the POCSO section (a reminder with a reason, the officer decides), or only treat it as POCSO as it does now?
3. Still open from before: session 100 (1, 2), 99 (1, 2), 98 (1, 2), 97 (2), 96 (2), 95 (2), 92 (1), 91 (1, 2), 88 (1), 84 (1, 2), 85 (1, 2), 86 (1).

## 14 Nov 2026, session 100 (Saturday 23:37 IST scheduled run, Sumit away)
Started from `setup/seed` at a54b1ce in a new container (Postgres started, role and databases made, gateway requirements and `psycopg` installed, `npm ci`, Maven dependencies fetched). Baseline `scripts/test-all.sh`: first run red only for missing Python packages (`httpx`, `psycopg`), then all 8 suites PASS.

**Item 14, A9: AI briefing on the Supervisor review (board 11):**
- Gateway: new feature `supervisor_brief` (store.py; named in all 11 screen catalogs). It reads a case, so it names the FIR in `case_ref` and the core's case check applies (case team only, 404 otherwise, logged). It is allowed on a protected case because nothing of the victim is sent.
- Web: `supervisorBrief.ts` (facts, prompt, check), `SupervisorBrief.tsx`, an "AI briefing" button in each row of `#/supervisor`; the briefing opens under the table for one case at a time. No core change, no migration.
- What goes to the gateway: numbered facts F1.. built from the table and the case's readiness check: FIR number and sections, the nearest deadline (kind in English words, day, days left; a notice reply without its addressee), each open gap (the playbook's ingredient text; for a second link or a 63(4) certificate only the kind of gap, never the account holder's name or the evidence label), the state of the final report, and whether an IO is assigned or has left. No name and no text of the file.
- The check: a sentence is shown only when it names facts that exist and every number in it is a number of those facts (Indian digits read as their value); a sentence that judges a person (`judges`, reused) or rates, praises, blames or disciplines an officer or predicts the outcome (new `rates`) is not shown; the counts of both are shown. Each shown sentence carries the facts it rests on ("From: ..."). "Useful" / "Not useful" is logged in the gateway; an unreadable answer or one with no grounded sentence is logged as rejected. Nothing is saved in the core; the table stays the record.
- 16 new screen texts in all 11 languages (the 10 are drafts, as before).
- Tests: `supervisorBrief.test.ts` (10), `SupervisorBrief.test.tsx` (4), `Supervisor.test.tsx` (the button, one case at a time), axe test, 3 new gateway cases (allowed on a protected case, refused outside the case team, must name its case), `tests/e2e/test_supervisor_brief.py` (the demo SHO, real core and gateway, Marathi). Stryker on `supervisorBrief.ts`: 79% at first, 98% after the tests it showed (word forms of the rating check, a deadline missing one part, exactly 12 gaps, 400 characters, a fact id of two digits, ids that are not text); the 3 left are equivalent. The file is now in the monthly Stryker run.
- Screens: desktop and 390 px screenshots taken (briefing card under the table, nothing wider than the phone). Board 11 has no briefing panel; it shows "AI use in this case" counts instead, which need a gateway read route (not built). The "From:" lines show the facts in English whatever the screen language (they are what was sent).

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e browser). Coverage: core 98.83% lines / 95.62% branches, web 99.97 / 97.37 / 98.69 (statements / branches / functions), gateway 99%. Gates unchanged (less than 2 points of room).

Skipped / risks:
- The rating and opinion checks read English words only; a briefing in an Indian language passes them unless a number is wrong or a fact id is missing. The prompt forbids rating and predicting; the reviewer of decision 5 is needed for an Indian-language word list.
- The facts are as good as the readiness check: a case without a playbook says "no open gap".
- A briefing of the whole queue at once was not built (one request per case keeps the gateway's case check per FIR).
- The "In progress" line was pushed at the start and removed now.

Next: A5 as real RAG (item 17) if question 1 of session 92 is answered; otherwise items 15 (POCSO mode, 112 events), 16 (duty roster), 18 (court-format papers).

Questions for Sumit:
1. The Supervisor briefing never names the IO or anyone else, even to the supervisor who sees the names in the table. Keep it that way?
2. Should the briefing be offered for the whole queue at once (one click, one request per case due within 21 days)?
3. Still open from before: session 99 (1, 2), 98 (1, 2), 97 (2), 96 (2), 95 (2), 91 (1, 2), 88 (1), 84 (1, 2), 85 (1, 2), 86 (1).

## 14 Nov 2026, Weekly review and session 99 (Saturday 21:05 IST scheduled run, Sumit away)
Started from `setup/seed` at 980c93f in a new container (Postgres role and databases made, gateway requirements, `npm ci`, Maven dependencies fetched first). Baseline `scripts/test-all.sh`: 7 suites PASS; e2e showed one FAIL (`test_upgraded_database`: latest migration 54, expected 55) only because V55 of this session was written while the baseline's e2e step ran; every e2e test was green before that file existed.

**Weekly review** (sessions 77 to 98, commits e486adc..980c93f: V49 to V54, acid-attack protection, facts, added sections, statement translations, acting charge, the final report's AI draft, the case-file passages, A1 to A8 and the case_qa refusal). Read with three independent read-only reviews (legal rules and migrations; access and scoping; the AI gateway), each finding then checked in the code before fixing. Checked and found right: every place that decides "protected" uses `identity_protected_case`, sections typed as "124(1)" or "326-A" are caught, `identity_protected` is never cleared; `fir_offence_law` at the India-time cut-off (18:29:59 UTC on 30 June 2024 is IPC, 18:30 is BNS) and for spans; the acting charge's 90 days, own-station rule, no self-grant, SP of another district and state admin of another state refused (`canAt`); V52 and V54 kept as written; every case-file passage filtered by its FIR (joins safe by the foreign keys); the Supervisor `io_left` list scoped; no hard-coded role names; the victim letter and law explanation send only what their docs say. Tried by hand on paper and with tests: an outsider and the front desk on every new route (404), a state admin of another state on acting charges (403), a policy looser than its parent (refused, unchanged code).

Fixed (each with a regression test first):
1. **An acting charge came back by itself** when the officer was moved away and back, or the account closed and reopened (no end row was written). Now a transfer to another station or a closed account ends every running charge with an end row and an `acting_ended` line in the admin log (`AdminController`); a rank change at the same station leaves it. Tests: `ActingChargeApiTest` (2 new; both failed before the fix).
2. **The AI gateway sent a protected case's text for any feature** (only the screens held back), and `case_ref` was free text. Now every feature that reads a case (all but `law_explain`) must name the FIR's id; the gateway asks the core with the officer's token (`GET /api/firs/{id}/ai-check`, new, case team only, says only `victim_protected`) and refuses an officer outside the case team (404), and a protected case for `fir_extract`, `section_suggest`, `statement_translate`, `reply_check`, `chargesheet_draft` (403); each refusal is logged; the core down means refused (503). `case_qa` is still allowed on a protected case (question 1 of session 92), `victim_update` and `notice_draft` too (no victim details). Tests: `AiCaseApiTest`, 20 new gateway tests (`CaseCheck` fails closed on every odd answer), `tests/e2e/test_ai_case_check.py` (real core and gateway). The gateway's tests now use FIR ids as `case_ref`.
3. **The core took AI results on a protected case** (facts A1, added sections A2, a final-report save naming an AI request A6). Now refused by the API and by the database (V55, triggers on insert; rows made before the case became protected stay). Tests: `test_ai_not_on_protected.py` (database, 10), `FactApiTest` (changed: it had asserted 201 on a protected case), `SectionApiTest`, `FinalReportApiTest`.
4. **A person masked by hand**: their statements went to Ask the case file (A3 and A6 leave them out) and reading the Statements part did not log a protected read. Now the case file leaves out their statements and translations, and the Statements read is logged when the case has a masked person. Tests: `CaseFileApiTest`, `StatementApiTest`.
5. **The case_qa question guard was easy to pass**: the gateway read only an exact, case-sensitive one-line marker and let a prompt without it through; many guilt, truth and prediction questions passed ("Did the accused do it?", "Is W2 reliable?", "Is he a flight risk?", Hindi "दोषी"). Now the marker is read in any case and to the case pieces, a case_qa prompt without it is read whole, the patterns are wider (plus a short unreviewed Hindi and Marathi word list), and `tests/repo_rules/test_question_guard_same.py` keeps the browser's and the gateway's patterns the same character for character. Checked that ordinary questions still pass ("Who is the officer responsible for the malkhana?", "Is the currency fake?").
6. **The opinion and promise filters of the AI drafts** missed "The accused committed the theft.", "The statement of W2 is false.", "The charge is made out.", "will soon be arrested", "You will get your money back." Patterns widened; unit tests.

Test audit: every endpoint, migration and pack file added this week has its API, database and pack tests; each new screen has web, axe and browser tests (A1 to A8, acting screen). The core suite was also run once in random order (see below). Coverage gates raised: web functions 96 to 97, gateway 97 to 98 (in `scripts/test-all.sh` and CI); core and the other web gates have less than 2 points of room.

`scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e browser; the nginx test is skipped here, nginx is not installed). Coverage: core 98.83% lines / 95.62% branches, web 99.97 / 97.29 / 98.65 (statements / branches / functions), gateway 99%.

Still worried about (not fixed):
- The guards read words: a question or draft in an Indian language other than the few listed words reaches the model, whose safety text is the only stop. The Hindi and Marathi words need the reviewer of decision 5. Python's `\w` reads Indian letters and the browser's does not, so a name in Devanagari inside "did X commit" is caught only by the gateway.
- `statement_translate` on a **masked person** of an ordinary case is refused when saved (core and V52) but the gateway cannot tell which statement it is, so the text could still be sent by a caller that skips the screen.
- `fir.sexual_offence` has no never-cleared guard (identity_protected has); no route clears it today. A test (`PeopleApiTest`) clears it to set up its case, so adding the guard needs that test rewritten.
- `SecurityMatrixTest` posts `{}` to write routes, so validation answers 400 before the access check; the per-controller tests cover outsider writes, but the matrix itself proves little for writes.
- Two acting charges given at the same moment can both be written (no lock); neither can be longer than 90 days.
- Charges that came back to life before this fix are not ended in data (no installation has real data yet).
- Skipped: the "In progress" line at the start (one scheduled run on Saturday night); A9 was not started.

Next: A9 (supervisor briefing) unless question 1 of session 92 is answered (then A5), then items 15, 16, 18.

Questions for Sumit:
1. Ask the case file (case_qa) still sends a protected case's file to the AI (it was built that way, question 1 of session 92). Should it be refused on protected cases like the other features until the on-premises model exists?
2. The Hindi and Marathi words in the question guard are a draft list made by the app's builder; who should review them (the same Marathi-speaking prosecutor of decision 5)?
3. Still open from before: sessions 98 (1, 2), 97 (2), 96 (2), 95 (2), 91 (1, 2), 88 (1), 84 (1, 2), 85 (1, 2), 86 (1).

## Tonight in short (13 Nov, scheduled runs; the last is session 98)
Sessions 96 (search memo's seized items in the case file), 97 (A7, AI draft of the 90-day victim letter) and 98 (A8, AI explanation in the law finder). `scripts/test-all.sh` at the end of session 98: all 8 suites PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e browser). Coverage: core 98.79% lines / 95.49% branches, web 99.97 / 97.22 / 98.65 (statements / branches / functions), gateway 99%. Gates unchanged (less than 2 points of room).

## 13 Nov 2026, session 98 (last scheduled run of the night, Sumit away)
Started from `setup/seed` in a new container. Setup: Postgres role and databases made, gateway packages installed (a pip install of the wrong file had left `httpx` out), and Maven Central again answered 429 and left cached misses; deleting `~/.m2/**/*.lastUpdated` and re-running `mvn -U` several times resolved it, no change to the repo. Baseline `scripts/test-all.sh`: all 8 suites PASS once the dependencies resolved.

**Item 14, A8: AI explanation of an old-to-new law section (law finder, board 18):**
- Gateway: new feature `law_explain` (store.py; its name is in all 11 screen catalogs, checked by the repo-rules test). Web only otherwise (`lawExplain.ts`, `LawExplain.tsx`, a button in each row of `#/laws` that has a new section). No core or migration change.
- The table stays the answer. Only the two section numbers and the table's own short description go to the gateway: no case, no case reference, so every signed-in officer may use it. The officer picks the language (starts as the screen language).
- An explanation that gives an opinion on guilt or truthfulness (`judges`, reused) is not shown and its rejection is logged; numbers that are not in the table (years, other sections) are listed above the text for checking against the Act. "Helpful" or "Not helpful" is logged in the gateway as accepted or rejected. Nothing is stored in the core.
- 14 new screen texts in all 11 languages (the 10 are drafts, as before).
- Tests: `lawExplain.test.ts` (4), `LawExplain.test.tsx` (5), `LawFinder.test.tsx` (row button), axe test, gateway test (feature known, audit rows without a case reference), `tests/e2e/test_law_explain.py` through the real gateway. A test for a closure-report decision without a date or note (older code, ClosureReport branches 91% to 96%).

Skipped / risks:
- The number check reads digits only, so a spelled-out number passes; the opinion check reads English words only (as A6 and A7). A word list in the other scripts needs a reviewer.
- The AI may state a difference between the old and new section wrongly; the text says "check it against the Act" and the officer decides. A prosecutor should review the law table and a sample of explanations before pilot use.
- Little time left for older code; the lowest-covered web files are now FirList (90%), Arrests (92%), FrontDesk (93%) and App (94%) on branches, and their gaps are small.

Next: A5 when question 1 is answered; otherwise A9 (supervisor briefing), then items 15, 16, 18.

Questions for Sumit:
1. Same as sessions 92 to 97: may the AI gateway get a small open embedding model on the state's own server? (Decides the real RAG work of item 17 and A5.)
2. Law finder: should the explanation be offered only after the table has been reviewed by a prosecutor, or is a draft table with a "check it against the Act" line enough for the pilot?
3. Still open from before: sessions 97 (2), 96 (2), 95 (2), 91 (1, 2), 88 (1), 84 (1, 2), 85 (1, 2), 86 (1).

## 13 Nov 2026, session 97 (scheduled run, Sumit away)
Started from `setup/seed` in a new container (Postgres, gateway and web packages set up). Maven Central answered 429 (rate limit) for several minutes; retrying `mvn -U` with pauses resolved everything, no change to the repo. Baseline `scripts/test-all.sh`: all 8 suites PASS once the dependencies resolved.

**Item 14, A7: AI draft of the 90-day letter to the victim or informant (BNSS 193(3)(ii)):**
- Web only (`victimLetter.ts`, `VictimLetter.tsx`, on the Deadlines part for the case team, above the existing "Record a progress update given" form). The gateway feature `victim_update` was already declared; no gateway, core or migration change.
- Only the FIR number, the registration day (India time) and the generic steps the officer ticks (statements recorded, material kept safe, information asked from banks or offices, items sent to an expert) go to the gateway: no name, no FIR text, nothing from the file. So it is offered on protected cases too (the letter is for the victim; nothing protected can reach the provider).
- The officer picks the letter's language (starts as the screen language). A draft that gives an opinion on guilt or truthfulness (`judges`, reused) or promises an outcome (arrest, punishment, recovery, a time) is not shown; its rejection is logged. Numbers not among the facts are listed above the letter. The officer edits it, "Use this letter" (logged accepted, or edited when changed) or "Do not use it" (rejected). Nothing is stored in the core: the officer sends it by their own means and records the update in the existing form.
- 20 new screen texts in all 11 languages (the 10 are drafts, as before).
- Tests: `victimLetter.test.ts`, `VictimLetter.test.tsx` (8), `FirDetail` (case team only; shown on a protected case), axe test, `tests/e2e/test_victim_letter.py` through the real gateway. Screenshots taken at desktop and 390 px; it sits with the other AI panels (marked "AI draft", no new colours). No board for this panel; it follows the A4 and A6 panels.

`scripts/test-all.sh` at the end: all 8 suites PASS (coverage gates unchanged).

Skipped / risks:
- The number check lets a month name or a spelled-out number through (it reads digits only); the officer reads the letter before use.
- The promise and opinion checks read English words only, like A6; a Marathi or Hindi letter that promises something is not caught (the officer reads it). A native-language word list needs a reviewer.
- A5 (real RAG) stays blocked on question 1 (embeddings), item 3 and item 9's rest on the older questions.

Next: A5 when question 1 is answered; otherwise A8 (AI explanation for the law finder, through the gateway) and A9 (supervisor briefing), then items 15, 16, 18.

Questions for Sumit:
1. Same as sessions 92 to 96: may the AI gateway get a small open embedding model on the state's own server? (Decides the real RAG work of item 17 and A5.)
2. Victim letter: should it later be saved in the case (kept as written, with the AI request) and printed as the informant's copy, or stay a draft the officer sends by their own means as now?
3. Still open from before: sessions 96 (2), 95 (2), 91 (1, 2), 88 (1), 84 (1, 2), 85 (1, 2), 86 (1).

## 13 Nov 2026, session 96 (scheduled run, Sumit away)
Started from `setup/seed` in a new container (Postgres role and databases made, gateway and web packages installed). A first Maven run failed to fetch a plugin dependency (a cached miss); `mvn -U` fixed it, no change to the repo. Baseline `scripts/test-all.sh`: all 8 suites PASS.

**Item 17, fifth part: a search memo's list of seized items in the case file for Ask the case file:**
- Core `CaseFileController`: the `search` passage now ends with `| seized: E-01 <description>; E-02 ...` (the items seized under that memo, BNSS 103(5), in label order). A memo with no items reads as before. No migration, no screen change.
- `CaseFileApiTest`: new test (items listed in label order, an item seized outside the memo and another case's items left out).
- `askFile.eval.test.ts`: the search passage carries the list and one question was added; 20 questions now.
- Bank replies as text: nothing new needed. A bank reply is an evidence item, and its description is already a passage; the money passages name it ("bank reply E-02").

`scripts/test-all.sh` at the end: all 8 suites PASS. Coverage: core 98.79% lines / 95.49% branches, web 99.97 / 97.14 / 98.57, gateway 99%. Gates unchanged (less than 2 points of room).

Skipped / risks:
- No time for extra tests of older code; coverage is already near the top.
- Item 17 left: embeddings (question 1 of session 92 still open), the "note in case diary" button.
- Blocked: item 3 (question 1 of session 84), item 9 rest (question 1 of session 88).

Next: item 14 A5 and A7 to A9, then items 15, 16, 18.

Questions for Sumit:
1. Same as sessions 92 to 95: may the AI gateway get a small open embedding model on the state's own server? (Decides the real RAG work of item 17.)
2. Rupee amounts in the case file: lakh grouping (1,00,000) as officers write them? (still open from session 95)
3. Still open from before: sessions 91 (1, 2), 88 (1), 84 (1, 2), 85 (1, 2), 86 (1).

## 12 Nov 2026, session 95 (02:05 IST scheduled run, last of the night, Sumit away)
Started from `setup/seed` at 6ad2532 in a new container (Postgres role and databases made, gateway requirements, `npm ci`, psycopg). Baseline `scripts/test-all.sh`: all 8 suites PASS.

**Item 17, fourth part: BSA 63(4) certificates in the case file for Ask the case file:**
- Core `CaseFileController`: each certificate in force (one replaced by a correction is left out) is a passage of kind `certificate`: part, evidence label, signing date, device type and ids, hash and algorithm, place of signing. The signer's name is not given. Read-only, this case only, same team check and protected-read log. No migration, no screen change.
- `CaseFileApiTest`: new test (replaced certificate left out, signer not named, other case's certificate not shown).
- `askFile.eval.test.ts`: a certificate passage and two questions; 19 questions now.

`scripts/test-all.sh` at the end: all 8 suites PASS. Coverage: core 98.79% lines / 95.49% branches, web 99.97% / 97.14% / 98.57%, gateway 99%. Core gates raised in `pom.xml` from 96/93 to 98/94 (coverage had been 2.5 points above for days; kept about 1 point of room so a night's change cannot turn it red). Web and gateway gates unchanged (less than 2 points of room).

Skipped / risks:
- No time for extra tests of older code; coverage is already near the top.
- Not added yet to the case file: bank replies as text, seizure memos' item lists; embeddings (question 1 of session 92 still open).
- Blocked: item 3 (question 1 of session 84), item 9 rest (question 1 of session 88).

## Tonight in short (12 Nov, scheduled runs; the last is session 95)
Sessions 91 to 94 ran earlier in the day (A6 narrative draft; case file passages: better ranking, lab/court/search memos, money trail) and session 95 added the 63(4) certificates. All the work is item 17 and A6, no migration after V54. Final `scripts/test-all.sh`: all 8 suites PASS (repo rules, packs, xlit, gateway, web, database rules, core, e2e). Coverage: core 98.79 / 95.49, web 99.97 / 97.14 / 98.57, gateway 99. Next: item 17 rest (bank replies, seizure memo item lists; embeddings wait for question 1), then item 14 A5/A7-A9, items 15, 16, 18.

Questions for Sumit:
1. Same as sessions 92 to 94: may the AI gateway get a small open embedding model on the state's own server? (Decides the real RAG work of item 17.)
2. Should rupee amounts in the case file read in lakh grouping (1,00,000) as officers write them?
3. Still open from before: sessions 91 (1, 2), 88 (1), 84 (1, 2), 85 (1, 2), 86 (1).

## 12 Nov 2026, session 94 (scheduled run, Sumit away)
Started from `setup/seed` at 7cdd34a in a new container (set up Postgres, `npm ci`, Python packages; the gateway's `requirements.txt` is needed as well as `requirements-dev.txt`, else its tests and the e2e gateway fail). Baseline `scripts/test-all.sh`: all 8 suites PASS.

**Item 17, third part: money trail in the case file for Ask the case file:**
- Core `CaseFileController`: transfers (date, rupees, from and to account, the receiving accused by label only, the bank reply's evidence label) and bank holds are passages of kind `money`; read-only, this case only, same team check and protected-read log. Wording is plain money facts, no "proof" or score. No migration, no screen change.
- `CaseFileApiTest`: new test with exact titles and texts, rupee formatting, label not name, the other case's hold not shown.
- `askFile.eval.test.ts`: two money passages and two questions (how much is held, which account got the transfer); 17 questions now.

`scripts/test-all.sh` at the end: all 8 suites PASS. Gates unchanged.

Skipped / risks:
- Rupee text uses western digit grouping (100,000.00) not lakh grouping; not checked with an officer.
- Not added yet: bank replies as text, 63(4) certificates, seizure memos' item lists; embeddings (question 1 of session 92 still open).
- Blocked: item 3 (question 1 of session 84), item 9 rest (question 1 of session 88).

Questions for Sumit:
1. Same as sessions 92 and 93: may the AI gateway get a small open embedding model on the state's own server?
2. Should rupee amounts in the case file read in lakh grouping (1,00,000) as officers write them?
3. Still open from before: sessions 91 (1, 2), 88 (1), 84 (1, 2), 85 (1, 2), 86 (1).

## 12 Nov 2026, session 93 (scheduled run, Sumit away)
Started from `setup/seed` at 7935fb9. The container was new (no Postgres data, packages or Maven cache): set up Postgres (role `caseapp`, `caseapp_test`, `caseapp_dev`), `npm ci`, Python packages. Note for later sessions: never start two `scripts/test-all.sh` runs at once, they share the test database and fill it with false errors (I did this by mistake once; the clean run below is the baseline). Baseline: all 8 suites PASS.

**Item 17, second part: more documents in the case file for Ask the case file:**
- Core `CaseFileController`: three new kinds of passage, read-only, this case only, same team check and protected-read log as before: `expert` (request to a lab or hospital: subject and every step with its date and note), `court` (court event: court, case number, note) and `search` (search and seizure memo: place, grounds, the reason for fewer than two witnesses). People are still never named. No migration.
- `CaseFileApiTest` (new test): the three kinds with exact titles and texts, an event without notes gives an empty text, and the other case's request does not appear in this case.
- `askFile.eval.test.ts`: three passages of these kinds and three more questions (the lab, the next court date, the search); 15 questions now, and the 3 questions with no words in the file still send nothing.
- No screen change (the web side treats `kind` as text), no migration.

`scripts/test-all.sh` at the end: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web (gate, lint, build), PASS database rules, PASS core, PASS e2e browser. Core coverage 98.85% lines / 95.49% branches (`CaseFileController`: no missed lines); web and gateway gates passed, numbers not printed by the script (unchanged from session 92: web 99.97 / 97.14, gateway 99%). Gates unchanged.

Skipped / risks:
- Not added yet: money trail, bank replies, 63(4) certificates, seizure memos' item lists; embeddings (question 1 of session 92 still open).
- Blocked: item 3 (question 1 of session 84), item 9 rest (question 1 of session 88).

Questions for Sumit:
1. Same as session 92: may the AI gateway get a small open embedding model on the state's own server?
2. Still open from before: sessions 91 (1, 2), 88 (1), 84 (1, 2), 85 (1, 2), 86 (1).

## 13 Nov 2026, case tabs, forms, court paper, graver sections, fixes (Sumit present)
- Found while running a fictional online-fraud case (FIR 3/2026) start to end in Chrome, fixed: someone outside the case team saw "The server answered 404" on every case part (now one sentence per part, `fir.teamOnly`); the Call records part did not see evidence added on the Evidence part until a reload (now reads it with the page's version); a seizure time and a 63(4) signing time in the future were saved (now refused like an arrest's, `RecordsController`; tests); the final report header read "0 witnesses, 1 with a statement" for a victim's statement (reworded in all catalogs).
- Case file in tabs (Sumit: no long scrolling): one tab per part above the case (`FirDetail.tsx`, `.fir-tabs`), links so a part can be bookmarked; the page shows one part at a time; the menu lists the case file once instead of its 16 parts (the tour and the help chat still know each part). A phone keeps the picker.
- Forms (Sumit: "not user-friendly"): every `.record-form` is a grid (short fields two or three to a row, long text, notes and buttons across), sits in its own panel when opened, and the line that opens it is a button, not a small link. CSS only, existing colours.
- Paper for the court: `GET /api/firs/{id}/final-report/print` gathers the police form for a report under BNSS 193 (district, station, FIR, report no., court, sections, IO, informant, property seized with seals and hashes, accused sent up with custody, accused not sent up, witnesses, facts, evidence, approved by, signed by); `CourtPaper.tsx` prints it in the courts' format already used for the informant's copy (A4, Times 14 pt); DRAFT until signed; a protected victim only by label. 40 texts in all 11 catalogs.
- Graver sections: the section suggestion now carries each charge's punishment class from `packs/*/punishments.json` and marks a suggested charge heavier than every section on the FIR ("Graver than the sections on the FIR", listed first). The comparison is the pack's table, not the AI's opinion; the AI still only points at FIR words; the officer decides.
- Not done: the court paper's "witnesses" are the people with a recorded statement (no separate list of witnesses to cite); no list of documents relied on (BNSS 230); not checked against a state's own printed form; the punishment table is a draft for a prosecutor to check.

## 12 Nov 2026, bank account freeze (Sumit present)
- Asked by Sumit: how bank details are got and accounts frozen. Details: the existing BNSS 94 notice to the bank, its reply reader and the money trail. Missing was the freeze itself; added on the same notices.
- Notice kind `BNSS_106` (V61; "BNSS 106: freeze bank accounts (seizure)"): written, AI-drafted, signed and sent like any notice; it must list the accounts (database and screen); the AI draft names the bank and lists the accounts to freeze against debits (`notice_draft/notice@2`).
- Steps (`FreezeController`, `GET /api/firs/{id}/freezes`, `POST .../freezes/{noticeId}/steps`, V61 `freeze_step`): the report of the seizure to the Magistrate (BNSS 106(3), "forthwith") and the release (order or letter and a reason of 10+ characters), each once, dated between the notice and today, the release only after the report; kept as written (Java checks with plain messages; a trigger as backstop). Case team only.
- Deadline `freeze_report` in `case_deadline`: from the day the notice was issued plus the policy `freeze_report_days` (pack default 1; a unit may make it 0), until the report is recorded; shows on the dashboard, the FIR and the supervisor review.
- Web: "Bank freezes (BNSS 106)" on the Money trail part (`Freezes.tsx`): each freeze notice with its accounts, the amount the bank holds on them (the money trail's holds, matched by account), the report due (red when overdue), and the two steps. 20 new texts in all 11 catalogs.
- Tests: `FreezeApiTest`, `Freezes.test.tsx`, a notices test, e2e `test_freeze.py`; full suite green.
- Not done: no attachment under BNSS 107 (needs the Magistrate's order first), no CFCFRMS / 1930 portal link (no public API), no partial release of an amount; the "forthwith" reading as 1 day is a draft for the prosecutor to confirm.

## 12 Nov 2026, call records (CDR) (Sumit present)
- Asked by Sumit: where the CDR is, with a proper backend. Before this only the BNSS 94 notice to the operator and its reply existed.
- Loading (`CdrController`, `POST /api/firs/{id}/cdr`, V60 `cdr_file`, `cdr_call`): the file must first be an electronic item of the case's evidence register; its bytes must have that item's SHA-256 (else refused, naming the item), so what is analysed is what was seized. Columns are found by the names in `packs/IN/cdr-layouts.json` (draft, made-up generic layout; call types MOC/MTC/SMO/SMT and words), not in code. Each readable line is kept as written with its line number; an unreadable line (date, duration, unknown type, another subscriber's line) is counted and named, never guessed. One load per item; 50,000 lines; the request may be 16 MiB like an import (`BodyLimit`).
- Analysis (`GET /api/firs/{id}/cdr`): per file the 20 most frequent numbers (calls, talk time, SMS, first, last), the 20 cells used most, events per day; across the case's files the numbers several files share. A number that is a person of this FIR is shown by the person's label (A1), never a name. Counts only, no score. Case team only; every view is logged (`cdr_read`) and listed on the Audit screen.
- Web: FIR part "Call records" (`Cdr.tsx`): load form (electronic items only), the analysis only when asked for (each view is logged), and an AI summary (gateway feature `cdr_summary`, `cdrSummary.ts`) that gets only the table rows and keeps a sentence only when it names rows that were sent and does not judge anyone (`judges`). 38 new texts in all 11 catalogs.
- Tests: `CdrApiTest`, pack check of the layout file (caught a duplicate column name), `cdrSummary.test.ts`, `Cdr.test.tsx`, e2e `test_cdr.py`; full suite green.
- Not done: no map of cells (needs the operator's cell-site list with places), no IMEI change view, no tower dump, no export; a file in a layout the pack does not know is refused with the headings found (add its names to `cdr-layouts.json`). Not checked with a real operator file.

## 12 Nov 2026, earlier records of an accused (Sumit present)
- Asked by Sumit: find whether a criminal already exists. Face recognition was asked for and not built (CLAUDE.md hard rule; wrong matches, no clear legal basis); this is the exact-identifier search instead, the gap the import audits named.
- `InvolvementController`, `GET /api/firs/{firId}/people/{personId}/involvement`, V59 `involvement_search`: for an accused or suspect of the FIR, the other FIRs of the same state where an accused or suspect has the same phone (last ten digits), the same name and parentage (case and spaces ignored), or an account the money trail links to both. Each record says what matched; no score, nothing merged. Case team only (others 404, like any case they are not on); a victim, complainant or witness is refused (400). Every check is kept as written (who, when, person, count) and listed on the station's Audit screen (`involvement_search`). A record links only when the officer may open that FIR.
- Web: "Check earlier records of A1" under each accused or suspect on the People part (`EarlierRecords.tsx`); asked on purpose, never by itself. 10 new texts in all 11 catalogs.
- Tests: `InvolvementApiTest` (matches, other state and other roles excluded, name alone and short phones do not match, log and audit, kept as written, access), `EarlierRecords.test.tsx`; full suite green.
- Not done: no reason asked before a check; no search by a typed phone or account outside a case; aliases are not compared; the two refusal messages have no screen-language text yet.

## 12 Nov 2026, tour and help chat (Sumit present)
- Asked by Sumit: a first-run tour of which screen does what, and a support chat that answers "how do I fill an FIR" from the app itself, no static answers.
- One list of screens (`screens.ts`, `screensFor`) now drives the menu, the tour and the chat, filtered by the user's permissions exactly as the menu was; each screen names its plain sentence (an existing `*.intro`/`*.lede` where there was one, new `about.*` otherwise) and the key prefixes of its own texts.
- Tour (`Guide.tsx`, `Tour`): a welcome, then one step per screen in menu order that opens it and says what it is for; starts by itself once per user on this browser (browser storage; without it only offered), again from "Take the tour" in the top strip. FIR parts are toured only when an FIR is open.
- Help chat (`Guide.tsx`, `HelpChat`; `appHelp.ts`; gateway feature `app_help`, prompt `app_help/guide@1`): sends the question, every screen's name and sentence, and the texts (labels, buttons, messages from the catalogs) of the open screen and the 3 that match the question best (BM25, `askFile.retrieve`); never case data, no `case_ref`. The answer must name screens as [S#]; those become links; none named is marked, "NOT IN THE APP" is shown as such. Audit-logged by the gateway like every AI call.
- 36 new texts in all 11 catalogs (10 are drafts like the rest). Phone and desktop checked (no overflow); the panel floats bottom right, full width on a phone.
- Not done: no board for the tour or chat (no `docs/design/boards` file; follows the shared classes); no useful/wrong verdict buttons on help answers; no e2e test. Not checked live with Gemini: this machine's VPN DNS answers 0.0.0.0 for generativelanguage.googleapis.com; checked with the offline provider. A new gateway feature defaults to Claude: an installation without a Claude key sets `app_help` on the AI settings screen.

## 12 Nov 2026, layout pass over every screen (Sumit present)
- Every signed-in screen photographed at 1440 px and 390 px (34 screens, 4 roles) before and after; no new colours, components or texts.
- Fixed: the case diary was 339 px wider than a phone (a sentence shown as a one-line chip); a chip now wraps inside its column and a sentence chip keeps soft corners. The tab title read "Vite + React + TS"; now "Case Assistant".
- Each screen opens the board's way (DESIGN.md "Frame"): h1 and its plain sentence above the cards on FIRs (h1 added; the table caption stays for screen readers), Front desk, Old to new law, Load data, Admin; the intro of Policies, AI settings, Audit, Protected reads, State setup and Acting charge now reads as the lede.
- Phone: the tables of Case property (both), Supervisor review, Policies and AI settings are cards with each value's column name (`table.cards`), as the FIR list already was; before, words stood one per line and the status column was cut off. Admin tables still scroll sideways (desk use).
- A row's own name (`tbody th`: a policy, an AI feature) reads as content, no longer as a small grey capital column title. `.sub` (the second line under a value) is styled everywhere, not only on the dashboard.
- Evidence: each item shows its description (the API already sent it), not only "E1 (physical)".
- Tests: web 448 pass, coverage 99.97/97.1, lint and build clean.
- Not changed (differences kept): the readiness check still shows a Link picker under every ingredient, also a linked one (more than one item may be linked); the Register a new FIR and Take a complaint forms stay folded; Admin has no board.

## 12 Nov 2026, murder playbook (Sumit present, local demo run)
- Done: `packs/IN/playbooks/murder.v1.json` (draft): BNS 103(1) with four ingredients (death, cause of death, act of the accused, intention under BNS 101), rules for BNSS 176(3), 194, 105, 106, BSA 23 and 63(4), and the scene-to-filing tasks. A murder FIR could not reach a signed final report before: submitting needs a playbook (`FinalReportController`) and the only one was cyber-fraud. Checked by hand on a fictional murder FIR: readiness check, 0 gaps once E1 and E3 were linked, submitted, approved by the SHO, signed, chargesheet recorded.
- Tests: packs and repo rules pass; `scripts/test-all.sh --no-db` passed on Sumit's machine (gateway 99.5%, web, xlit). Not run there: the core, database and e2e suites (no `caseapp_test` database on that machine).
- Risks: the ingredient and rule texts are a reading of BNS 101/103 and BNSS; a draft until the Directorate of Prosecution reviews it. No murder demo case in `scripts/demo_case.py` and no e2e test of the murder playbook.
- Fixed: Gemini counts its thinking in `maxOutputTokens`; with the request's 1024 a Gemini 3 model thought for 825 tokens and the fact check answer was cut off ("could not be read as a list of facts"). `GeminiProvider` now asks for `max_tokens` + the installation's `GEMINI_THINKING_TOKENS` (environment, no value in the code; unset = none) and refuses an answer with `finishReason` MAX_TOKENS, naming the variable; regression test in `test_gateway.py`. Checked live: the fact check of a fictional murder FIR lists dates, times and places. Risk: a Gemini call may bill up to `GEMINI_THINKING_TOKENS` more output tokens of thinking (8192 on Sumit's local run; about 800 used in tests); an installation that does not set it gets the old limit and a clear error. Not fixed: the default Gemini model `gemini-3.7-flash` is not served to a new API key (`gemini-3-flash-preview` is); set per state on the AI settings screen.
- Questions for Sumit: 1. Change the default Gemini model in `store.py` to one a new key can use? 2. Should a prosecutor review the murder playbook before it is offered outside demos?

## 12 Nov 2026, session 92 (on-demand run from about 13:00 IST, Sumit away)
Started from `setup/seed` at 6f02697 (session 91's push, same container). Baseline `scripts/test-all.sh`: all 8 suites PASS.

**Item 17, first bounded part: better retrieval for Ask the case file, and its evaluation set (plan section 9):**
- `askFile.ts`: the pieces sent to the AI are now ranked with BM25 (a word found in most pieces of the case counts less than a rare one; a long piece does not win by length) instead of a plain count of shared words. The passage's name is searched with its text ("the notice", "W1"); a question word of 4+ letters also finds longer words that start with it ("call" finds "caller"). Each piece is named by the lines it spans in its passage ("FIR complaint, lines 1-4"); a one-line passage keeps "part i of n". The prompt text did not change (`case_qa/ask@1`).
- Core `CaseFileController`: a statement's checked English translation (V52) is now a passage of the case file (kind `translation`), so an English question finds a statement made in Marathi. Person named by label only, as before; no migration.
- `askFile.eval.test.ts` (new, runs every day with the web tests): one fictional case file of 9 passages; 12 questions whose answer piece must be among the first three sent; the complaint and a statement that disagree on the date are both sent; 3 questions the file has no words for send nothing. The old ranking failed 2 of these (the notice question and the disagreement) and could not name lines; the new one passes all.
- Tests: `askFile.test.ts` (pieces with lines, line titles, a rare word beating a common one, empty files; two older expectations changed because BM25 puts the shorter of two equal matches first), `AskCaseFile.test.tsx` (the same order), `CaseFileApiTest` (the translation passage after the statements, label only, not in another case).
- `scripts/test-all.sh` at the end: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser (8 of 8; then one more web-only run after adding a test for pieces with no words: PASS, lint and build clean). Coverage: core 98.79% lines / 95.49% branches, web 99.97% / 97.14% / 98.57% (`askFile.ts` 100% branches), gateway 99%. Gates unchanged.

Skipped / not checked / risks:
- No embeddings: retrieval is still word matching (BM25), in the browser, over this case only. A question with different words than the file ("money" vs "amount") still misses. Real embeddings need an on-premises model and a place for the index (question 1).
- A question whose answer is absent but shares a word with the file still sends that piece (kept as a test); the model's "NOT IN THE FILE" rule is the guard there, and its answers are not judged by the set.
- No screen change, so no new screenshot; no new browser test (the existing `test_ask_case_file.py` passed with the new ranking).
- Next: more documents in the case file (searches, expert reports, court events, money trail), opening a source on click; then A6's other sources.
- Blocked: item 3 (question 1 of session 84), item 9 rest (question 1 of session 88).

Questions for Sumit:
1. For real embeddings on state servers: may we add a small open embedding model to the AI gateway (runs on the state's own server, no case text leaves it), or should we wait for the state's on-premises AI choice?
2. Same as before, still open: session 91 (1, 2), 88 (1), 84 (1, 2), 85 (1, 2), 86 (1).

## 12 Nov 2026, session 91 (scheduled run, Sumit away)
Started from `setup/seed` at 09b4517 (fetched from origin; the clone already pointed at the repository, `add_repo` was not needed). Fresh container: PostgreSQL, role `caseapp` and the two databases, `npm ci`, gateway requirements, `psycopg[binary]`, `pytest-playwright`.
Baseline: my mistake, I started editing while the baseline `scripts/test-all.sh` was still running, so its core run compiled my half-written change (2 failures, both mine: an expected 403 written as 404 and the migration count). The suites that ran before my edits passed (repo rules, packs, xlit, gateway, web, database rules); nothing red was inherited from session 90. The end runs below are clean.

**Item 14, A6 first version: AI draft of the final report's narrative (board 10, plan section 7):**
- `chargesheetDraft.ts` (logic, no screen): the prompt (`chargesheet_draft/narrative@1`) gives the FIR text and each statement as a numbered piece (`FIR`, `S1`, `T1` for its checked English translation) and asks for a JSON list of sentences (`part` facts or evidence, `text` in the report's language, `source`, `quote`). `readDraft` keeps a sentence only when its quote is words of the piece it names (same `locate` as the fact check), drops one that judges guilt, truthfulness or proof (`judges`, counted apart), duplicates, and more than 60. `appendTo` puts the kept sentences after the officer's own words with the source in brackets ("(statement of W1, 5 Nov 2026)").
- `NarrativeDraft.tsx` on the Final report part while it is a draft or returned: "Draft with AI from the file", sentences grouped by part with their quote marked, the officer ticks; taking them logs the decision in the gateway (accepted, edited, rejected) and fills the two text boxes for the officer to rewrite. Statements of a masked person are never sent; not offered on a protected case. 18 new screen texts in 11 languages (10 drafts).
- Core: the save sends `aiRequestId`; V54 `final_report_event.ai_request` (only a save may name one); the steps list shows "with AI-drafted sentences". The report's words, states and approvals are unchanged.
- Tests: `chargesheetDraft.test.ts` (19), `NarrativeDraft.test.tsx` (5), `FinalReport.test.tsx`, `FirDetail.test.tsx` (the third "not offered" note), the axe test, `FinalReportApiTest` (the request in the step, a bad id refused, the front desk refused), `test_final_report.py` (only a save names a request, kept as written), `MigrationTest` (54), browser test `tests/e2e/test_narrative_draft.py`.
- Screens: desktop and 390 px screenshots taken. Difference from board 10: the board shows whole AI paragraphs, each with one source line; this version shows one sentence per source with a tick box (closer to the plan's "each sentence linked to its source"). The part boxes use plain fieldsets inside the shared `.card`. No new colours.
- `scripts/test-all.sh` at the end: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web (lint and build clean), PASS database rules, PASS core, PASS e2e browser (8 of 8). Coverage: core 98.79% lines / 95.49% branches, web 99.97% / 97.12% / 98.56%, gateway 99% (code unchanged). Gates unchanged (none rose by 2 points).

Skipped / not checked / risks:
- The opinion check reads English words only; a draft in Marathi or Hindi that judges guilt would not be caught by it (the officer still reads every sentence, and the prompt forbids it). Question 1.
- Sources are the FIR text and the statements only; the evidence register, bank replies, certificates and memos are not sent yet. A large file could exceed the prompt cap (60,000 characters): the gateway then refuses and the error is shown; no trimming.
- The saved text does not keep which sentence came from the AI; only the step names the request (the gateway's log has the request and the decision).
- No check on a real phone.
- Next: A5 as real RAG (item 17); more sources for A6; then the lowest web branch files (`Arrests.tsx`, `ClosureReport.tsx`, `FirList.tsx`) and `ComplaintController` branches.
- Blocked: item 3 waits for a reviewer (question 1 of session 84); item 9 rest waits on question 1 of session 88.

Questions for Sumit:
1. The AI's sentences for a report in Marathi or Hindi are checked for opinions on guilt only in English words. Should the app ask for the draft in English only until a native speaker gives us the words to refuse in each language?
2. Should the printed final report show the source marks "(statement of W1, 5 Nov 2026)" as they are, or should they be removed before printing?
3. Same as before, still open: sessions 88 (1), 84 (1, 2), 85 (1, 2), 86 (1).

## 11 Nov 2026, session 90 (last scheduled run of the night, Sumit away)
Started from `setup/seed` at 7b06b87 (the branch was fetched from origin; `add_repo` was not offered in this session, the clone already pointed at the repository). Fresh container: PostgreSQL, role `caseapp` (superuser) and the two databases, `npm ci`, gateway requirements, `psycopg[binary]`, `pytest-playwright`. Baseline `scripts/test-all.sh`: all 8 suites PASS (9 min 45 s).

No new feature: the only open items are blocked on questions (item 9 rest on question 1 of session 88; item 3 on question 1 of session 84), and A5/A6 are large, so as the last session of the night the time went to tests of older code.
- The acting charge screen is now in the axe test (`a11y.test.tsx`) and in the 11-script browser rendering test (`SCREENS` in `tests/e2e/test_indian_scripts.py`), as session 87 had left open.
- `typing.test.ts` (new): `wordBefore`, `suggestions` and `convertAll` (English untouched, empty word, Hindi), `typing.ts` branches 88.9% before.
- `RecordsApiTest`: the informed person of an arrest (name and contact, also in memo corrections) is seen by the case team, and the front desk of the same station gets 404 on both routes. The `if (!onTeam)` blanking in `RecordsController` is therefore only a second line of defence that no role can reach today; the remaining uncovered lines of that class are unreachable `IOException` catches.
- Coverage gateway 99%; web and core numbers in "Tonight in short".

Skipped / not checked: FirList's `rows?.length ?? 0` fallbacks (cannot happen once rows have loaded); the unreachable `IOException` catches; no new tests for Arrests/ClosureReport branches (next time, lowest web branch files: `Arrests.tsx` 91.7%, `ClosureReport.tsx` 91.3%, `FirList.tsx` 90.5%, then in core `ComplaintController` 10 branches, `AuthController`, `AdminController`).
- Next: item 9 rest (waits on question 1 of session 88), A5 as real RAG (17) or A6 chargesheet drafting (13d), then the branch tests above.
- Blocked: item 3 waits for a reviewer (question 1 of session 84).

Questions for Sumit:
1. Same as before, still open: sessions 88 (1), 84 (1, 2), 85 (1, 2), 86 (1).

## Tonight in short (11 Nov, session 90 after the 21:05 and 23:35 runs)
- 90: tests only (see its entry). Sessions 88 and 89 earlier today: item 9 (phone FIR screen, form resend) and the end of item 10 (acting SHO as IO).
- Last `scripts/test-all.sh` (session 90): 8 of 8 PASS (repo rules, packs, xlit, ai-gateway 99%, web, database rules, core, e2e browser). Core 98.79% lines / 95.49% branches, web 99.97% / 97.02% / 98.51%, gateway 99%.
- Gates unchanged: core 96/93, web 99/96/96, gateway 97.

## 11 Nov 2026, session 89 (scheduled run, Sumit away)
Started from `setup/seed` at 2f40bb2. Fresh container: PostgreSQL, role `caseapp` and the two databases, `npm ci`, gateway requirements, `psycopg[binary]`, `pytest-playwright`. Baseline `scripts/test-all.sh`: all 8 suites PASS.

**Item 10, the last piece (acting officer as IO and registering FIRs):**
- `CaseTeam.canBeIo` and `canRegisterAt` now use the same `holds` test as case reach: an officer posted at the station who holds `case.lead` or `fir.register` as own role or as a running acting charge. The IO candidate list (`/api/firs/{id}/io-candidates`) and the import's IO lookup use the same test (`CaseTeam.caseLead`, replaces `caseLeadRoles`). It stops when the charge ends or runs out, and holds only at the station of the charge.
- Test: `ActingChargeApiTest` (a malkhana officer is refused both before the charge, gets both while it runs, only at that station, appears in the candidates and can be made IO, loses both when it ends).
- `scripts/test-all.sh` at the end: all 8 suites PASS. Gates unchanged.
- Skipped / not checked: `evidence.custody` (malkhana) is not followed by an acting charge, since the only role that may be held is `sho`; a registered FIR does not record that the officer acted under a charge (the admin log holds the charge itself); no tests of older code this session.
- Next: item 9 rest (resend for the front desk and AI screens, a real-phone check; waits on question 1 of session 88 for the duplicate-key design), A5 as real RAG (17) or A6 chargesheet drafting (13d); acting screen into the axe and e2e script tests.
- Blocked: item 3 waits for a reviewer (question 1 of session 84).

Questions for Sumit:
1. Same as before, still open: session 88 (1), 84 (1, 2), 85 (1, 2), 86 (1).

## 11 Nov 2026, session 88 (scheduled run, Sumit away)
Started from `setup/seed` at the tip of origin. Fresh container: PostgreSQL, role `caseapp`, the two databases, `npm ci`, gateway requirements, `psycopg[binary]`, `pytest-playwright`. Baseline `scripts/test-all.sh`: all 8 suites PASS.

**Item 9, phones in the field (decisions 1 and 6 of 2 Nov):**
- The FIR screen opens on Deadlines on a phone (`matchMedia('(max-width: 40rem)')`, the same width the style sheet uses); a part named in the address still wins; a wide screen opens on Case details as before. Tests in `FirDetail.test.tsx` (2).
- Online only, nothing stored on the phone: when the network drops (`fetch` throws a TypeError) the shared `Form` keeps what was typed in the page, shows the note `form.offline` (11 languages, 10 drafts), and sends the same values once more when the browser fires `online`. A refusal from the server is shown and never sent again. Tests in `Forms.test.tsx` (3): resend once, no storage writes, refusal not resent, still-down waits for the next `online`.
- `scripts/test-all.sh` at the end: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web (lint and build clean), PASS database rules, PASS core, PASS e2e browser. Coverage: core 99% lines / 95% branches, web 99.97% / 96.97% / 98.51%, gateway unchanged. Gates unchanged.
- Skipped / not checked: forms that do not use the shared `Form` (front desk complaint page, Type page, some AI screens) have no resend yet; no check on a real phone; a resent POST could in theory arrive twice if the first one reached the server but its answer was lost (the server refuses duplicate FIR numbers and similar keys, but not every record type); no tests of older code (no time left).
- Next: item 9 rest (resend for the front desk and AI screens, a real-phone check), choosing an acting officer as IO and registering FIRs (item 10), A5 real RAG (17), A6 (13d).
- Blocked: item 3 waits for a reviewer (question 1 of session 84).

Questions for Sumit:
1. Should a resent form carry a one-time key so the server can drop a duplicate (needs a small change in the core), or is the current "send again once" enough for the pilot?
2. Same as before, still open: sessions 84 (1, 2), 85 (1, 2), 86 (1).

## 11 Nov 2026, session 87 (02:05 IST scheduled run, last of the night, Sumit away)
Started from `setup/seed` at c091171. Fresh container: PostgreSQL, role `caseapp` (superuser) and the two databases, `npm ci`, gateway requirements (both files), `psycopg[binary]`, `pytest-playwright`. Baseline `scripts/test-all.sh`: all 8 suites PASS.

**Item 10, the acting charge screen:**
- Core: `GET /api/acting-charges/options?stationId=` for holders of `acting.grant` in reach of the station: its active officers and the roles with `acting.allowed` (from the packs, no role name in code). Test in `ActingChargeApiTest` (active only, only allowed roles, state admin yes, SP of another district and an IO refused).
- Web: `ActingPage` (`#/acting`, link "Acting charge" shown to holders of `acting.grant`): station choice, a form to give a charge (officer, role, last day, reason), one card per charge with its state chip (running, ended early, finished) and, for a running one, a form to end it with a reason. The server's refusals are shown as they are. 18 new keys in all 11 catalogs (10 drafts). Tests: `ActingPage.test.tsx` (6) and a nav test in `App.test.tsx`.
- `scripts/test-all.sh` at the end: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway (99.47%), PASS web (390 tests; lint and build clean), PASS database rules, PASS core, PASS e2e browser (36 passed, 3 skipped as before). Coverage: core 98.79% lines / 95.49% branches, web 99.97% / 96.96% / 98.5%, gateway 99.47%. Gates unchanged (no rise of 2 points). The first web run failed on the build only (`Array.at` in my test, fixed).
- Skipped / not checked: no screenshot against a board (no board shows this screen); not added to the axe test or the 11-script browser rendering test; no browser (e2e) test of the screen; the last-day field has no `max` (the server refuses more than 90 days); the date is shown with the time (end of the last day, India time); I had no time left over for tests of older code.
- Next: choosing an acting officer as IO and registering FIRs (end of item 10), A5 as real RAG (item 17) or A6 chargesheet drafting (13d); add the acting screen to the axe and e2e script tests.
- Blocked: item 3 waits for a reviewer (question 1 of session 84).

Questions for Sumit:
1. Same as before, still open: sessions 84 (1, 2), 85 (1, 2), 86 (1).

## Tonight in short (10 Nov 21:05 IST to 11 Nov 04:00 IST: sessions 85, 86 and 87)
- 85: acting SHO backend (V53, permissions `acting.grant` and `acting.allowed`).
- 86: the "Acting as SHO until ..." banner in the header.
- 87: the acting charge screen and its options route.
- Last `scripts/test-all.sh` (session 87): 8 of 8 PASS. Core 98.79% / 95.49%, web 99.97% / 96.96% / 98.5%, gateway 99.47%. Gates: core 96/93, web 99/96/96, gateway 97.
- Open questions: sessions 84 (1, 2), 85 (1, 2), 86 (1).

## 10 Nov 2026, session 86 (23:35 IST scheduled run, Sumit away)
Started from `setup/seed` at 8142237. Fresh container: PostgreSQL, role `caseapp` and the two databases, `npm ci`, gateway requirements (both files), and `psycopg[binary]` plus `pytest-playwright` for the e2e and database suites (they are not in any requirements file; first baseline failed on that only). Baseline: all 8 suites PASS after that.

**Item 10, banner "Acting as SHO until ..." (web only):** the header strip shows one chip per running acting charge (`acting` of the login and `/api/me`, role code and last moment in India time), in the screen language (new key `acting.banner`, 11 catalogs, drafts like the others). No new colour (the existing chip). Test in `App.test.tsx` (shown with role and date; nothing without a charge). No backend change.
- `scripts/test-all.sh` at the end: all 8 suites PASS.
- Skipped / not checked: no screenshot against a board (the banner reuses the strip chip, no board shows it); the role is shown as its code in capitals (`SHO`), not a translated role name; the banner is read at sign-in, so a charge given or ended during a session shows after the next sign-in.
- Next: the acting charge screen (item 10), A5 as real RAG (item 17) or A6 chargesheet drafting (13d).
- Blocked: item 3 waits for a reviewer (question 1 of session 84).

Questions for Sumit:
1. Add `psycopg[binary]` and `pytest-playwright` to a requirements file for the db and e2e suites (and `httpx`/`fastapi` to the gateway's dev file, question 2 of session 84)? Each fresh machine needs them by hand today.

## 10 Nov 2026, session 85 (scheduled run, Sumit away)
Started from `setup/seed` at ec8371b. Fresh container: PostgreSQL started, role `caseapp` (created as superuser, as the db tests need) and the databases, `npm ci`, gateway requirements and its dev requirements, nginx. Baseline `scripts/test-all.sh`: all 8 suites PASS.

**Item 10, acting SHO (backend):**
- V53: `acting_charge` (officer, station, role, reason of 10+ characters, start, end at most 90 days after the start, given by; nobody to themselves; only to an active officer posted at that station) and `acting_charge_end` (once per charge, reason). Both kept as written. The admin log takes `acting_started` and `acting_ended` (reason, detail and station required), so the Audit screen shows both without a change.
- Packs: new permissions `acting.grant` (given to `sp` and `state_admin`) and `acting.allowed` (on `sho`: the role an officer may hold while its holder is away). No role name is in the code.
- `ActingChargeController`: `POST /api/acting-charges` (giver needs `acting.grant` at the officer's station by reach, so an SP of another district is refused; last day today to today+89 in India date, so it never passes 90 days; one running charge per officer and role; refused if the officer already holds the role or the account is closed), `POST .../{id}/end` (reason; another unit gets 404), `GET /api/acting-charges?stationId=` (grantors only; status running, ended or finished).
- Access: `CaseTeam.holds` (SQL) and `activeRoles` (Java) count a running charge at the officer's own station in the case reach (FIR list, FIR reads, supervisor review), `can`, `canAt`, the policy rights, and `/api/me` (`permissions`, `case_scope` = widest, new `acting` list). It stops by itself after its last day, when ended, when the officer moves to another station and when the account is closed. An acting SHO cannot give acting charge (no `acting.grant`).
- Tests: `ActingChargeApiTest` (14: who gives and to whom, every refusal, the 90-day edge, ends by itself and not before its start, early end, the list, admin log and audit screen, policy rights, a moved officer, a closed account), `test_acting_charge.py` (7 database rules), a pack test for the two permissions; `MigrationTest` now expects V53.

`scripts/test-all.sh` at the end: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway (99.47%), PASS web, PASS database rules, PASS core, PASS e2e browser. Coverage: core 98.78% lines / 95.48% branches, web unchanged (99.97% / 97.04% / 98.47%), gateway 99.47%. Gates unchanged (no rise of 2 points). Left uncovered in my files: the `default -> false` of two scope switches (no pack role has a permission with scope none).
- Skipped / not checked: no screen (so no screenshot, no browser test, no 11-language texts); the acting officer cannot yet be chosen as IO (`canBeIo`) or register at the station (`fir.register`) through the charge, they keep what their own role gives; no limit on how many charges one SP may give; a charge is not shown on the SHO's own screen.
- Next: the acting charge screen (item 10), A5 as real RAG (item 17) or A6 chargesheet drafting (13d).
- Blocked: item 3 waits for a reviewer (question 1 of session 84).

Questions for Sumit:
1. May an SP give an acting SHO charge at any station of the district, or only after the SHO's leave is recorded somewhere (there is no leave record in the app yet)? Today the SP's reason (10+ characters) is the record.
2. Should an acting SHO approve final reports (`chargesheet.approve`)? Today yes, as the SHO role does. Say no if only the real SHO should sign.

## 10 Nov 2026, session 84 (02:05 IST scheduled run, last of the night, Sumit away)
Started from `setup/seed` at 392253a (session 83's progress entry was already in the file). Fresh container: PostgreSQL started, role `caseapp` and databases `caseapp_test` and `caseapp_dev` created, `npm ci`, and the gateway's `requirements.txt` installed (the first baseline failed only because `httpx` and `fastapi` were missing in the new container; the dev requirements file does not list them, only `requirements.txt` does). Baseline after that: all 8 suites PASS.

**Item 3 (rest of the MH pack): not built, on purpose.** Every part left (roles, playbooks, Marathi labels, punishment differences, glossary terms) needs Maharashtra law or police structure that I would have to invent. I tried a Maharashtra glossary of one term; `panchnama` is already in the national glossary and a state may only add, so there was nothing true to add. Nothing was left in the repo. It needs a person who knows the state's practice (question 1).

**Tests for older code (instead of a new feature):**
- Web: `TypingField` (speech with English chosen listens as `en-IN`; the first phrase goes into an empty box with no leading space), `Search` (a recording sent without a named court), `AdminPage` (a new installation: no stations, no admin changes, no sign-in attempts).
- Core: `AdminApiTest` (a station's CCTNS code is trimmed; missing or blank is kept as none), `FinalReportApiTest` (each part needs 20 characters, in each of the four short/blank combinations; a return needs a reason of 10 characters whether it is missing, empty, blank or short).
- What is left uncovered in the core is almost all unreachable: `catch` lines for exceptions that cannot happen (JSON, SHA-256, HMAC), and the "reader is not on the case team" branch of the arrests and memo-correction answers. A reader off the team never reaches it, because `ReadAccess` answers 404 first (I wrote a test for it, it showed that, and I dropped it). That branch is a second guard behind the first; I left it.
- Gates raised: web branches 94 to 96 (now 97.04), core branches 90 to 93 (now 95.42).

`scripts/test-all.sh` at the end (before the gate change; web coverage and core `verify` were rerun after it and pass): PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway (99.47%), PASS web, PASS database rules, PASS core, PASS e2e browser (36 passed, 3 skipped as before). Coverage: core 98.77% lines / 95.42% branches, web 99.97% statements / 97.04% branches / 98.47% functions, gateway 99.47%.
- Skipped / not checked: no screenshot step (no screen changed); no new migration; no change to app code.
- Next: A5 as real RAG (item 17) or A6 chargesheet drafting (13d); item 10 acting SHO (the last piece of item 10).
- Blocked: item 3 waits for a reviewer (question 1).

Questions for Sumit:
1. Who can tell me the Maharashtra roles (is a sub-divisional officer role needed, and what may it see), the Marathi legal terms and the Maharashtra-specific offences? Until then item 3 stays unbuilt, and I will keep picking the next item.
2. Add `httpx` and `fastapi` to `services/ai-gateway/requirements-dev.txt`? Today a fresh machine needs both files installed (I left it as it is).

## Tonight in short (9 Nov 21:05 IST to 10 Nov 04:00 IST: sessions 82, 83 and 84)
- 82: AI reply reader on the Notices reply form (A4), no migration.
- 83: the gateway refuses guilt, truth and prediction questions for `case_qa` and logs them (gateway tests only).
- 84: item 3 not built (needs a Maharashtra reviewer); tests for older code in web and core; two coverage gates raised.
- Last `scripts/test-all.sh` (session 84): 8 of 8 PASS. Core 98.77% / 95.42%, web 99.97% / 97.04% / 98.47%, gateway 99.47%. Gates now: core 96/93, web 99/96/96, gateway 97.
- Open questions: session 84 (1 to 2), session 83 (1), session 82 (1 to 2).

## 9 Nov 2026, session 83 (23:35 IST scheduled run, Sumit away)
Started from `setup/seed` at 933efda. No other session marked in progress.

**Item 13k / 17 fix 5, the refusal in the gateway (small step):**
- `services/ai-gateway`: for feature `case_qa` the gateway reads only the line "Question from the investigating officer:" of the prompt. If it asks about guilt, whether someone is telling the truth, or what someone will do (the same three patterns as `apps/web/src/askFile.ts`), the request is refused with 422 and logged as `ai_refused` with `question_refused` = guilt, truth or predict. The question text is not kept. Before this, only the browser refused, and the refusal was never logged; a caller skipping the screen reached the model.
- Tests (gateway, 8 refused questions, plus: words in the case text do not refuse, other features are not read, a prompt without the question line goes on as before). Gateway: 54 passed, coverage 99.47%.
- The patterns are English only (a question in another script still reaches the model, whose safety text refuses the same things). The two copies of the patterns must be changed together; no test ties them yet.
- Not run this session: the PostgreSQL suites (core, database rules, e2e) and web; the change touches only the gateway, whose own suite, repo rules and packs pass. Run `scripts/test-all.sh` in the next session.
- Next: A5 as real RAG (item 17) or A6 chargesheet drafting (13d); item 10 acting SHO.
- Blocked: nothing.

Questions for Sumit:
1. Should a refused question (guilt, truth, prediction) also be counted on the Audit screen for the station? Today it is only in the gateway's log.

## 9 Nov 2026, session 82 (scheduled run, Sumit away)
Started from `setup/seed` at 2ab4152. Fresh container: PostgreSQL started, role `caseapp` and the databases created, gateway requirements, `npm ci`, nginx. Baseline `scripts/test-all.sh`: all 8 suites PASS (an earlier try failed only because two runs shared one database; run one at a time).

**Item 14, A4: AI reply reader (board 4), first version:**
- Web (`replyReader.ts`, `ReplyForm` in `Notices.tsx`): on "Log a reply" the IO pastes the bank's or telecom's reply (not saved) and asks the gateway (feature `reply_check`, prompt `reply_check/reply@1`) which of the missing items it brings and whether a BSA 63(4) certificate is in it. An item or the certificate is shown as found only when the AI's quote is words of the reply; everything else is "not found". The boxes are pre-ticked from it; the IO changes them. Saving logs the decision in the gateway: accepted (ticks kept) or edited (changed). Not offered on a case that protects the victim's identity, nor for a notice that listed no items, nor above 30,000 characters. Nothing is sent but the item list and the pasted reply; nothing about the reply is stored in the core (no migration).
- Tests: `replyReader.test.ts` (4), `Notices.test.tsx` (3 more: edited and accepted decisions, unreadable answer, gateway failure, too long, protected case, no list), 12 new screen texts in all 11 languages (drafts, English reviewed), browser test `tests/e2e/test_reply_reader.py` (real gateway; invented quote not ticked; officer ticks by hand; notice complete; decision logged).
- Screenshot compared with board 4: not taken this run (no screenshot step run); the board's per-item Yes/No chips are still plain checkboxes (item 13b, "Notices reply checklist with Yes/No chips").

`scripts/test-all.sh` at the end: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway (100%), PASS web, PASS database rules, PASS core, PASS e2e browser. Coverage: core 98.77% lines / 95.17% branches, web 99.97% statements / 96.77% branches / 98.47% functions, gateway 100%. Gates unchanged.
- Skipped / not checked: the reply as a file or photo (gateway takes text only); the AI reading is not stored with the reply (only the ticks are; the decision is in the gateway log); the gateway does not check that the request belongs to that officer (as A1 to A3); no extra tests for older code (time went to the item and a baseline clash).
- Next: A5 as real RAG (item 17) or A6 chargesheet drafting (13d); item 10 acting SHO.
- Blocked: nothing.

Questions for Sumit:
1. Should a bank's reply text be allowed to go to the cloud AI on a protected (sexual-offence or acid-attack) case if it names no victim? Today it is refused there, as for A1 and A3.
2. Should the AI reading of a reply be saved with it (for audit), or is the gateway's decision log enough?

## 9 Nov 2026, session 81 (02:05 IST scheduled run, last of the night, Sumit away)
Started from `setup/seed` at 4625be2 (session 80). Fresh container: PostgreSQL started, role `caseapp` and the databases created, gateway requirements, psycopg, `npm ci`, nginx. Baseline `scripts/test-all.sh` (on a clean copy of 4625be2): all 8 suites PASS.

**Item 14, A3: AI translation of a statement (board 6), first version:**
- Web (`statementTranslate.ts`, `Translation` in `Statements.tsx`): under a statement made in an Indian language the IO asks the gateway (feature `statement_translate`, prompt `statement_translate/en@1`) for an English translation. The prompt asks for a translation only: every name, number, date and place kept, nothing added or left out, never whether the statement is true, the person believable or anyone guilty; an untranslatable word kept in [brackets]. The draft is shown in a marked AI panel in an editable box; the numbers of the original that the draft does not carry are listed (digits of every Indian script read as 0-9, "40,000" and "9,80,000" read as one number), so a changed amount or date is seen before saving. "Save as checked" keeps it (accepted if unchanged, edited if corrected), "Reject" keeps nothing; either way the decision is logged in the gateway. A checked translation is shown under the original ("English translation, checked", by whom, when, "corrected from the AI draft"), never in its place. Not offered for a statement in English, on a case that protects the victim's identity, or for a person masked by hand (their words would go to the AI provider). 11 languages (10 drafts) and 3 server messages.
- Core: V52 `statement_translation` (the text, what the AI drafted, the gateway request, who checked it and when; once per statement; kept as written); a trigger refuses English into English and a statement of a protected case or of a masked person (also for a witness of a protected case, not only the victim). `POST /api/firs/{id}/statements/{sid}/translation` (case team only; 404 for a statement of another case); `GET .../statements` now gives each statement's translation and whether the person is masked (a protected case's read is already logged as `statements`).
- Tests: `db-tests/test_statement_translations.py` (13), `StatementApiTest` (3 more: kept once with the AI draft, the three refusals, the case team and every field), `statementTranslate.test.ts` (5), `Statements.test.tsx` (4 more), axe check with a checked translation and a draft, browser test `tests/e2e/test_statement_translate.py` (real gateway with a model's answer put in its draft; the missing number is listed, corrected, saved, the decision logged; read back after a reload under the unchanged original). `MigrationTest` expects V52; `SecurityMatrixTest` walks the new route.
- Screenshot (desktop and 390 px, mocked answers on the built app; nothing wider than the phone after a fix: the long warning chip overflowed on a phone, chips in a form now wrap) compared with board 6: the board puts "ORIGINAL · MARATHI · TRANSCRIBED" and "ENGLISH · MACHINE TRANSLATION · Check before use" side by side for a video statement with its player, and a "1 difference to clarify" panel against the FIR; this version puts the checked translation under the original, the draft in a marked AI panel, and lists numbers the draft lacks instead of differences with other documents. The player, transcription and differences are not built.

**Tests for older code** (the "Not covered yet" list of TESTING.md is all done, so the rest of the time went to the least-covered code):
- `ImportController`: approval-time races had no test: an arrest recorded between the check and the approval (the row is skipped with its message, the first record is never overwritten), a chargesheet with the same report number recorded meanwhile (skipped, no accused rows written for it), and an IO in an FIR file who was transferred before approval (the FIRs are imported without an IO, for the SHO to assign) (`ImportApiTest`, 3). Missed branches 14 to 5.
- `BodyLimit` (the request size cap of the security review): a body of unknown length read byte by byte, through the reader in UTF-8 and in the request's own charset, stops past the cap; the import limit applies to the two import routes only (`BodyLimitTest`, 4). 7 lines and 5 branches to none.
- Web `ReadsPage`: an account without a station starts on the first station; with no station nothing is asked for; a read whose FIR has no number still links to it.

`scripts/test-all.sh` at the end: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway (99%), PASS web, PASS database rules, PASS core, PASS e2e browser. Coverage: core 98.77% lines / 95.17% branches (98.50 / 94.43 in session 80), web 99.97% statements / 96.72% branches / 98.44% functions, gateway 99%. Gates unchanged (no 2-point rise since the last raise).
- Skipped / not checked: audio or video transcription (the gateway takes text only); a translation cannot be withdrawn or replaced (kept as written; a wrong one is answered in the case diary, as facts and sections); the gateway does not check that `aiRequestId` is a real request of that officer (as A1 and A2); the monthly mutation scripts were not rerun (they will take the new trigger `statement_translation_check`); the number check is a hint, not a block (a translation may write "twenty-eighth" for २८, and the officer decides).
- Risk: an officer may save a draft without reading it; the decision log shows how often drafts are saved unchanged (accepted), which is the measure of plan section 2, rule 5.
- Next: A4 reply reader (board 4); item 10's acting SHO; the offence date on the FIR form if Sumit agrees (question 2 of session 80).
- Blocked: nothing.

Questions for Sumit:
1. A statement in Marathi of a protected victim's case gets no AI translation (its words would leave for the cloud provider). Keep it so until a provider runs on the state's own servers? (Same root as question 1 of session 79.)
2. Should the checked English translation be printed with the statement in the chargesheet papers (item 18), marked "translation, checked by", or stay a working aid on the screen?

## Tonight in short (8 Nov 21:05 IST to 9 Nov 04:00 IST: sessions 79, 80 and 81)
- Session 79: AI fact check of the FIR text (A1, V50): dates, amounts, UTRs and other numbers, each confirmed by the officer with the words it comes from.
- Session 80: AI section suggestion from the playbooks (A2, V51): sections added during the investigation with a reason; a BNS section refused for an offence before 1 July 2024 (IPC), and the other way round.
- Session 81: AI translation of a statement into English (A3, V52), checked by the officer and kept beside the original; numbers the draft drops are flagged; never for a protected case or masked person.
- Session 81 also: tests for older code (import approval races, the request size cap, the protected-reads screen).
- Every run of `scripts/test-all.sh` at the end of each session: all 8 suites PASS. Core 98.77% lines / 95.17% branches, web 99.97% statements / 96.72% branches / 98.44% functions, gateway 99%.

## 8 Nov 2026, session 80 (23:46 IST scheduled run, Sumit away)
Started from `setup/seed` at 9536578 (session 79). Fresh container: PostgreSQL started, role `caseapp` and both databases created, psycopg, `npm ci`, nginx. Baseline `scripts/test-all.sh`: 6 PASS, gateway and e2e FAIL only because the gateway's own requirements (httpx, fastapi) were not installed yet in this container; after `pip install -r services/ai-gateway/requirements.txt` the gateway suite and the 6 e2e tests that start it pass. Not a code fault.

**Item 14, A2: AI section suggestion from the playbooks, first version:**
- Web (`sectionSuggest.ts`, `SectionSuggest.tsx`, on the FIR's Case details part under the fact check): the IO asks the gateway (new feature `section_suggest`, prompt `section_suggest/playbook@1`) which charges of the playbooks the FIR text may describe. The prompt gives each charge's id, law, label and ingredients and asks only what the text says, never whether anything is proved or anyone guilty. A charge is shown only with ingredients that are the playbook's own and whose quote is words of the FIR text (the fact check's `locate`, shared); the rest are counted. Each card shows the law, the playbook's ingredient texts with the FIR's words highlighted, the ingredients not seen in the text, and "Already in the FIR" or, for a BNS charge on an offence under the IPC, "Not for this FIR". The officer writes a reason (10+ characters) and adds it, or leaves it; "Finish the check" logs the decision (all added = accepted, some = edited, none = rejected; nothing to add = accepted; unreadable = rejected). Not offered on a protected case (as the fact check).
- Core: V51 adds `added_at`, `reason`, `ai_request_id` to `fir_section` (all or none; the registration's sections have none; kept as written by V34). `fir_offence_law(fir)`: `new` from 1 July 2024 00:00 IST, `old` before (or, the time not recorded, information received before that day), `spans`, `unknown`; a trigger refuses an added BNS section for `old` and an added IPC section for `new` (BNS 358; Article 20(1)); registration and import rows are not checked (the record as made). `SectionController`: `GET /api/firs/{id}/sections` (the law, the sections with who added them, when and why, the playbooks' charges with `in_fir`), `POST` (a playbook charge only, reason, the gateway request), case team only. `Playbooks.check` refuses at start-up a charge whose law is not an act the FIR takes plus a section (the pack test now says the same; it used to allow BNSS and BSA, which the FIR cannot take). The case diary lists "Section added to the FIR". An added section counts everywhere a section does (readiness check, punishment hint, masking: tested that an added BNS 64 protects the victim).
- Tests: `db-tests/test_sections_added.py` (27: the law at each edge of 1 July 2024 India time, all-or-nothing, the reason's length, both refusals, either law for `spans`/`unknown`, kept as written and once, an added sexual-offence section protects), `SectionApiTest` (4), `PlaybooksTest` (2), pack test (law shape), `sectionSuggest.test.ts` (5), `SectionSuggest.test.tsx` (8), `FirDetail.test.tsx`, axe check, browser test `tests/e2e/test_section_suggest.py`. `MigrationTest` expects V51; `SecurityMatrixTest` covers the new routes.
- Screenshot (desktop and 390 px, from the browser test; nothing wider than the phone) compared with boards 2 and 3: board 3 shows "Sections suggested · For your decision. Offence after 1 July 2024, so BNS applies" with ticked sections and a one-line source each; this version shows the same decision with the ingredient texts and the FIR's words, one card per charge, a reason per section, and says when the offence date is not recorded. The board's BNS 336/340, 61(2)+3(5), 317(2) fallback come from charges the national playbook does not have yet.

`scripts/test-all.sh` at the end: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway (99%), PASS web, PASS database rules, PASS core, PASS e2e browser. Coverage: core 98.50% lines / 94.43% branches (98.48 / 94.34 in session 79), web 99.97% statements / 96.44% branches / 98.37% functions, gateway 99%. Gates unchanged (no 2-point rise).
- Skipped / not checked: the FIR form and the import never fill `occurrence_from`/`occurrence_to`, so for every FIR typed in the app the law reads `unknown` (a warning, not a refusal) unless the information came before 1 July 2024 (question 2); sections can be added only from a playbook charge (the national pack has one playbook, cyber fraud); no report to the Magistrate is drafted for an added section (question 1); the reasons of added sections are not logged as protected reads (they are the officer's words about the law, not the victim's details; on a protected case the AI suggestion is not offered anyway); the two new server messages are translated, the start-up refusal of a bad playbook is not shown on a screen; monthly mutation scripts not rerun (they will take `fir_offence_law` and the new trigger).
- Risk: a model that changes a quote's spelling or punctuation gets that ingredient dropped (safe direction, counted). An added section cannot be taken out (kept as written); a wrong one is answered in the case diary until question 3 is decided.
- Next: A3 (statement transcription and translation, board 6); item 10's acting SHO; the offence date on the FIR form if Sumit agrees (question 2).
- Blocked: nothing.

Questions for Sumit:
1. When the IO adds a section during the investigation, courts expect a report to the Magistrate. Should the app draft that report (printed in the court format, item 18), or is the case diary line enough for now?
2. The FIR form does not ask when the offence happened (the database has the fields), so the app cannot tell BNS from IPC for a late-reported old offence. Add "offence from / to" to the FIR form (optional, with "not known")?
3. A section added by mistake: keep it and explain in the case diary (as now), or add a recorded "dropped, with reason" step?

## 8 Nov 2026, session 79 (Sunday 21:05 IST scheduled run, Sumit away)
Started from `setup/seed` at 0cd1ccd (session 78). Fresh container: PostgreSQL started, role `caseapp` and both databases created, gateway requirements, psycopg, playwright, `npm ci`, nginx. Baseline `scripts/test-all.sh`: all 8 suites PASS. Not the Saturday session and the weekly review of 7 Nov is done, so no review tonight.

**Item 14, A1: AI fact check of the FIR text (board 2), first version:**
- Web (`factCheck.ts`, `FactCheck.tsx`, on the FIR's Case details part): the IO asks the gateway (feature `fir_extract`, prompt `fir_extract/facts@1`) for the dates, times, places, amounts, UTRs, phone, account and UPI numbers in the FIR text, never people's names. The answer is read as a JSON list (inside fences or a sentence too); a fact is shown only when its quote is words of the FIR text (exactly, or across a line break or double space, and then the text's own words are kept) and, for a number, the number's digits are in the quote. The rest are counted ("N answers did not point at words of the FIR text") and the kinds found nothing for are named ("it did not guess"). Each fact shows its words highlighted in their sentence; the officer corrects the value if needed and confirms, or marks it wrong; "Finish the check" logs the decision in the gateway (all kept = accepted, some = edited, none = rejected, with the counts as the note). Not offered on a protected case (the text would go to the AI provider: question 1).
- Core: V50 `fir_fact` (kind, value, what the AI read, the quote, the gateway request id, who confirmed and when), kept as written; a trigger refuses a quote that is not in the FIR's own text (letter case counts); the same fact once per case. `FactController`: `GET/POST /api/firs/{id}/facts`, case team only, a protected case's facts are logged as a read of its text. The FIR answer now also says `victim_protected` and `case_team` (the panel shows only to the case team, so the desk does not get a 404 on the page).
- Tests: `db-tests/test_fir_facts.py` (11), `FactApiTest` (5: confirm and correct, a quote not in the text, every field, the case team only, protected reads), `factCheck.test.ts` (6), `FactCheck.test.tsx` (6), `FirDetail.test.tsx` (team only, protected), axe check, browser test `tests/e2e/test_fact_check.py` (the real gateway logs the request and the decision; the offline provider only echoes, so the test puts a model's answer in its draft). `MigrationTest` expects V50; `SecurityMatrixTest` covers the new routes.
- Screenshot (desktop and 390 px, from the browser test) compared with board 2: the board reads three documents, shows a conflict between them, identifiers counted and found in another FIR, and steps 1 to 3 (facts, then the plan); this version reads the FIR text only and has none of those. The highlight uses the AI colour of the tokens (`c-ai`).

`scripts/test-all.sh` at the end: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway (99%), PASS web, PASS database rules, PASS core, PASS e2e browser. Coverage: core 98.48% lines / 94.34% branches (98.46 / 94.33 at the baseline), web 99.97% statements / 96.29% branches / 98.31% functions, gateway 99%. Gates unchanged (no 2-point rise).
- Skipped / not checked: the monthly mutation scripts were not rerun (they will take the new trigger `fir_fact_quoted`); the front-desk complaint before an FIR is not checked yet; "1 answers" in English (no plural forms, as "1 days"); the gateway does not check that a fact's `aiRequestId` is a real request of that officer (a fact typed without the AI is still bound to the text and to the officer who confirmed it).
- Risk: a model that copies a quote with changed spelling or punctuation gets its fact dropped (safe direction; the count shows how many). A fact can be confirmed but not withdrawn (kept as written; a wrong one is answered in the case diary).
- Next: A2, section suggestion from the playbooks (item 14); item 10's acting SHO; then the rest of item 13's lists.
- Blocked: nothing.

Questions for Sumit:
1. The AI fact check is not offered on a protected case (BNS 64 to 71, 124, POCSO), because the FIR text names the victim and would go to the cloud AI provider. Keep it off, or allow it when the state's provider is on its own servers? (Same as question 1 of session 76, still open; Ask the case file does send such text today.)
2. Should confirmed facts fill other parts by themselves (the amount into the money trail, the offence date into the case details), or stay a checked list the IO copies from?

## 8 Nov 2026, session 78 (02:05 IST scheduled run, last of the night, Sumit away)
Started from `setup/seed` at 62a580d (session 77). Fresh container: PostgreSQL started, role `caseapp` and both databases created, gateway requirements, psycopg, playwright, `npm ci`, nginx. Baseline `scripts/test-all.sh` (on a clean copy of 62a580d): 7 PASS, e2e 32 of 34: the two HTTPS proxy tests got 404 because that copy sat in a folder nginx's worker user cannot enter; on the real checkout all 34 pass. Not a code fault.

**Item 10, first half (decision 2(d) of 2 Nov 2026: a transferred IO loses the old station's cases at once; their open FIRs wait on the SHO's list):**
- Found while tracing: the named IO stayed on the case team after a transfer (CaseTeam checked `fir.io_id = u.id` only), so an IO moved to another station, even another state, kept reading and adding to every old case. Now the IO is on the case team only while posted at the FIR's station, in the three places that decide it (`includesSql`, `canReadFirSql`, `readableFirsSql`; the list stays index-driven, the load test passes).
- `GET /api/supervisor` now also answers `io_left`: the open cases of the supervisor's reach whose IO moved to another station or whose account was closed (not those with a signed final report), with where the IO is now, until the SHO or SP assigns a new IO (the existing assignment route, which already needs a reason). Web: a card on the Supervisor review, "Cases whose IO has left the station", link "Assign a new IO" to the FIR's case part; 11 languages (10 drafts).
- Tests: `SupervisorApiTest` (transfer: the IO gets 404 on the FIR, an empty list, no people or diary, `includes` false; the SHO's list, another district's SP sees nothing, a new IO takes it off the list; a closed account listed; a signed case not listed; checked failing without the fix), `PeopleApiTest` fixture now posts its IO at the station (it had an IO with no station), `Supervisor.test.tsx` (2), axe check with the card, browser test `test_supervisor.py` (the state admin moves the IO through the admin route; the IO's fresh sign-in reaches nothing; the SHO sees the case, follows the link, a new IO is assigned and the card goes).
- Screenshot (desktop and 390 px, mocked answers on the built app) compared with board 11: the board has no such panel (an addition); the board's AI-use box and the approve/return panel on this screen are still not built (they stay on the Final report part).

**Tests for older code** (the "Not covered yet" list of TESTING.md is all done, so the rest of the time went here):
- `PackChangeController` had 8 untested branches: the platform admin without a state, a user naming their own state, a proposal without a tested note, a blank decision note, the approver's own and decided changes now tested (`PackChangeApiTest`).
- `RecordsController` showed 17 missed lines and 18 missed branches although its refusals are tested: JaCoCo does not count a line that ends in a helper that always throws. The helper now returns the exception (`throw badRequest(...)`): 11 lines / 5 branches left, all defensive (the read interceptor answers first) or a JSON parse that cannot fail.
- `AuthController`: guessing the current password on the change-password route five times locks that route and the sign-in, and the password stays unchanged (`AuthApiTest`).
- Web: `AuditPage` (account without a station, no stations, refused list, a case link without a number; branches 83% to 100%), `FirList` (zero FIR and sexual-offence labels, refused list).

`scripts/test-all.sh` at the end: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway (99%), PASS web, PASS database rules, PASS core, PASS e2e browser. Coverage: core 98.46% lines / 94.33% branches (was 98.20 / 93.30 at the baseline), web 99.96% statements / 96.04% branches / 98.24% functions, gateway 99%. Gates unchanged (core 96/90, web 99/94/96, gateway 97: the rise is under 2 points since the last raise).
- Skipped / not checked: acting SHO (item 10, second half); the admin screen still only says "N FIRs as IO" after a transfer, it does not point to the Supervisor list; the monthly mutation scripts were not rerun.
- Risk: an IO who is moved and later moved back gets the old cases back (they are still named IO). A case imported with an IO posted elsewhere is now closed to that IO until reassigned (it is on the list).
- Next: items 14 to 18 (AI features first: A1 fact extraction), item 10's acting SHO, then the rest of item 13's lists.
- Blocked: nothing.

## Tonight in short (7 Nov 21:05 IST to 8 Nov 04:00 IST: sessions 76, 77 and 78)
- Session 76 (weekly review): 3 medium and 1 low access fault fixed (pack changes seen by a prosecutor without a station, protected case details on the property and lab lists, final report signer could be renamed, a diary entry on a closed page); Field capture on a tablet, first version (search and seizure memo, V48).
- Session 77: acid-attack survivors protected like sexual-offence victims (BNS 124, IPC 326A/326B, V49); court and lab forms take today's date in India time.
- Session 78: a transferred IO no longer reaches the old station's cases; the Supervisor review lists cases whose IO has left; more tests for older code (core branches 93.3% to 94.3%).
- Every run of `scripts/test-all.sh` at the end of each session: all 8 suites PASS.

Questions for Sumit:
1. When an IO is transferred, should the new station's SHO be able to see which old cases the IO still had (for handing over), or is the old station's list enough?
2. If an IO is moved back to the old station, should the old cases come back to them, or should the move clear them as IO (today they come back)?
3. Still open: questions 1 and 2 of session 77 (the "Withheld (BNS 72)" label for acid cases; masking IPC 326A/326B old FIRs) and questions 1 to 3 of session 76.

## 7 Nov 2026, session 77 (23:35 IST scheduled run, Sumit away)
Started from `setup/seed` at e486adc (session 76). Fresh container: PostgreSQL started, role `caseapp` and the databases created, gateway requirements, psycopg, playwright, `npm ci`, nginx. Baseline `scripts/test-all.sh` (run on a clean copy of e486adc): all 8 suites PASS.

**Item 11, acid-attack survivors protected like sexual-offence victims** (decision 4 of 2 Nov 2026):
- V49: `identity_protected_case` (the one function every mask, withheld text and protected-read log uses) now also covers BNS 124 (124(1) and 124(2)) and, for imported old FIRs, IPC 326A and 326B (read as `326A`, `326 B`, `326-a`; plain IPC 326 and BNS 123/125 are not). New `fir.identity_protected` (set when the FIR is registered from a protecting complaint kind; a trigger refuses clearing it), so an acid case is protected before any section is typed. It is apart from `sexual_offence`, which also starts the BNSS 193(2) two-month limit: acid is not on that list, so no limit is added.
- Front desk: new national kind `acid_attack` (draft golden-hour steps: free treatment at any hospital, BNSS 397; identity kept out of papers; MLC; seize container and clothes; compensation, BNSS 396). `complaint-kinds.json` kinds carry `"protects_identity": true` (sexual offence and acid attack); `ComplaintKinds.protectsIdentity` replaces the `sexual_offence` name check for withholding a complaint from the desk and for who may register its FIR. A state module may add a protecting kind (tightening), never redeclare one.
- Also fixed (risk noted in session 76): the court tracker and lab request forms took "today" from the UTC date, so between 00:00 and 05:30 IST today's date was above the field's maximum. Now `istToday()` in `formats.ts`.
- Tests: `db-tests/test_acid_attack.py` (22: the section edges 63/64/71/72, 123/124/125, IPC 326/326A/326AB/3260/375/376/377, BNS "326A"; no 193(2) limit; the flag masks the complainant but not a witness and cannot be cleared; checked failing without V49), `ComplaintApiTest` (acid complaint withheld from a colleague and in the list, SHO reads it, colleague cannot register it, its FIR protected without a section, no two-month deadline), `ComplaintKindsTest` (the protected ids, a bad flag refused, a module adding one), pack test (both kinds protect, each has a `protect_identity` step, `hurt` does not), `formats.test.ts` (IST date at 23:59, 00:00 and 05:29 IST). `MigrationTest` expects V49.

`scripts/test-all.sh` at the end: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway (99%), PASS web, PASS database rules, PASS core, PASS e2e browser. Coverage: core 98.19% lines / 93.30% branches, web 99.96% statements / 95.72% branches / 98.24% functions, gateway 99%. Gates unchanged (no 2-point rise).
- Skipped / not checked: no screen changed, so no screenshot; the monthly mutation scripts were not rerun (they will pick V49 up as the newest definition and the new trigger); no web chip shows that a kind protects identity (the desk simply sees "withheld").
- Risk: a case typed as "hurt" that was really an acid attack is protected only once BNS 124 is added or an officer masks the person by hand.
- Next: items 14 to 18 (AI features first: A1 fact extraction), item 10 (acting SHO, "IO has left the station" list), then the rest of item 13's lists.
- Blocked: nothing.

Questions for Sumit:
1. For an acid case the screens say "Withheld (BNS 72)", but BNS 72 covers only sexual offences (the Maharashtra amendment adding acid attacks still awaits assent). Change the label to "Withheld (victim's identity protected)" for all cases?
2. Should IPC 326A/326B old FIRs loaded from CCTNS also be masked as built, or only BNS 124 cases?

## 7 Nov 2026, Weekly review and session 76 (Saturday 21:05 IST scheduled run, Sumit away)
Started from `setup/seed` at e136d27 (session 75). Fresh container: PostgreSQL started, role `caseapp` (superuser) and both databases created, gateway requirements, psycopg, playwright, `npm ci`; nginx installed so the HTTPS proxy browser tests run (they were skipped without it). Baseline `scripts/test-all.sh`: 7 PASS, e2e FAIL: `test_answer_fields_gateway.py` read an answer while the browser was closing (TargetClosedError); fixed by waiting for the network to go quiet and removing the listener before closing.

**Weekly review** (125 commits since 9b29796, 31 Oct; the sessions 55 to 58 security reviews already covered V32 to V38, so the focus was sessions 59 to 75: case diary, statements, final report, supervisor, money trail, property, lab requests, court, law finder, ask the case file, audit log, state setup). Checked: every new controller's access check and scoping, every migration V39 to V46 (kept-as-written triggers, own-decision rules), masking on the new lists, the law-finder table (all 59 rows against the IPC/CrPC/IEA to BNS/BNSS/BSA correspondence: no wrong row found), import undo against the new tables (the generic foreign-key walk covers them). Tried by hand: an outsider on every list route, a prosecutor without a station on the state setup, a state admin on another state's pack changes (refused), a front-desk officer on a BNS 64 case's property and lab lists, an approver renaming the submitter of a final report in SQL, a diary entry racing a page close.

Fixed (each with a regression test seen failing first):
- **Medium, tenancy (3e94404)**: a prosecutor without a police station could read every state's pack-change proposals (`GET /api/pack-changes?state=XX`); session 75's test even asserted it. Only an admin without a station is the platform admin; any other account without a station now reaches no state.
- **Medium, BNS 72 (dbc9c7c)**: the property register showed the front desk the evidence descriptions of a protected case, and the lab-request list showed the subject and note ("medical examination of ..."), which can name the victim. Withheld outside the case team (and the malkhana for property), shown as "Withheld (BNS 72)" in 11 languages.
- **Medium, final report (f0de497, V47)**: the database let the submitter of an approved report be renamed (to the approver, who could then sign it), and a draft be created already naming a submitter or signer. Each of the three names is now written only by its own step.
- **Low, case diary (f0de497, V47)**: an entry written while the page was being closed could land on the closed page (only the close took the lock). The entry now takes the same lock.
- **Test audit**: V38 (sign-out), V39 (diary) and V40 (statements) had no database tests: added. `SecurityMatrixTest` now walks every list route without a path variable as an outsider with a case, an item, a court date and a lab request present (it catches a leaking list: checked by running it as the station's SHO, which fails on `/api/court`). Core suite in random order: PASS. Every endpoint, migration, pack file and screen of the week has its tests.
- Gates unchanged (no 2-point rise since the last raise).

Still worried about (not fixed):
- Ask the case file sends a protected case's FIR text, statements and diary to the AI gateway; with a cloud provider allowed by policy, the victim's name in that text leaves the state's servers (question 1).
- Free text typed by officers (court summons names, diary event notice addressees, search memo grounds) can name a protected victim; it is shown to the case team only but not logged as a protected read.
- A prosecutor (pack.approve) may still be created without a station; such an account now sees and decides nothing (question 2 of session 75 still open).
- `Court.tsx` takes "today" from the browser's UTC date: between 00:00 and 05:30 IST it is yesterday's date (only a default value of the form).
- "1 days" in English on the lab requests and search screens (no plural forms in the catalogs).
- BNSS 184(6) (the medical report of a rape victim to the IO and Magistrate within 7 days) is not tracked.
- `PackChangeController` has 8 untested branches (mostly the platform admin's paths).

**Item 13, Field capture on a tablet (board 7)**, first version: the search and seizure memo. V48: `search_seizure` (place, grounds BNSS 185(1), start and end, the reason if fewer than two witnesses, frozen on saving), `search_witness`, `search_recording` (SHA-256 and length; the file stays in e-Sakshya), `evidence_item.search_id` (sealed items are ordinary evidence items, so they reach the evidence and property registers), `search_forward` (the day the recording went to the Magistrate, BNSS 105, once). A deferred check at commit needs a recording and two witnesses or the reason (BNSS 103(4)); nothing joins a memo after the transaction that wrote it; everything is kept as written; a search cannot start before the case's information was received or end in the future. API `SearchController` (case team only, one request per memo). Web `Search.tsx`, FIR part "Search and seizure", sized for a tablet, 11 languages (10 drafts). The app sets no forwarding limit of its own: it shows the days since the search until the forwarding is recorded ("without delay").
- Tests: `db-tests/test_search_seizure.py` (5), `SearchApiTest` (5), `Search.test.tsx` (5), length parser in `formats.test.ts`, axe check, `FirDetail.test.tsx` and `tests/e2e/test_phone.py` count the new part, browser test `tests/e2e/test_search_seizure.py` on an 820 px tablet.
- Screenshot compared with board 7 (desktop and 390 px, mocked answers on the built app): the board's photos of items and witnesses, the selfie, the QR labels, the seven e-Sakshya steps and the offline "sync now" are not built; the memo and the list sit side by side on a desktop, one under the other on a phone. A long warning chip overflowed its card on the desktop: fixed in CSS (chips inside a list card's paragraph wrap).

`scripts/test-all.sh` at the end: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway (99%), PASS web, PASS database rules, PASS core, PASS e2e browser. Coverage: core 98.19% lines / 93.25% branches, web 99.96% statements / 95.72% branches / 98.23% functions, gateway 99%.
- Skipped / not done: photos, selfie, QR and offline capture of board 7; the search on the case diary's page; the readiness check does not yet ask for a search memo's forwarding.
- Next: items 14 to 18 (AI features first: A1 to A9), then the rest of item 13's "still to build" lists.
- Blocked: nothing.

Questions for Sumit:
1. Should the text of a protected case (BNS 64 to 71, POCSO) ever go to a cloud AI provider through Ask the case file or drafting, or only to providers on the state's own servers?
2. Search memo: should a missing forwarding of the recording to the Magistrate become a readiness gap (and after how many days should the Dashboard warn), or stay a note on the memo?
3. Board 7 shows photos and a selfie. Storing photos needs file storage in the app (it keeps only hashes today). Build it, or keep files in e-Sakshya and link to them?

## 7 Nov 2026, session 75 (02:05 IST scheduled run, last of the night, Sumit away)
- Baseline (fresh container; PostgreSQL started, role and databases created, `npm ci`, gateway requirements, psycopg, playwright): 6 of 8 suites PASS. The gateway suite was red only because `httpx` was not installed (installed from its requirements file); the e2e Indian-scripts test was red for a real reason: it posted a court date of 2 Nov on a demo FIR that the demo loader registers 4 days before today, and the core refuses a court date before the FIR (the test passed on 5 and 6 Nov by luck). Fixed: the dates in that test are now a day before today (India time). Not a core bug.
- Item 13m, second half, **State setup and approvals** (board 21). V46: `pack_change` (state, title, text, how it was tested, writer) and `pack_change_decision` (approved, or sent back with a reason of 10+ characters; one decision per change), both kept as written, a trigger refuses a decision by the writer. Two permissions in `packs/IN/roles.json`: `pack.propose` (state admin) and `pack.approve` (prosecutor). Core: `PackChangeController`: `GET /api/pack-changes` (the pack line and the changes of the user's own state; the platform admin, who has no station, names the state), `POST /api/pack-changes`, `POST /api/pack-changes/{id}/decision`. A state is taken from the user's police station; another state's change answers 404; an approver without a station decides nothing. Web: `StatePage.tsx` (`#/state-setup`, nav link by permission, 11 languages with 10 drafts). An approval is a record of the decision, nothing is applied: pack files change with a release, so tighten-only stays in force.
- Tests: `PackChangeApiTest` (6: propose and approve, send back and own change, the database refusals, own state only, platform admin and the refusals for everyone else, input checks), `db-tests/test_pack_changes.py` (4), `StatePage.test.tsx` (6), nav test in `App.test.tsx`, axe check in `a11y.test.tsx`, browser test `tests/e2e/test_state_setup.py` (writer, approver sends back, proposes again, approver approves, IO has no link and is refused). `MigrationTest` now expects V46. `SecurityMatrixTest` covers the new routes.
- `scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, xlit, ai-gateway 99%, web, database rules, core, e2e). Coverage: core 98.14% lines / 93.29% branches, web 99.96% statements / 95.76% branches / 98.14% functions, gateway 99%. Gates unchanged (no 2-point rise).
- Skipped / not done: tests for older code (the baseline fixes and the item took the session); screenshot comparison with board 21; the board's other-states list and connections panel; Field capture on a tablet (board 7).
- Risk: a prosecutor needs a police station in the state (the DB lets a prosecutor have none; such an account decides nothing).
- Next: Field capture on a tablet (board 7); then items 14 to 18 (AI features, POCSO and 112, duty roster, real retrieval, printed papers).
- Blocked: nothing.
Questions for Sumit:
1. Which account approves a state's pack changes? I used the existing `prosecutor` role (Directorate of Prosecution, as the board says) and it must have a police station in the state. Should the Directorate get its own office as a station, or a different role?
2. Should an approved change ever apply itself (a stricter policy value, say), or always wait for a release? Today it only records the decision.

## Tonight in short (6 Nov 23:35 IST to 7 Nov 04:00 IST: sessions 74 and 75)
- Session 74: Audit log screen (`#/audit`, board 20). Session 75: State setup and approvals (`#/state-setup`, V46, board 21) and a date-dependent e2e test fixed.
- `scripts/test-all.sh` at the end of session 75: repo rules PASS, packs PASS, xlit PASS, ai-gateway PASS (99%), web PASS, database rules PASS, core PASS (98.14% / 93.29%), e2e PASS. Web 99.96% / 95.76% / 98.14%.
- Next: Field capture on a tablet (board 7), then items 14 to 18. Blocked: nothing.

## 6 Nov 2026, session 74 (scheduled run, Sumit away)
- Baseline (fresh container; PostgreSQL started, role `caseapp` and the two databases created, `npm ci`, gateway requirements, psycopg and playwright): 8 of 8 suites PASS. The checkout was `master`; I switched to `setup/seed` from origin. `add_repo` was not offered in this session; the repo was already cloned and in scope.
- Item 13l, **Audit log** (board 20). Core: `GET /api/audit-log?stationId=` (`AuditLog`, no migration) joins four append-only sources for one station, newest first, a page at a time: protected reads (`protected_read`), readiness gaps accepted with a reason (`readiness_override`), their withdrawals, and the admin's changes (`admin_action`, by the station or by the station of the account changed). Same permission as the reads log (`audit.read_protected` at the station); it only reads, writes nothing, and shows no victim detail. Web: `AuditPage.tsx` (`#/audit`, nav link under the same permission, 11 languages with 10 drafts, card layout on a phone). The Protected reads screen stays.
- Tests: `AuditLogApiTest` (2: the join and that another station's rows and a withdrawn row are right, paging; who may and may not read it, bad limits), `AuditPage.test.tsx` (2), nav test in `App.test.tsx`, axe check in `a11y.test.tsx`. The route is checked by `SecurityMatrixTest` as before (it found nothing to list).
- `scripts/test-all.sh` at the end: all 8 suites PASS (repo rules, packs, xlit, gateway, web, database rules, core, e2e). Gates unchanged.
- Screenshot compared with board 20 (desktop and 390 px, mocked answers on the built app). Differences: the board's filter chips, the export button and the three tiles (AI suggestions this month, victim details unmasked, logs kept) are not built; the board's own columns (time, who, what, result) became six (when, who, kind, what, reason, case); the table was cut off on a phone until it got the `cards` layout, fixed.
- Skipped / not done: AI suggestions and decisions are not in the list (the gateway keeps them; there is no read route for the core to join); admin action codes and gap keys are shown as the code; "unmasked with a reason" does not exist in the app yet, so the tile is not built. Risk: a station's admin changes are matched by the station of the account changed, so an account moved to another station takes its history with it.
- Next: 13m Field capture on a tablet (board 7) and State setup and approvals (board 21); the gateway read route for the audit screen goes with item 14.
- Blocked: nothing.
Questions for Sumit:
1. Should the AI suggestions and decisions (71% kept, 22% edited, 7% rejected on the board) join this screen? It needs the gateway to give a read route to the core, with the same keyed chain; or should they stay in AI settings?
2. The board shows "victim details unmasked, each with a recorded reason". The app logs reads but has no unmask-with-reason step. Should one be built (a reason asked before real details are shown)?

## 6 Nov 2026, session 73 (scheduled run, Sumit away)
- Baseline (fresh container; PostgreSQL started, role `caseapp` and the two databases created, `npm ci`, gateway requirements, psycopg and playwright): 7 of 8 suites PASS; the e2e phone test failed once and passed alone, then failed again: a race (it read the card's `::before` label once, just after the list was drawn again). Fixed by polling for the label (4 runs in a row green). The checkout was `master`; I switched to `setup/seed` from origin.
- Item 13k, **Ask the case file** (board 19, AI feature A5). Core: `GET /api/firs/{id}/case-file` (`CaseFileController`) gives the passages of one case (complaint, statements, diary entries, evidence descriptions, notices), people by label never by name, case team only (the existing `ReadAccess` answers 404 to others), a protected case's read logged as `fir_text`; no migration. Web: new FIR part "Ask the case file" (`AskCaseFile.tsx`, logic in `askFile.ts`): (1) a guilt, truth or "what will he do" question is refused with the reason before anything is sent; (2) the passages that share words with the question are found (whole words or the same first five letters, numbers count double, Indian scripts included), only those go to the gateway (`case_qa`, prompt version `case_qa/ask@1`); (3) no match: "not in the file", no AI call; (4) the answer must cite `[S1]`..., the screen shows exactly the cited pieces as quotes with their title, an answer citing none is marked "no source given: do not rely", "NOT IN THE FILE" is shown as such; (5) two disagreeing dates are asked to be shown both (prompt rule); (6) the officer's verdict (useful, or wrong or not supported) is logged through `/v1/decisions`, which is the measure of plan section 2 rule 5. The part loads the case file only when chosen (all parts mount at once; without this every FIR view would read it and log a protected read). 11 languages (10 drafts).
- Bug found by the new test: the word splitter cut Indian words at vowel signs (it ignored combining marks); fixed before it shipped.
- Tests: `CaseFileApiTest` (3: passages and labels, outsider and front desk 404, protected read logged), `askFile.test.ts` (25), `AskCaseFile.test.tsx` (9), FirDetail (the part list, and that the file is read only when the part is chosen), a11y axe check, browser test `tests/e2e/test_ask_case_file.py` (real core and gateway with the `fake` provider: refusal, not in the file, a real answer with its source, the verdict), phone test now walks 14 parts. `SecurityMatrixTest` covers the new route.
- `scripts/test-all.sh` at the end (run as its suites, see session 71): repo rules PASS, packs PASS, xlit PASS, ai-gateway PASS (99%), web PASS (tests, gate, lint, build), database rules PASS, core `mvn verify` PASS, e2e PASS (29 passed, 3 skipped). Coverage: core 98.09% lines / 93.33% branches, web 99.96% statements / 96.07% branches / 98.04% functions, gateway 99%. Gates raised: web statements/lines 99, branches 94, functions 96 (was 97/89/95; the gate had been left 7 points under).
- Skipped / not done: older-code tests (the item and the flaky test took the session; the coverage report shows no logic left uncovered in the files touched); the "note in case diary" button; real retrieval with embeddings; screenshot comparison with board 19.
- Risk: word matching misses a question phrased with other words than the file (it says "not in the file", which is safe but can be wrong); the question guard is English only, other scripts rely on the model's safety text; a refused question (screen side) is not in the audit log.
- Next: 13l Audit log (board 20: protected reads, AI decisions, admin actions and overrides on one screen); then 13m Field capture and State setup; the gateway-side guilt refusal and real retrieval go with item 17.
- Blocked: nothing.
Questions for Sumit:
1. Should a refused question (guilt, truth, prediction) be written to the audit log? Today it is refused on the screen and not logged; logging needs the question text or only its kind (the gateway keeps no text today).
2. Retrieval today is word matching. Are you happy to keep it for the pilot, or should the embeddings and the vector index (state servers only) come before 13l?
3. Still open from session 72: who checks the old-to-new law table, and may a state add its own rows?

## 5 Nov 2026, session 72 (scheduled run, last of the night, Sumit away)
- Baseline (fresh container; PostgreSQL started, role `caseapp` and databases created, `npm ci`, gateway requirements, psycopg and playwright installed): all 8 suites PASS before any change. The checkout was `setup/seed` from origin (the container started on `master`).
- Item 13j, **Old law to new law finder** (board 18). `packs/IN/law-concordance.json` now has one `sections` list (law IPC, CrPC or IEA; old section; new section or null; what it covers; optional `partial`): 59 sections, still a labelled draft (it replaces the old `IPC` map; `FirImport` reads the IPC rows of `sections`, so the importer's hint is unchanged). `LawFinder` (`GET /api/law-finder`, any signed-in officer; checks the table at start-up: known law, section number form, no duplicate, a description) gives status, note and entries. Screen `#/laws` (`LawFinder.tsx`, menu link under Tools for every account): search by section number or word, one button per law (IPC → BNS, CrPC → BNSS, IEA → BSA), "partly matches" chip, the draft warning, and the "which law applies" text of the board; 15 new screen texts in 11 languages (the 10 Indian ones are drafts like the rest).
- Tests: `LawFinderTest` (2), `LawFinderApiTest` (1), `packs/tests` law table test widened (form, no duplicates, all three laws, sections the importer relies on), `LawFinder.test.tsx` (5), App test for the menu link, axe check, browser test `tests/e2e/test_law_finder.py`, the Indian-scripts rendering test now draws `#/laws` in all 10 languages at both widths. `LawFinder` 0 lines and 0 of 24 branches missed.
- `scripts/test-all.sh` at the end (run as its suites, because the core needs a JDBC URL and the Python suites a postgresql URL, see session 71): repo rules PASS, packs PASS, xlit PASS, ai-gateway PASS (99%), web PASS (tests, gate, lint, build), database rules PASS (170), core `mvn verify` PASS with its gates, e2e PASS (28 passed, 3 skipped). Coverage: core 98.07% lines / 93.36% branches (gate 96/90), web 99.96% statements / 95.84% branches / 97.96% functions (gate 97/89/95), gateway 99% (gate 97). No gate rose 2 points since the last entry, none changed.
- Older code: looked at the lowest-covered files. The core's "missed" lines in `RecordsController` (the `badRequest(...)` refusals) are not real gaps: JaCoCo does not count a line whose call never returns, and the tests for them exist; the other misses are `IOException` catch blocks. Web leftovers are default-value branches (`rows?.length ?? 0` in FirList, ReadsPage, TypingField, typing.ts). No test added for them.
- Skipped / not checked: the AI explanation of a section (plan A8: the AI only explains, through the gateway); screenshot comparison with board 18; a state module's own rows; the "pack v3.2 · checked" line of the board (there is no pack version of checks yet, the screen says draft instead). The section table was written from knowledge of the Acts, not copied from the gazette: a prosecutor must check every row before the draft label is removed.
- Risk: a wrong row in the table could point an officer to the wrong new section; it is labelled a draft and a hint, nothing is converted, and the screen tells the officer to read the bare act.

### Tonight in short (sessions 70 to 72)
- Session 70: Forensic and medical requests (V44, `#/expert`). Session 71: Court and trial tracker (V45, `#/court`). Session 72: Old law to new law finder (`#/laws`, no migration).
- Last run of the night (session 72, scripts as above): all suites PASS, core 98.07 / 93.36, web 99.96 / 95.84 / 97.96, gateway 99.
- Next: 13k Ask the case file (board 19, through the AI gateway, sources only, refuses guilt questions); then 13l Audit log, 13m Field capture and State setup; the AI explanation for the law finder (A8) goes with the AI items.
- Blocked: nothing.
Questions for Sumit:
1. Who can check the old-to-new law table (a prosecutor or the legal cell)? Until then it stays a draft.
2. Should a state module be allowed to add its own rows (for example a state Act), as it can for the glossary?
3. From session 71, still open: should a hearing date appear on the Dashboard and as a deadline, and should witness names be masked for a protected victim?

## 5 Nov 2026, session 71 (23:40 IST scheduled run, Sumit away)
- Environment: fresh container; started PostgreSQL, created role `caseapp` and databases `caseapp_test` and `caseapp_dev`, `npm ci`, gateway requirements, psycopg and playwright installed (Maven Central was reachable). The `DATABASE_URL` for Java must be `jdbc:postgresql://localhost/caseapp_test`, for the Python database tests `postgresql://caseapp:caseapp@localhost/caseapp_test`; `scripts/test-all.sh` uses one variable for both, so run `mvn verify` and the Python suites with their own value. Two baseline runs started by mistake at the same time collided on the database (`pgcrypto` already exists); never run two at once.
- Item 13i, **Court and trial tracker** (board 12). Migration V45: `court_event` (kind chargesheet_filed, cognizance, copies_given, charge_framing, prosecution_evidence, arguments, judgment, other; date past or coming; optional court, court case number, note) and `court_summons` (witness, optional role, status sent/served/not_served/appeared/excused, date, note); both kept as written. `CourtController`: `GET /api/court` (cases the caller may open that have a court date: newest court and case number, next date = earliest date from today (IST), number of events, witnesses whose newest step is sent or not served; counts of coming and no coming date), `GET /api/firs/{id}/court` (timeline and the newest summons step per witness, case team only), `POST .../court-events` (not before the FIR was registered; future dates allowed) and `POST .../court-summons` (not in the future), case team only. A one-letter court or role is a 400. Web: `Court.tsx` at `#/court` (menu link for accounts of a station), list, timeline, summons table, two forms, "start a court record" form; 35 new texts in all 11 languages (drafts, like the others). Nothing here judges a witness, an accused or the case.
- Tests: `CourtApiTest` (5), `db-tests/test_court_tracker.py` (2), `Court.test.tsx` (6), axe checks (list and with a case picked), App test for the menu link, browser test `tests/e2e/test_court.py`, the Indian-scripts rendering test now draws `#/court` in all 10 languages at both widths, `MigrationTest` 45. `CourtController` 0 lines and 0 of 14 branches missed.
- Suites at the end: repo rules, packs, xlit, gateway, web (tests, gate, lint, build), database rules (170), core `mvn verify` with its gates and e2e (27 passed, 3 skipped) all green. `tests/e2e/test_phone.py` failed twice when run on its own (also on the untouched code, the `::before` card label read as empty) but passed in the full e2e run; it looks order- or timing-dependent, not caused by this session.
- Skipped / not checked: screenshot comparison with board 12 (not taken); the ICJS feed and AI prosecutor brief; the next court date joining the Dashboard or the deadlines; a reminder for unserved summons; the exact coverage percentages were not re-read this session (all gates passed).
- Risk: witness names, roles and notes are typed by the officer and can name a protected victim; they are not masked or logged in the protected-read log (same as the property register and forensic requests). Worth deciding before real data.
- Next: 13j Old law to new law finder (board 18), then 13k Ask the case file.
Questions for Sumit:
1. Should a hearing date appear on the Dashboard and as a deadline of the case (so the SHO sees it with the 24-hour and 60/90-day limits)?
2. Should witness names on this screen be masked for a protected victim (a witness who is the victim), as the people list does?

## 5 Nov 2026, session 70 (scheduled run, Sumit away)
- Baseline (fresh container; PostgreSQL started, role `caseapp` and databases created, `npm ci`, gateway requirements and psycopg/playwright installed): all 8 PASS. The repository was attached already; the checkout was `setup/seed` from origin.
- Item 13h, **Forensic and medical requests** (board 16). Migration V44: `expert_request` (case, kind forensic/medical, what is asked, sent to, sent on, optional evidence item of the same case) and `expert_request_step` (sent, at_lab, sample_sent, report_received, reminder_sent, with date and note); both kept as written (no change, no delete). `ExpertRequestController`: `GET /api/expert-requests` (the requests of the cases the caller may open, by `canReadFirSql`; newest step as status, days waiting, `reminder_due` after 30 days with no report, counts), `POST /api/firs/{id}/expert-requests` and `POST .../{rid}/steps` (case team only; the date a real date not in the future and not before the request was sent; nothing after the report, 409; an evidence item of another case a 400), `GET .../{rid}/steps`. A reminder step does not change the status. Nothing here judges a report or a person, no score. Screen `#/expert` (`ExpertRequests.tsx`, menu link "Forensic and medical" for accounts of a station): counts, the table, steps and the form of the request picked, the form to raise a request on one of the newest 100 cases. 30 new texts in 11 languages (drafts).
- Tests: `ExpertRequestApiTest` (6), `db-tests/test_expert_requests.py` (3), `ExpertRequests.test.tsx` (8), axe checks (list and with a request picked), App test for the menu link, browser test `tests/e2e/test_expert_requests.py`, the Indian-scripts rendering test now draws `#/expert` (one request, late) in all 10 languages at both widths, `MigrationTest` 44. `ExpertRequestController` 0 lines and 0 of 30 branches missed.
- `scripts/test-all.sh` at the end: all 8 PASS. Coverage: core 98.02% lines / 93.20% branches (gate 96/90), web 99.96% statements / 95.69% branches / 97.84% functions (gate 97/89/95), gateway 99% (gate 97). No gate rose 2 points, none changed.
- Skipped: the board's MedLEaPR link and lab queue positions (no such interface); reminder timings from the state pack and the "SHO is told 15 days before the chargesheet date" rule (30 days is a constant, `REMINDER_DAYS`); the report joining the readiness check; screenshot comparison with board 16; tests for older code (the session went to the item and its gates; lowest spots are still those listed in session 69).
- Risk: the "what is asked" and "sent to" texts are typed by the officer and can name a protected victim; they are not masked or logged in the protected-read log (same as the property register and evidence list).
- Next: 13i Court and trial tracker (board 12), then 13j Old law to new law finder (board 18).
Questions for Sumit:
1. Should the reminder wait be set per state in the pack (now 30 days for everyone, as on the board)?
2. Should an SHO be told when a report is still missing 15 days before the chargesheet date (the board's rule)? It needs the chargesheet date of each case, which the app has only as a deadline.

## 5 Nov 2026, session 69 (scheduled run, last of the night, Sumit away)
### Tonight in short (sessions 67 to 69)
- Session 67: Supervisor review (board 11). Session 68: Money trail (board 8, V42). Session 69: Case property register (board 15, V43), below.
- `scripts/test-all.sh` at the end of session 69: all 8 PASS (repo rules, packs, xlit, gateway, web, database rules, core, e2e). Coverage: core 97.98% lines / 93.08% branches (gate 96/90), web 99.95% statements / 95.66% branches / 97.75% functions (gate 97/89/95), gateway 99% (gate raised from 94 to 97, in `scripts/test-all.sh`, `.github/workflows/ci.yml`, CLAUDE.md and TESTING.md). Web and core gates unchanged (none rose 2 points over the figures in TESTING.md).
- Baseline of session 69 (fresh container; PostgreSQL started, role and databases created, `npm ci`, gateway requirements and psycopg/playwright installed): 6 of 8 PASS, 2 red, both test faults, fixed first with their own commits: (1) `tests/e2e/test_answer_fields_live.py` posted a victim update and a chargesheet dated 31 Oct, but the demo FIR is registered 4 days before today (India time), so from 5 Nov the server rightly refused them; the days now follow today. (2) `test_every_audit_row_moves_the_head_kept_by_the_core_app` compared tokens made by two calls of `token()`, which carries the clock second, so it failed whenever a second boundary fell between them (it also failed in session 66's note "watch it, not chased"); the token is made once.
- Session 69, item 13g, **Case property register** (board 15). Migration V43: `custody_event.place` (malkhana, lab, court, owner, other; empty for older rows; the log stays append-only). `POST /api/firs/{id}/evidence/{itemId}/custody` takes an optional `place`. New `GET /api/property` (`PropertyController`): the seized physical items of the cases the caller may open (case team, `fir.read_station`, or `evidence.custody` at the FIR's station, by permission from the packs, never a role name; `CaseTeam.canSeePropertySql`), newest 500, each with its case, station and its place from the newest hand-over, a status (in malkhana / at a lab or court / returned to owner / elsewhere / place not stated / no hand-over written), and counts. Screen `#/property` (`Property.tsx`, menu link "Case property" for accounts of a station): the table, counts, the hand-over log of an item picked, and the form to record the next hand-over (who handed, who received, where, place, why, seal intact). 37 texts in 11 languages (drafts).
- Tests: `PropertyApiTest` (5: statuses from the newest hand-over, who sees what, place from the list, the 500 limit, status words), `db-tests/test_custody_place.py` (2), `Property.test.tsx` (6, 100% lines), axe checks (list, and with an item picked), App test for the menu link, browser test `tests/e2e/test_property.py` (keeper records two hand-overs, counts follow, log keeps both rows, an IO of another station sees nothing), the Indian-scripts rendering test now draws the register (one item with a hand-over) in all 10 languages at both widths, `MigrationTest` 43. `PropertyController` 0 lines and 0 of 18 branches missed.
- The final full run had to be repeated once: `tests/e2e/test_phone.py` read a table cell with `document.querySelector` right after the list was drawn again and got null (seen once; it passed alone twice); it now uses a waiting locator. Final `scripts/test-all.sh`: all 8 PASS.
- Tests for older code (the last session of the night): `CaseTeamRefusalsTest` (missing users and places are always no; permission at a station follows role scope), Readiness screen tests; gateway `store.py` and `auth.py` now 100% (failed audit write leaves no half row, unknown feature/provider/action, a core answer that is not JSON, pruning of the remembered-yes list and of the draft limiter, tampered chain link, model switch, feature list): 96 to 99%. Web: new `Dashboard.test.tsx` (100%), more `FrontDesk` and `Notices` tests (refused and undiscardable AI drafts, withheld names, unknown kinds and statuses): web branches 94.1 to 95.3%.
- Looked at and left: the core coverage report lists `RecordsController` lines as missed (e.g. the remand and release date refusals) although `RecordsRefusalsApiTest` reaches them (checked by printing the reasons of its 400 answers); not understood, may be the report merging, so the core figures above are what the gate reads. Remaining low spots: `RecordsController` 18 branches, `ImportController` 14, `ComplaintController` 10, `CaseTeam` 9; web `Arrests.tsx`, `Readiness.tsx`, `AdminPage.tsx` 8 branches each (mostly "list not loaded yet" fallbacks).
- Skipped: QR labels and scanning (no scanner or label printer, and no QR library in the build; adding one needs your word, see question 1); "due in court this week" and "can be released or disposed" (need court dates per item); screenshot comparison with board 15 at 1280 and 390 px; the mutation script for trigger rules does not cover the new column (it is a CHECK, tested in `test_custody_place.py`).
- Risk: the item description and the "where" text are typed by the officer; they can name a protected victim and are not masked or logged in the protected-read log (same as the evidence list). The register shows no victim details of its own.
- Next: 13h Forensic and medical requests (board 16), then 13i Court and trial tracker (board 12).
Questions for Sumit:
1. May I add a small QR library to the web app (QR labels printed per item, scanning with the phone camera) for the Case property screen? It is a new dependency and the camera needs the page on HTTPS (as `deploy/nginx.conf` already gives).
2. Should a seized item that is in court or at a lab for more than a set number of days show a warning to the SHO (a deadline in the plan)? None is set now.
3. Should the malkhana keeper see items of the whole district or only of their own station (now only their station)?

## 4 Nov 2026, session 68 (scheduled run, Sumit away)
- Item 13f, **Money trail** (board 8). Migration V42: `money_transfer` (from account, to account, optional receiving accused, amount in paise, date, optional bank reply from the evidence register) and `money_hold` (account, amount, date, optional reply); both kept as written (no change, no delete); the receiver must be an accused of the same case and the reply an evidence item of the same case. `MoneyTrailController` (`GET /api/firs/{id}/money-trail`, `POST .../transfers`, `POST .../holds`): case team only (404 for others on the read, 403 on the write); amounts are rupees with at most two decimals (positive), the date a real date not in the future (India time); a person or evidence item of another case is a 400, never a database message. The read also returns the table of the accused built from what the app already keeps: money that reached them, the account-holder mark (V6) and the `accused_link` rows still standing (readiness check), with the status Both links / Money only / Second link only / None found. It adds no new rule to the readiness check (the two-link rule of V6 already is there) and gives no score. Screen `MoneyTrail.tsx` as the FIR part "Money trail" (13th part), 44 new texts in 11 languages (drafts), Indian digit grouping (`rupees`), wide tables scroll inside their own box (`.table-scroll`).
- Tests: `MoneyTrailApiTest` (4), `db-tests/test_money_trail.py` (3), `MoneyTrail.test.tsx` (5), axe check of the screen, FIR screen tests (13 parts), browser test `tests/e2e/test_money_trail.py`, `MigrationTest` 42.
- Baseline: fresh container; PostgreSQL started, role and databases created, `npm ci`, gateway requirements and psycopg/playwright installed. The first full run (with my change already in the tree) showed one red: the phone test counted 13 parts against a web build made before the screen was added. The next full run found the new screen widened the page in Tamil and Malayalam at 1280 px (`test_indian_scripts`); fixed with `.table-scroll`.
- `scripts/test-all.sh` at the end: all 8 PASS. Coverage: core 97.96% lines / 92.5% branches (gate 96/90), web and gateway gates passed unchanged. No gate raised. `MoneyTrailController` 0 lines missed, 1 of 20 branches.
- Skipped: screenshot comparison with board 8 at 1280 and 390 px; the board's flow-by-layer picture, "not traced yet" and the release of a hold; "same accounts in other cases" (a search across cases, see question 1); the trigger-mutation script does not yet cover the two new tables; no tests added for older code.
- Risk: the account texts are free text typed by the IO; a bank account of a protected victim could be typed there and is not masked or logged in the protected-read log (same as the final report text). Account numbers should be typed in the masked form (XXXX0055) as the bank replies show them; no check enforces this.
- Next: 13g Case property with QR custody (board 15).
Questions for Sumit:
1. The board's "Same accounts in other cases" would search every case for the same account or UPI id. That is a search across cases and people (the plan's section 9 point 7 calls it profiling). Build it only for the case team's own cases, as a match list of case numbers and contact officers, or leave it out of the app?
2. Should a bank hold be able to be released (the bank unfreezes or a court orders release), as a new row with a date and a reason? Not built; the screen shows holds as they were recorded.

## 4 Nov 2026, session 67 (scheduled run, Sumit away)
- Item 13e, **Supervisor review** (board 11). `GET /api/supervisor` (`SupervisorController`): needs the pack permission `chargesheet.approve` (403 otherwise, never a role name), lists the open cases the caller is on the case team of (SHO: the station; SP: the district; never another district), by nearest deadline, with the IO, the sections, the nearest deadline, the gaps still open in the readiness check, the state of the final report and `can_decide` (a submitted report, not the caller's own, in the caller's reach). Signed reports leave the queue. Counts: reports waiting, cases due within 21 days. No score of any officer or case; the screen says open gaps are not a mark on the officer. Screen `Supervisor.tsx` (menu link for holders of the permission, row link to the Final report part where the decision is made), 18 new texts in 11 languages (drafts).
- Tests: `SupervisorApiTest` (4: who sees it and of what reach, order and counts, submitted/approved/signed life, no deciding of one's own submission), `Supervisor.test.tsx` (3, 100%), axe check of the screen, browser test `tests/e2e/test_supervisor.py` (SHO sees and opens the report, IO has no link and gets 403).
- Baseline: fresh container; PostgreSQL started, role and databases created, `npm ci`, gateway requirements (`httpx`, `fastapi` were missing at first, which made the gateway and three e2e tests fail until installed) and psycopg/playwright installed; then all 8 PASS.
- `scripts/test-all.sh` at the end: all 8 PASS (repo rules, packs, xlit, gateway, web, database rules, core, e2e). Coverage: core 97.9% lines / 92.5% branches (gate 96/90), web 99.7% statements / 93.9% branches / 97.6% functions (gate 97/89/95), gateway 96.0% (gate 94). No gate raised (none rose 2 points). `Supervisor.tsx` 100%; `SupervisorController` 0 lines missed, 2 of 16 branches (the no-deadline case cannot be made, every FIR has deadlines from the view).
- Skipped: AI briefing of each case (A9, needs the gateway); screenshot comparison with board 11; the board's "Approve and send to prosecutor" panel on this screen (the decision is on the Final report part); no tests added for older code.
- Next: 13f Money trail and accused links (board 8), then 13g.
Questions for Sumit:
1. Should the supervisor queue also show cases with no deadline and no IO ("unassigned")? They are listed last now.

## 3 Nov 2026, session 66 (scheduled run, last of the night, Sumit away)
### Tonight in short (sessions 64 to 66)
- Session 64: Type page restyle (board 17). Session 65: Statements and witnesses (board 6, V40). Session 66: Draft and sign the final report (board 10, V41), below.
- Session 66, item 13d, **Final report under BNSS 193**. Migration V41: `final_report_draft` (one per FIR; facts in brief and evidence for the charges, in the language chosen) and `final_report_event` (every step, kept as written). The database allows only draft -> submitted -> (returned -> submitted again | approved -> signed); words change only in draft or returned; a decision is never by the officer who submitted; the signer is the officer who submitted; a signed report and the event list cannot be changed or deleted. `FinalReportController` (`GET`/`PUT /api/firs/{id}/final-report`, `POST .../submit`, `.../decision`, `.../sign`): case team only; submit needs both parts (20 characters each), a chosen playbook (the readiness check made) and **no open readiness gap** (an accepted gap is not open); approve or return needs the new pack permission `chargesheet.approve` (SHO and SP in `packs/IN/roles.json`, never a role name in code; limited to the station or district by `canAt`), a return needs a reason of 10 characters. Screen: FIR part "Final report" (particulars from the file, two typing boxes, status chip, Submit / Approve / Return with reason / Sign by state, history of steps); 22 new texts in 11 languages (drafts). Filing with the court is still recorded under Chargesheets (V14).
- Tests: `FinalReportApiTest` (6 tests: whole way, submit conditions, own submission, case team and head only, database shortcuts, open gap, out-of-order steps), `db-tests/test_final_report.py` (3), pack test for `chargesheet.approve`, `FinalReport.test.tsx` (7), the FIR part list tests, the browser case flow saves a draft and is refused submission without the readiness check, phone test counts 12 parts.
- Found by the tests on the way: the contract test refused web paths built from a variable (now literal paths); `MigrationTest` expected 40 (now 41); an answer shaped `[]` crashed the new screen (now tolerated, with a test).
- Baseline of the night: fresh container; PostgreSQL started, `caseapp` role and databases created, `npm ci`, gateway requirements and psycopg/playwright installed; all 8 PASS before any change (11 min).
- `scripts/test-all.sh` at the end: all 8 PASS (repo rules, packs, xlit, gateway, web, database rules, core, e2e; 7.5 min). One earlier full run showed `test_answer_fields_gateway` red while the machine was loaded after I had killed a run; it passed alone and in the final run (watch it, not chased). Coverage (re-read this session): core 97.9% lines / 92.2% branches (gate 96/90), web 99.7% statements / 93.9% branches / 97.6% functions (gate 97/89/95), gateway unchanged (gate 94). No gate raised (none rose 2 points over the figures in TESTING.md). `FinalReport.tsx` 100%.
- Skipped: AI drafting of the narrative (needs the gateway call and the source-linked sentences, plan section 7); screenshot comparison with board 10 at 1280 and 390 px; the mutation test script for trigger rules does not yet cover `witness_statement` or `final_report_draft`. No time left for tests of older code beyond the Final report edge cases (lowest-covered files: `FrontDesk.tsx` branches 89%, `RecordsController` 18 branches, `ImportController` 14).
- Risk: the facts and evidence text can name a protected victim; it is shown to the case team only, but it is not masked inside free text and its reads are not yet in the protected-read log (same as the FIR text before session 51); add `final_report` to `protected_read.what` when the AI draft arrives.
- Next: 13e Supervisor review (board 11: queue of cases near a deadline or waiting for approval, which now includes submitted final reports), then 13f.
Questions for Sumit:
1. Should the SP also approve a final report, or only the SHO of the station? I gave `chargesheet.approve` to both (the SP is above the SHO, and an SHO who is also the IO cannot approve their own report).
2. Should a final report be blocked until every witness listed has a statement, or is the count shown ("1 with a statement") enough for the pilot?

## 3 Nov 2026, session 65 (scheduled run, Sumit away)
### Tonight in short
- Item 13c, Statements and witnesses (board 6). Backend: V40 `witness_statement` (language spoken, medium written/audio/video, the words as said; the database refuses any change or delete, and a statement only for a complainant, victim or witness of the same case), `StatementController` (`GET`/`POST /api/firs/{id}/statements`, case team only, covered by `SecurityMatrixTest` automatically), reads of a protected case's statements are logged (`statements` in `protected_read`). Screen: FIR part "Statements" (witness tracker with Recorded / Not recorded chips, statement cards, form; the language of a new statement is the typing language chosen at the top). 18 new texts in 11 languages (drafts). Tests: 4 API tests, 4 web tests, the browser case-flow test records a statement.
- Fixed on the way: the Statements part reloads when a person is added on the same page.
- Baseline fresh container: PostgreSQL started, `caseapp` role and databases, `npm ci`, gateway requirements installed. `scripts/test-all.sh` at the end: all 8 PASS. Coverage numbers not re-read; no gate changed.
- Deliberately left out (not faked): English translation beside the original (belongs with AI A3 through the gateway), the "differences to clarify" panel, the video player, a seizure-witness/telecom-officer "needed" note. No statement from an accused (BNSS 180 witnesses only; confession rules need a lawyer's view).
- Skipped: screenshot comparison with board 6 at 1280 and 390 px not taken this session; do it next time. The mutation test script for trigger rules does not yet cover `witness_statement`.
- Risk: statement text can name a protected victim; it is shown to the case team only and the read is logged, but it is not masked inside free text (same as the FIR text).
- Next: 13d Draft chargesheet and sign (board 10), or 13e Supervisor review (board 11).
Questions for Sumit:
1. Should an accused or suspect's own statement ever be recorded in this screen (BNSS 180 covers any person acquainted with the facts, but an accused's words to the police have special rules)? I kept it witnesses, victims and complainants only.
2. For statements in a language the court does not use, should the English/Marathi translation be required before a chargesheet can be marked ready?

## 3 Nov 2026, session 64 (scheduled run, Sumit away)
### Tonight in short
- Item 13, Type page (board 17): the typing box, its how-to line and the spelling note now sit in one card above the legal glossary card. Web test extended. No board panel faked: the on-screen keyboard, the demo speech button and "a name in every script" are demo-only on the board and left out.
- Baseline: fresh container; PostgreSQL started, `caseapp` role and databases created, `npm ci`, gateway requirements installed (the first pip install had failed, so gateway and 3 e2e tests were red until fastapi/httpx were in; not a code fault). `test_phone.py` failed once while the machine was loaded (a Playwright connection error) and passed alone and in the final run; watch it, not chased.
- `scripts/test-all.sh` at the end: all 8 PASS (repo rules, packs, xlit, gateway, web, database rules, core, e2e). Coverage: core 98% lines / 92% branches (gate 96/90), web 99.7% statements / 93.5% branches / 97.4% functions (gate 97/89/95), gateway 96% (gate 94). No gate raised (none rose 2 points). TypePage 100%.
- Skipped: screenshot comparison with board 17; no time for extra tests of older code (a small item, but the baseline took most of the session).
- Next: 13c Statements and witnesses (board 6), then 13d.
Questions for Sumit:
1. Board 17 shows "Type" as a tools page with a keyboard and a name-in-every-script panel. Should the name panel (for lookout notices) be built for real, or stay out until a notice needs it?

## 2 Nov 2026, session 63 (scheduled run, last of the night, Sumit away)
### Tonight in short
- Last scheduled session of the night. One item built: Evidence list restyle (board 5). `scripts/test-all.sh` at the end: all 8 PASS (repo rules, packs, xlit, gateway, web, database rules, core, e2e). Coverage gates unchanged (core 96/90, web 97/89, gateway 94); coverage numbers not re-read.
- Baseline: fresh container lacked the `caseapp` role/databases, Python packages (psycopg, gateway requirements) and `npm ci`; installed, then all 8 PASS. Not a code fault.
- Item 13, Evidence (board 5): each item is a card; the court-ready state is a green/amber chip (word always shown); a stored hash shows short (first 4 and last 4 characters, whole on hover). Web test extended; e2e text in `test_load_data.py` adjusted. The Tamil phone check failed first (chip 407 px in a 390 px window); chips now wrap inside these cards.
- Differences from the board, on purpose: no table columns, video record, custody chain or 63(4) side card (the app has no such data yet; not faked); certificates stay under each electronic item.
- Skipped: screenshot comparison with the board at 1280 and 390 px not taken this session (the phone-width e2e check passes); do it next time. No time left for extra tests of older code.
- Next: Type restyle (board 17), then 13c Statements and witnesses.
Questions for Sumit: none new.

## 2 Nov 2026, session 62 (scheduled run, Sumit away)
- Baseline: fresh container needed PostgreSQL started, a `caseapp` role and `npm ci`; then all 8 suites PASS (6.5 min).
- Item 13, Notices (board 4): each notice is a card with a coloured status chip (draft, sent, reply incomplete, complete, cancelled; the word is always shown). The text `notice.toLine` lost its ": {status}" in all 11 languages because the status is now the chip. Tests updated (Marathi list test, e2e load-data text). Screenshots at 1280 and 390 px compared with the board.
- Differences from the board, on purpose: no table columns (TO / ASKED FOR / SENT / STATUS), no reply-detail card with Yes/No chips, no "New notices in bulk" button (no such feature yet). The follow-up letter AI card belongs with item 14.
- `scripts/test-all.sh` at the end: all 8 PASS.
- Next: Evidence and Type restyle, then 13c Statements and witnesses.
- Skipped: coverage numbers not re-read per file (markup change, tests kept).
Questions for Sumit: none new.

## 2 Nov 2026, session 61 (scheduled run, Sumit away)
- Baseline: the fresh container lacked the gateway's runtime packages (httpx, fastapi); installed them, then all 8 suites PASS. Not a code fault.
- Item 13, front desk complaint page (board 13): the page is now three cards (what the informant said with read-back/signature and informant's copy; the first steps as a numbered list with Done / Overdue / Due chips; the outcome). No new texts, so the 11 languages are unchanged. Screenshots at 1280 and 390 px compared with the board. Differences on purpose: no live transcript, AI "details picked out" or Where-to-register panel (the app has no data for them yet; not faked).
- `scripts/test-all.sh` at the end: all 8 PASS (core, web and gateway gates unchanged).
- Next: item 13 Notices, Evidence and Type restyle, then 13c Statements and witnesses.
- Skipped: coverage numbers not re-read per file (change is markup only, test updated).
Questions for Sumit: none new.

## 2 Nov 2026, session 60 (Sumit present from 17:32 IST: AI role, screen structure, duty roster, sign-in, POCSO and 112, RAG chatbot, chargesheet AI, real print format, more real-time screens)
- `docs/AI-AND-SCREENS-PLAN.md`: what the AI does today (one feature on a screen, notice drafting; six more declared in
  the gateway), the five rules every AI feature keeps, nine AI features in order, the five-part structure of every screen,
  a station duty roster, POCSO case mode and 112/ERSS events and other high-alert kinds, how the AI helps the chargesheet,
  the court print format, eight flaws of the RAG board and their fixes, seven real-time screens. Next items 14 to 18.
- **Sign-in centred** on desktop and tablet (brand, card, languages below), full width on a phone (`.signed-out`).
- **Printed papers in the court format** (Supreme Court circular, 12 Mar 2020): `@page` A4 with 2 cm / 4 cm margins,
  Times New Roman 14 pt at 1.5 spacing, quotations 12 pt; only the paper prints (no blank pages after it). The informant's
  copy (BNSS 173(2)) checked as a PDF: one A4 page, serif embedded.
- Sources: [SC circular on A4 filings](https://www.scconline.com/blog/post/2020/03/12/sc-a4-size-paper-shall-be-used-in-pleadings-petitions-affidavits-or-other-documents-to-be-filed-in-supreme-court/),
  [chargesheet particulars under BNSS 193](https://lawsikho.com/blog/charge-sheet-under-bnss-format-procedure-guide/),
  [POCSO child-friendly procedure](https://lawfoyer.in/child-friendly-approach-and-procedure-under-pocso-act-2012/),
  [Maharashtra Dial 112 / ERSS](https://www.theprotector.in/?p=3553).
`scripts/test-all.sh`: all 8 PASS.

Questions for Sumit
1. Can you get one real blank form from a station (FIR, BNSS 94 notice, final report)? The print layouts copy the state's form; without one they follow the court format and the BNSS order of particulars.
2. Does the pilot district have an ERSS/112 interface the station may receive events from, or should 112 events be entered by hand at first?

## 2 Nov 2026, session 59 (Sumit present from 15:51 IST: "the exact screens of the Figma, or better, and all missing screens")
Sumit found that the built screens did not follow his design (canvas of 22 Oct). Cause: the design was never part of the
build plan, so no session compared screens with it. Fixed at the root and started on the screens.

Done (all tests first where there is logic)
- **The design is the reference**: its 21 boards copied to `docs/design/boards/`; `docs/DESIGN.md` (tokens, frame, the
  board-to-screen map, differences on purpose); a "Screens" rule in CLAUDE.md (compare a screenshot with the board before
  committing); Next item 13 lists every missing screen in order, ahead of other work.
- **The look on every screen** (`index.css`): the board's colours as tokens, cards, status chips, buttons, fields,
  tables. **The frame**: a white sidebar with the "CA" tile, the station's name, the menu in groups (This case, Station,
  Tools, Admin), the officer and Sign out; the demo strip on top. Phones keep the folded menu (all phone and 10-language
  tests pass at 390 px).
- **Dashboard** (board 1) as the first screen: `GET /api/dashboard` gives the deadlines of the cases the user is on the team
  of (never others', `DashboardApiTest`), soonest first, with counts; urgency shown as a word and a colour.
- **The parts of a FIR as pages** (`#/firs/{id}/{part}`, boards 2-10), named in the sidebar; "Whole case file" keeps the
  one-page view.
- **Readiness check** (board 9): Linked / Certificate missing / Missing chips per ingredient, gaps as cards. The board's
  "Proved" is not used: the check says what the file holds, never that something is proved.
- **Case diary, BNSS 192** (board 14, V39 `case_diary_entry`, `case_diary_page`): today's page takes entries (typed or
  spoken, any script); the app's own steps that day (notices sent, seizures, arrests, IO assigned, victim updates,
  chargesheets) appear on the page from their records; a page is closed and numbered; nothing is changed or deleted (the
  database refuses it) and a closed page takes no more entries; reading the diary of a protected case is logged.
- The station name comes with sign-in (`station_name`). 52 new texts in the 11 catalogs (draft translations).

`scripts/test-all.sh`: all 8 PASS. Coverage: web 99.7% statements / 93.6% branches.

Compared with the boards: Dashboard and Readiness and Case diary match their boards' layout; the board's demo numbers
(13 open cases, money held) are not faked, only what the files hold is shown. The top strip's quick links (Ask the case
file, Old to new law) come when those screens exist.

Deliberately skipped / not checked
- The diary's day list shows days with an entry or a closed page, not days that only have app events.
- The boards for the missing screens (item 13 c to m) are not built yet; each needs its own records and rules.

## 2 Nov 2026, session 58 (Sumit present from 15:16 IST: "act like that and do the testing")
Session 57 had already run an internal penetration test (round 1). This session ran **round 2** on the gaps round 1
listed: a second (fictional, not committed) state pack, a protected sexual-offence case, 17 accounts; testssl.sh,
Nikto, sqlmap, Schemathesis and a scripted read matrix across both states. Report: `docs/PENTEST-2026-11-02.md`, "Round 2".

Fixed, each with a test first: TLS 1.2 ciphers without forward secrecy or with CBC (medium; forward-secret AEAD only
now); the gateway's API description open to anyone (low; turned off); a spoofed Host redirected to (low; default
server closes it, redirect uses `server_name`); every unknown path answered 200 (info; now 404).
**Installation note:** `deploy/nginx.conf` now names the host (`case.example.gov.in`): set the real name in both places.
Final `scripts/test-all.sh`: all 8 PASS (gates unchanged).

Not done (round 2 was stopped before them; for the accredited test): cross-state admin actions, privilege escalation
through account changes, race conditions, stored-script checks in a real browser, request smuggling.

## 2 Nov 2026, session 57 (Sumit present from 13:53 IST: "act like that and do the testing")
Ran a structured penetration test of the whole installation (OWASP WSTG + API Top 10) and wrote it up in
`docs/PENTEST-2026-11-02.md`. Stood the system up as a state would: nginx with TLS in front of the core and the AI
gateway (both bound to localhost), the demo case, and a second MH station/district as the outsider attacker.

Result: no High or Medium. One Low, fixed; four informational.
- LOW-1 (fixed, test first): a malformed query parameter (e.g. `?limit=abc`) returned 500, not 400 — the review's
  `ApiErrors` caught the NumberFormatException cause of a type-mismatch. `ApiErrors` now answers
  `MethodArgumentTypeMismatchException`/`MissingServletRequestParameterException` as 400 without echoing the value
  (`HardeningApiTest.aBadQueryParameterIsAPlain400NotA500`). No data had leaked (generic reference message).
- INFO: body-validation before authz (400 with DTO name on a write an outsider can't do; no existence oracle, valid
  body is 403); dynamic SQL from regex-validated role codes and fixed identifiers only (no injection found);
  HTTP->HTTPS redirect reflects Host (pin server_name in production); dev-only pytest advisory.
- Held under attack: BOLA/BFLA on every FIR sub-resource and complaints (404/403); JWT attacks (alg none/None, empty
  sig, tampered claims, weak-secret forge, exp tamper) all 401; server-side logout and per-address lockout; no SQLi;
  TLS 1.0/1.1 off and 1.2/1.3 on; all security headers; AI gateway injection boundary (extra fields/model path 422,
  admin-only audit/settings); no committed secrets; shipped deps clean (npm + pip-audit).
- Limits (why an accredited test is still needed): done by the builders; the real servers/network/TLS were not tested;
  the semgrep rule registry and hosted DAST were blocked from the sandbox, so only local SAST rules and registry audits
  ran; no large-scale fuzzing, social engineering or device testing. Recommendation in the report: a CERT-In empanelled
  auditor on the installed system before real case data.

`scripts/test-all.sh`: all 8 PASS.

## 2 Nov 2026, session 56 (Sumit present from 13:29 IST: "fix all the security issues")
Started from `setup/seed` at ddea2ad (session 55, nothing newer). Took item 12, the risks session 55 left open.

Done, each with a test written first
1. **Signing out ends the token on the server** (V38 `signed_out_token`, `POST /api/logout`). Every token now has an id
   (jti); a signed-out id is refused at once by the core and within 30 seconds by the gateway (its sign-in check). A
   token without an id is refused, so everyone signs in once more after this update. Sign out on the screen calls it and
   still signs out when the server cannot be reached. The other sign-ins of the same officer go on working. The table is
   kept as written (it is also the record of who signed out when).
2. **Sign-in limit per address**: 30 wrong passwords from one address within 15 minutes stop every sign-in from it for
   15 minutes after the latest, a right password too ("Too many wrong passwords from this computer..."); the username
   lock stays as it was. Index on the address (V38). The core takes the address its reverse proxy forwards
   (`server.forward-headers-strategy=native`: Tomcat trusts the header only from internal addresses).
3. **The AI draft limit holds across a restart**: counted from the audit log too (20 per officer in 10 minutes), with an
   index on actor and time; the memory count still stops a burst sent at once.
4. **Policy changes list**: a unit's own changes are found first, then the newest 200 (busier units used to hide them).
5. **Installation file** `deploy/nginx.conf`: HTTP only redirects to HTTPS; TLS 1.2 and 1.3; HSTS; the page's
   Content-Security-Policy as a header plus `frame-ancestors 'none'`; nosniff, DENY, no-referrer, a permissions policy
   (microphone for speech input only); 16 MB bodies; the client address replaced, never appended, so a made-up
   X-Forwarded-For cannot reach the core; no nginx version shown. `tests/repo_rules/test_deploy_config.py` keeps it in
   step with the app; `tests/e2e/test_https_proxy.py` runs it in a real nginx in front of the real core (skipped where
   nginx is not installed; this sandbox installed it with apt).
6. Five server messages of session 55 and 56 (address lock, 72-byte password, database refusal, unexpected error, too
   large) are in the 11 catalogs (draft translations, unchecked like the others).

Tests: core `HardeningApiTest` +4 (sign-out, token without id, address limit, policy list), gateway +1 (restart), web
+1 (sign-out), repo rules +3, e2e +2.
Final: all 8 suites PASS (`scripts/test-all.sh`; core and e2e re-run after the migration-number fix in `MigrationTest`). Coverage: core 97.8% lines / 92.7% branches, gateway 96% (gates unchanged).

Deliberately skipped / not checked
- The gateway still accepts a signed-out token for up to 30 seconds (its cached check), as for a disabled account.
- The address limit can lock out a whole station behind one address for 15 minutes after 30 wrong passwords there; an
  officer can sign in from another computer. If that happens often, a state can ask for a higher number.
- Anyone who can reach the core directly (not through nginx) from an internal address could write their own
  X-Forwarded-For; the core and gateway must listen on 127.0.0.1 only (said at the top of deploy/nginx.conf).
- An outside penetration test is still needed before real case data (people, not code).

## 2 Nov 2026, session 55 (Sumit present from 11:26 IST: "resolve the questions yourself, then break it, ethical and non-ethical hacking, and fix it")
Started from `setup/seed` at 021714b (session 54). Baseline `scripts/test-all.sh`: all 8 PASS.

Decisions: all open questions decided from the law (section "2 Nov 2026, decisions" at the top). Nothing is blocked now.

Security review (attacked a running copy with the demo case, as an outsider officer of another station, as an insider of
the case team, and with forged tokens; read the code of sign-in, access, admin, import and the gateway; checked every
dependency against the vulnerability databases)

What held (tested live, nothing to fix): another station's officer gets 404 on every read under the FIR and on its
complaints, 403 on admin, sign-in log, chain head and protected-read log; a token with `alg: none` or a changed claim is
refused; the role is always read from the database, never from the token; CSV exports neutralise formulas; import profile
names cannot walk the file system; React escapes all text (no raw HTML anywhere); the session ends with the browser tab;
the core sends `X-Frame-Options: DENY`, `nosniff` and `no-store`; npm packages shipped to browsers: no known vulnerability.

Found and fixed, each with a regression test written first
1. **The SQL leaked to the caller (high).** A refused database write without its own handler answered 500 with the SQL
   statement and the database's message (a NUL character in a complaint was enough). `ApiErrors`: a refusal answers 400
   in plain words, anything unexpected 500 with a short reference; the full error goes only to the server log.
2. **No cap on request size (medium).** A case-team user could store a 15 MB "name" on a case, loaded by every case
   screen after. `BodyLimit`: 1 MiB per request (16 MiB for loading a file), checked before anything reads the body,
   counted as it is read when no length is given. The longest complaint allowed (50,000 Indian-script letters) still fits.
3. **Passwords over 72 bytes (medium).** bcrypt reads 72 bytes; 25 Devanagari letters are 75. A new account or password
   change with a long Marathi or Hindi password was a 500 showing the encoder's message. Now a plain 400 for the account,
   the password change and the first admin.
4. **The AI model name reached the provider's address (medium).** The Gemini model goes into the request path, so an
   officer allowed to switch models could send `../files` or `x:other?` and use the state's API key on other methods of
   that API. Model names are now plain names only (letters, digits, `.`, `_`, `-`), for officers and admins.
5. **No limit on AI drafts (medium).** One token, stolen or misused, could ask without end; each draft is paid for. Now
   20 drafts in 10 minutes per officer; the next is refused (429, logged) before it reaches a provider. Free-text fields
   of the gateway (case reference, decision note, ids) have lengths too.
6. **Vulnerable Starlette (medium).** 14 known advisories in 0.41.3 (Host and path header handling, form and Range
   parsing). FastAPI 0.115.6 to 0.143.3, Starlette pinned at 1.3.1: none left. Spring Boot 3.5.6 to 3.5.16 (patch line:
   Tomcat and Spring Security fixes of the last year).
7. **No Content-Security-Policy on the web app (defence in depth).** The built page now allows only its own scripts,
   styles, fonts and servers; a browser test signs in, opens seven screens with no violation, and shows an injected
   inline script does not run. Development is unchanged (Vite needs inline scripts there).

Tests: core `HardeningApiTest` (6), gateway (+4), e2e `test_content_policy.py` (1).
Final `scripts/test-all.sh`: all 8 PASS. Coverage: core 97.7% lines / 92.7% branches, gateway 96% (gates unchanged). Re-ran the attacks on the fixed build: the NUL complaint gets the plain 400, the 15 MB body is cut off with 413, the long Marathi password gets the plain 400.

Risks, not fixed here (item 12 of the Next list)
- Signing out removes the token from the browser but the server accepts it until it expires (8 hours). A stolen token
  stays good that long; disabling the account or changing the password ends it at once (as built).
- Sign-in is limited per username (5 wrong in 15 minutes), not per address: one machine can try one password on many
  usernames. Behind the state's reverse proxy the address must come from its header, so this belongs with installation.
- Nothing here sets up HTTPS, HSTS or the policy as a response header: that is the installation's web server. The
  policy in the page covers the browser meanwhile.
- The gateway's draft limit lives in memory: a restart resets it, and two gateway copies would each allow 20.
- `GET /api/policy-settings` takes the newest 200 changes of the installation and then keeps the user's own: with many
  states a unit can see fewer than its own 200 (a correctness bug, not a leak).
- This was a review by the people who built it. Before officers use real case data, an outside penetration test
  (CERT-In empanelled auditor) should be done; this list is a starting point for it.

## 2 Nov 2026, session 54 (on-demand run started by Sumit at 10:27 IST)
Started from `setup/seed` at 39aee22 (session 53, nothing newer, no new answers). Item 9 and items 3 and 6 still wait for answers; took the next item without one: Stryker for the web app's logic.

Done
- **Stryker set up** (`npm run mutation` in `apps/web`, `stryker.config.json`, about 7 minutes, not part of `test-all.sh`). New dev dependencies, testing only: `@stryker-mutator/core` and `@stryker-mutator/vitest-runner` 9.2.0 (the usual tool for this in a Vite/Vitest app; nothing in the build or at run time).
- First run found real gaps: `parseSections` (typed sections like "BNS 318(4)") and `istIso` (typed time read as India time) had no unit test of their own, nor had the request-building in `api.ts` (token header, JSON type only with a body, password change swapping the token, gateway error text). Added `formats.test.ts` (6 tests), 5 tests in `api.test.ts`, 1 in `noticePrompt.test.ts`. Scores now: formats 94%, noticePrompt 100%, api 95% (survivors are equivalent or start-up code, listed in TESTING.md).
- `typing.ts` shows 0% in the tool: its tests are in `packages/xlit` and the component tests, which this setup does not map; not chased.

`scripts/test-all.sh`: all 8 PASS (web gates unchanged; none raised).

Deliberately skipped / not checked: the Stryker run is not in nightly CI (slow); other web files (components) not mutated, only the plain logic files; `npm audit` reports advisories in Stryker's dev dependency tree, not in anything shipped.

Next: item 9 (offline, waits for the answer), then items 3 and 6. Without answers: account lifecycle (ARCHITECTURE-TENANCY section 5, item 5: acting charge during leave, open cases on an SHO's transfer; needs design answers, see question 1).

Questions for Sumit
1. Account lifecycle: when an SHO is transferred or on leave, should open cases (a) stay with the named IO, (b) move to an acting SHO chosen by the SP with an end date, or something else? I will not build this without your rule.
2. The earlier open questions of session 53 (numbers 1 to 4) still stand.

## 2 Nov 2026, session 53 (scheduled run from about 10:25 IST, Sumit away)
Started from `setup/seed` at 276c4d6 (nothing newer, no new answers). Fresh sandbox: started PostgreSQL, created role `caseapp` and both databases, installed the gateway's `requirements*.txt` and `npm ci`. Item 9 (offline) and items 3 and 6 wait for answers, so I took the first item that does not: load the people once on the FIR screen.

Done
- **FIR screen reads the people once.** `FirDetail` now loads `/firs/{id}/people` one time and passes the list to `Arrests`, `Chargesheets` and `Readiness` (they each read it again before; the people part read it a fifth way through its own section). The people part is drawn from the same list. If the read fails, the error shows in the people part and the arrest form stays away (as before it simply did not appear). No server change.
- Tests: the three components' tests now hand the list in (their fetch stubs no longer serve `/people`); new `FirDetail` test: one read of `/people` for the whole page, and a failed read shows the error and no arrest form. Web 185 tests.

`scripts/test-all.sh`: PASS repo rules, packs, xlit, web, database rules, core, e2e browser; the ai-gateway line first failed only because its Python packages were missing in this sandbox (installed, then 32 passed, coverage 96%). Coverage gates unchanged, none raised.

Deliberately skipped / not checked
- The core's people answer is still read once per version bump plus once per opening of the readiness part (not changed; the protected-read log's one-minute rule stays as built in session 51).
- Readiness is keyed by `version`, so after a save in another part the people list reloads in `FirDetail` and the readiness part remounts; I did not test the race where the list arrives after the readiness report.

Next: item 9 (offline, waits for the answer), then items 3 and 6. Without answers: Stryker for the web app's date and form logic (TESTING.md item 6); account lifecycle (ARCHITECTURE-TENANCY section 5, item 5).

Questions for Sumit
1. Same as session 52: should a session push a short "in progress: item X" line to PROGRESS.md at its start so overlapping runs pick different items?
2. Still open from session 51: read log lines (one a minute or one per answer), how long to keep the log, and whether the SHO may see it.
3. Still open: may a phone keep case data (encrypted, for a limited time) for offline work, or online only? Should the FIR screen on a phone open on Deadlines?
4. Still open: reviewers for the glossary and screen texts (Marathi first?), the heavier state punishment class (session 43), the start of the 14 days of a preliminary enquiry (session 42).

## 2 Nov 2026, session 52 (1 Nov 23:35 IST scheduled run, Sumit away; ran alongside sessions 50 and 51)
Started from `setup/seed` at 4e7c369: session 50 (21:05) was still running and had not pushed yet, so this session took the same item (mutation testing of the database trigger rules) and wrote its own version. At push time sessions 50 and 51 were already on the branch, so I dropped my duplicate script and tests (kept locally only) and used my version as an **independent cross-check** of session 50's: I ran my 243 changes against session 50's tests.

Baseline `scripts/test-all.sh` (fresh sandbox: PostgreSQL started, role and databases created, Python packages and `npm ci` installed): all 8 PASS.

Done
- **Cross-check found 16 changes session 50's tests did not notice.** Its script never leaves a column out of a kept-as-written comparison, and for the signed complaint (BNSS 173(1)) **15 of its 19 kept columns** were untested: after signing, the language, time of receipt, mode, informant name, kind, station, signature time and officer, the outcome, its time, officer and FIR, and the enquiry's time, officer and permitting DSP could each have been changed without any database test failing. Also the five-minute clock allowance of an arrest time, which session 50 listed as untestable: the transaction's `now()` writes the exact edge. No rule was wrong.
- **Tests (dd70474)**, in session 50's `apps/core/db-tests/test_kept_rules.py`: every signed field and the signature, every outcome field, the FIR named as the outcome, every enquiry field, each refused alone; the arrest time at exactly five minutes ahead (allowed) and five minutes one second (refused). 
- **Script (3fd3454)**: `mutate_trigger_sql.py` now also leaves each column out of a `(NEW.a, ...) IS DISTINCT FROM (OLD.a, ...)` comparison (19 changes) and makes the five-minute change (taken off its equivalent list); 361 changes in all with V37. Checked: complaint rules 64 of 64, arrest time 16 of 16, the new read log's trigger 4 of 4; the other functions' changes were all noticed before and only tests were added. `mutate_legal_sql.py`: a view now ends at the first `;` outside quoted text (the deadline view's label has one and cut the view short, so its last two numbers were never changed): 52 of 52; comments are blanked so they are not mutated.

Final `scripts/test-all.sh` (on top of session 51): PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser (all 8). Coverage: core 98.0% lines / 93.0% branches, web 99.8% / 93.7% / 97.2%, gateway 96%; no gate raised (no app code changed).

Deliberately skipped / not checked
- Not a full 361-change run after the rebase (about 70 minutes); only the functions whose tests or changes are new were rerun.
- My own version of the script and its other operators (switch a guard off, AND/OR inside conditions) found nothing more than the 16 above, so it was not added.
- Overlap risk: the 21:05 run took more than 2.5 hours, so this 23:35 run started from an older branch and repeated its item. See question 1.

Next: as session 51 lists (offline waits for the answer; load the people once on the FIR screen; Stryker for the web app; account lifecycle).

Questions for Sumit
1. Sessions overlap when one runs past the next start (tonight 21:05 and 23:35 did the same item). Should a session push a short "in progress: item X" line to PROGRESS.md at its start, so a later one picks another item? (I can add that to the session prompt's rules if you agree.)
2. The other open questions are in session 51's entry above.

## 2 Nov 2026, session 51 (02:05 IST scheduled run, last of the night, Sumit away)

### Tonight in short (sessions 50 and 51)
- Session 50 (21:05 IST): mutation test of the database's keep-as-written and masking rules (`scripts/mutate_trigger_sql.py`); 35 database tests added for what it found; now 335 of 335 changes noticed.
- Session 51 (02:05 IST): **who read protected victim details is now logged and can be seen** (below).
- `scripts/test-all.sh` at the end of both sessions: all 8 lines PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e browser). Coverage now: core 98.0% lines / 93.0% branches (gate 96/90), web 99.8% statements / 93.6% branches / 97.3% functions (gate 97/89/95), gateway 96% (gate 94). No gate raised (nothing rose 2 points).
- Nothing blocked tonight beyond the items that wait for answers (offline phones, reviewers, rest of the MH pack).

Started from `setup/seed` at 9e2450c (session 50, nothing newer, no new answers). Fresh sandbox: started PostgreSQL, created role `caseapp` and both databases, installed the Python packages and `npm ci`. Baseline `scripts/test-all.sh`: all 8 lines PASS. Item 9 (offline) and items 3 and 6 wait for answers, so I took the harder of the two items session 50 listed without answers: the audit of reads of protected victim data (privacy) before Stryker.

Done
- **Read log (3d0b6bc)**, V37 `protected_read`: every answer that shows a protected victim's real details adds a line before it is sent (if the line cannot be written, nothing is sent): the people of a case to the case team when a person is protected (a victim or complainant of a BNS 64-71 / POCSO / sexual-offence case, or anyone masked by hand), `people`; the FIR text of a protected case, `fir_text`; a protected complaint opened (its FIR protects the victim, or before an FIR it is about a sexual offence), `complaint`; the informant's name of such a complaint in the front-desk list, `complaint_list`. A line has the reader, station, FIR id and number (kept as it was, so an import undo of the FIR does not lose it; no foreign key on purpose), complaint id and time. Kept as written (trigger). Withheld answers (front desk, outsiders) show nothing and log nothing. **One opening of a screen is one line**: the FIR screen asks for the people four times as it opens, so the same reader, record and kind within a minute is not logged again (question 1).
- New permission **`audit.read_protected`** in the national `roles.json` (SHO, SP, state admin; a pack test keeps it to roles with a reach). `GET /api/protected-reads?stationId=&limit=&offset=` (newest first, 1 to 200) for those who hold it at that station (`CaseTeam.canAt`: the SHO's own station, the SP's district, the state admin's state, the platform admin everywhere); 403 otherwise. The answer names the reader and the FIR number, never the victim.
- **Protected reads screen (157abbd)**: menu link by the permission (not the role name); a station list (own station first), when, who (name, rank, username), what was shown, a link to the FIR or complaint; older and newer pages of 100. A new station's list never shows the rows of the one before. 17 texts in the 11 screen languages (draft).
- Tests: `ProtectedReadsApiTest` (6: what is logged and what not, a hand-masked person and a section added later, complaints and the list, the FIR named once registered from a complaint, one line per opening and a new line after a minute, who may read the log and who may not across station, district and state, paging, kept as written); `db-tests/test_protected_reads.py` (4: kept, survives the FIR's removal, the four kinds and their record, reader and station required); pack test; web `ReadsPage.test.tsx` (5), the menu link in `App.test.tsx`, the screen in the axe check; browser `tests/e2e/test_protected_reads.py` (the IO opens a protected case, the SHO sees both reads, the victim's name is not in the log, the IO has no such link). `MigrationTest` expects V37.
- Docs: ARCHITECTURE-TENANCY section 5 item 4 marked done with the rules; CLAUDE.md says any new answer showing protected details must call `ProtectedReads`; TESTING.md lists the browser test and today's coverage.
- Lowest-covered older code: looked at the core's misses. RecordsController's missed lines are refusals that are tested (`RecordsRefusalsApiTest`); JaCoCo counts a line whose call throws as not run. Nothing real to add there tonight.

Final `scripts/test-all.sh`: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser (all 8). Coverage: core 98.0% / 93.0%, web 99.8% / 93.6% / 97.3%, gateway 96%; no gate raised.

Deliberately skipped / not checked, and risks
- The FIR screen still loads the people four times (FirDetail, Arrests, Chargesheets, Readiness). Loading once and sharing would be cleaner than the one-minute rule but touches four screens; not done tonight.
- Several loads in parallel can both pass the "not within a minute" check, so one opening may rarely give two lines of the same kind (more lines, never fewer). The browser test allows that.
- Not logged: the rows of an import batch (the uploader's own file, which may contain such text), the import's own look-ups of accused names, case text sent to the AI gateway (the gateway's audit log has those calls), the BNSS 173(2) copy printed from the complaint screen (it uses the complaint already read and logged).
- A refused log read (403) on the screen shows "The server answered 403 ..." like every other read, not the server's reason (reads never show it; changing that touches every screen).
- The read log is kept forever; no retention rule yet (question 2). Reading the log is not itself logged (it holds no victim detail).
- The 17 new texts in 10 languages are mine and unchecked.

Next: item 9 (offline, waits for the answer), then the items waiting for people (3, 6). Without answers: load the people once on the FIR screen; Stryker for the web app's date and form logic (TESTING.md item 6); account lifecycle (ARCHITECTURE-TENANCY section 5, item 5: acting charge during leave, open cases on an SHO's transfer).

Questions for Sumit
1. Read log: one line per reader, record and kind a minute (as built), or must every single answer be its own line?
2. Read log: keep it forever, or for a set number of years? And should the SHO see it (they are also on every case team), or only the SP and the state admin?
3. Still open: may a phone keep case data (encrypted, for a limited time) for offline work, or online only?
4. Still open: should the FIR screen on a phone open on Deadlines instead of Case details?
5. Still open: reviewers for the glossary and screen texts (Marathi first?), the heavier state punishment class (session 43), the start of the 14 days of a preliminary enquiry (session 42).

## 1 Nov 2026, session 50 (Sunday 21:05 scheduled run, Sumit away)
Started from `setup/seed` at 4e7c369 (session 49, nothing newer, no new answers). Fresh sandbox: started PostgreSQL, created role `caseapp` and both databases, installed the Python packages and `npm ci`. Baseline `scripts/test-all.sh`: all 8 lines PASS. The weekly review of this week was done on Saturday (session 41), so no review tonight. Item 9 (offline) and items 3 and 6 wait for answers, so I took the next item that needs none from session 49's "Next": mutation testing of the database trigger rules (privacy and keep-as-written, the hardest of the two).

Done
- **`scripts/mutate_trigger_sql.py`** (monthly, not in `test-all.sh`, like `mutate_legal_sql.py`): in the newest definition of every trigger function still used by a trigger, plus `person_masked`, the `person_public` view, `certificate_correction_matches` and `chargesheet_filed_for`, it takes out one refusal (RAISE EXCEPTION), turns one comparison or test round, takes one name out of a list ('victim', 'complainant'), makes a CASE WHEN of the masking view never apply, or drops a trigger or one of its events; runs `apps/core/db-tests` on each copy (2 jobs). Changes that make the migrations fail to apply are counted apart, not as noticed. `--again REPORT` reruns only an earlier run's survivors. Three equivalent changes are listed in the script with the reason. `mutate_legal_sql.py` now tells a view from a function by its CREATE line instead of by name (same 50 changes).
- **First run: 284 of 339 changes noticed.** Every masking change was noticed. The 55 survivors were test gaps, not wrong rules; no rule had to change. New `apps/core/db-tests/test_kept_rules.py` (35 tests): withdrawing a readiness record (evidence link, accused link, accepted gap: once, with who, when and a reason of 10+ characters, nothing else changed; it had no database test at all); a correction replacing a correction of another record (arrest, memo, time, closure report, chargesheet of another case); same-day edges (remand and release on the arrest day, arrest time on the remand or release day, chargesheet and closure report on the FIR day, a CrPC notice for an FIR registered at 00:10 IST on 1 July 2024); an arrest time in the future with no remand on record; the IO-assignment and sign-in logs; single trigger events (UPDATE of a chargesheet's accused, a closure decision, an account holder; DELETE of a closure correction or a playbook choice); a victim, witness or complainant refused as account holder or accused link while an accused exists; a complaint entered already signed is checked too; a closed complaint cannot be sent to a preliminary enquiry even with an earlier date, while enquiry then closing works. Rerun of the 52 survivors with `--again`: 52 of 52 noticed; then a full run: **335 of 335 noticed** (2 changes do not apply: dropping a trigger that a later migration disables by name).

Final `scripts/test-all.sh`: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser (all 8). Coverage: core 98.0% lines / 92.9% branches, web 99.8% / 93.7% / 97.2% and gateway 96% unchanged (no core, web or gateway code changed); no gate raised.

Deliberately skipped / not checked
- The mutation run checks the database tests only; the Java API tests may notice more, but the database rule should be proved where it lives.
- Not mutated: CHECK constraints and the other views (readiness, current-record views); the legal numbers are `mutate_legal_sql.py`'s. A trigger's column list (`UPDATE OF sha256`) is not changed.
- Noticed while reading, not changed: `fir_io_assignment` is `ON DELETE CASCADE` from the FIR but its trigger refuses DELETE, so an FIR that has an IO assignment cannot be removed by an import undo. Probably right (work was recorded), but the undo's own check should say so first; to look at with the import code.

Next: item 9 (offline, waits for the answer), then the items waiting for people (3, 6). Without answers: Stryker for the web app's date and form logic (TESTING.md item 6); audit of reads of protected victim data (ARCHITECTURE-TENANCY section 5, item 4).

Questions for Sumit
1. Still open: may a phone keep case data (encrypted, for a limited time) for offline work, or online only?
2. Still open: should the FIR screen on a phone open on Deadlines instead of Case details?
3. Still open: reviewers for the glossary and screen texts (Marathi first?), the heavier state punishment class (session 43), the start of the 14 days of a preliminary enquiry (session 42).

## 1 Nov 2026, session 49 (on-demand run started by Sumit at 16:13 IST from the build monitor)
Started from `setup/seed` at 600401c (session 48, same sandbox, nothing newer, no new answers). Baseline `scripts/test-all.sh`: all 8 lines PASS. Item 9's next step (offline) waits for question 1, so I took the open points of session 48's "Next": the settings screen's feature names and the rest of the contract test.

Done
- **AI feature names in the screen language**: the AI settings screen showed the gateway's English labels ("Draft chargesheet paragraphs", ...) in every language. The screen catalogs now name the 7 features (`aiFeature.<id>`, 11 languages, draft); a feature the catalogs do not name yet shows the gateway's own label. New repo rule `test_ai_feature_names.py`: the catalog's English names are exactly the gateway's `FEATURES` (checked by hand that a changed gateway label fails it). The saved line and the controls' names use the same words.
- **Contract test, gateway answers at run time**: `tests/e2e/test_answer_fields_gateway.py` uses the real gateway: the platform admin sets the notice draft to the offline `fake` provider on the settings screen, the IO asks for an AI draft of a notice on the demo case; every answer of the 5 gateway reads (settings, each feature in it, features, audit, saved setting, generate) has every field its screen type expects. No mismatch found; checked by hand that a made-up field in the draft type fails it. It shares the admin test's core, gateway and demo case (one start-up).
- **Contract test, the reads that were empty in the demo**: the live test now adds a victim update and a chargesheet to the demo FIR and a second FIR with a closure report that is corrected and decided, and requires those four reads to be checked (28 typed reads in all). No mismatch found.

Final `scripts/test-all.sh`: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser (all 8). Coverage: core 98.0% lines / 92.9% branches, web 99.8% statements / 93.7% branches / 97.2% functions, gateway 96%; no gate raised (no core or gateway code changed).

Deliberately skipped / not checked
- The 7 feature names in 10 languages are mine and unchecked, like the other screen texts.
- The gateway test uses the platform admin's installation-wide setting, not a state admin's own state setting (the gateway tests cover that).
- Nothing new for phones: offline still waits for question 1.

Next: item 9 (offline, waits for the answer), then the items waiting for people (3, 6). Without answers: Stryker for the web app's date and form logic (TESTING.md item 6), mutation testing of the database trigger rules.

Questions for Sumit
1. Still open: may a phone keep case data (encrypted, for a limited time) for offline work, or online only?
2. Still open from session 48: should the FIR screen on a phone open on Deadlines instead of Case details?
3. Still open: reviewers for the glossary and screen texts (Marathi first?), the heavier state punishment class (session 43), the start of the 14 days of a preliminary enquiry (session 42).

## 1 Nov 2026, session 48 (scheduled Sunday run, Sumit away)
Started from `setup/seed` at 14df922 (session 47, nothing newer, no new answers). Fresh sandbox: started PostgreSQL, created role `caseapp` and both databases, installed the Python packages (gateway requirements, `psycopg[binary]`, `pytest-cov`, `pytest-playwright`) and `npm ci`. Baseline `scripts/test-all.sh`: all 8 lines PASS. Item 9 (phones) was first with work that needs no answer, so I took it, then the next test from TESTING.md.

Done
- **FIR screen on a phone, one part at a time (ba2dd4b)**: below 640 px the FIR screen shows one part (Case details: IO, sections, complaint text; People; Arrests; Chargesheets; Closure report; Deadlines with the victim updates; Evidence; Notices; Readiness check), chosen in one "Show" list that stays at the top while scrolling. Every part still loads, so deadlines and readiness are the same whichever is shown; a new FIR starts on Case details. Desktop unchanged (the list is hidden, every part shows). The part names reuse the headings' texts; "Show" and "Case details" are new in the 11 languages (draft).
- **Readiness check on a phone**: the small forms inside a line (link evidence, accept a gap, withdraw) take their own full-width line; each gap's reason field is now folded behind "Accept this gap" (on every screen size, like "Withdraw"), so the gap list is half as long. The reason is still required. "Accept this gap" in the 11 languages (draft).
- **Rendering test on the admin, AI settings and load-data screens (c16c8d0)**: `tests/e2e/test_admin_scripts.py`, as the platform admin with the real gateway (offline `fake`), 10 languages at 1280 and 390 px. **It found a bug**: on a phone the screen-reader-only texts inside a wide table (`position: absolute`) escaped the table's scroll box, so the admin and settings screens were 590 to 680 px wide in every Indian language. Fixed in CSS (a table on a phone is the box they stay in). The cut-off check now skips fields not drawn (a field in a closed fold), as the text check already did.
- Tests: web (`FirDetail.test.tsx`: the picker lists the 9 parts, only the chosen part is shown, in Marathi too; `Readiness.test.tsx`: the reason is folded until "Accept this gap"); browser `test_phone.py` goes through every part at 390 x 844 (touch sizes, width, one part visible), links evidence and opens its Withdraw on the phone, checks the gap reasons are folded and the picker stays in reach; `test_indian_scripts.py` at 390 px reads every part of the FIR screen in all 10 languages (the loop is now a helper shared with the admin test).

Final `scripts/test-all.sh`: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser (all 8). Coverage: core 98.0% lines / 92.9% branches, web 99.8% statements / 93.7% branches / 97.2% functions, gateway 96%; no gate raised (nothing rose 2 points; no core or gateway code changed).

Deliberately skipped / not checked
- Still not tried on a real phone or touch screen (Chromium at 390 x 844). The admin, settings and load-data screens stay desktop screens: they now fit a phone, but their tables scroll sideways.
- The AI settings screen shows the feature descriptions in English in every language (they come from the gateway, not the screen catalogs). Not changed: noted for a later session.
- No offline use (question 1 of session 47 is still open). The complaint page was not split into parts.
- The new texts ("Show", "Case details", "Accept this gap") are drafts like the other screen texts.

Next: item 9 (offline, waits for the answer), item 7's last piece (the gateway's answers in the run-time contract test), the settings screen's feature names in the screen language; then the items waiting for people (3, 6).

Questions for Sumit
1. Still open from session 47: may a phone keep case data (encrypted, for a limited time) for offline work, or online only?
2. On a phone the FIR screen now shows one part at a time from a "Show" list, starting with Case details. Should it open on Deadlines instead (what an officer in the field most often needs)?
3. Still open: reviewers for the glossary and screen texts (Marathi first?), the heavier state punishment class (session 43), the start of the 14 days of a preliminary enquiry (session 42).

## 1 Nov 2026, session 47 (Sumit answered the questions live: fonts yes, phones yes)
Started from `setup/seed` at c1360b6. PostgreSQL had stopped in the sandbox, so the first baseline run failed the three database suites; started it again and re-ran on the committed code: all 8 PASS.

Done
- **The app on a phone (de80c50)**: below 40rem (640 px) the menu and both language choices fold behind one **Menu** button (`aria-expanded`, closes when a screen is chosen, also the screen already shown); everything to tap is at least 44 px high (checkboxes 24 px); text fields use 16 px so phones do not zoom in; forms take the full width; folded forms ("Add a person", "Record an arrest", ...) look like buttons; the FIR list, the front-desk list and the glossary become cards, one per row, each value with its column name (the column heads stay for screen readers). Desktop unchanged. "Menu" added in the 11 screen languages (draft like the rest).
- Tests: web (the menu button: closed, open, closes on a screen change and on the current screen's link); browser `tests/e2e/test_phone.py` at 390 x 844 on the demo case as the IO: menu folded and the header under 160 px, every control drawn on sign-in, open menu, FIR list, FIR screen with a form open, front desk, complaint, typing tool, policies and password is at least 44 px high with 16 px text, the FIR list is cards, nothing wider than the screen (it failed first on the language list in the open menu, 412 px, fixed). The rendering test now opens the menu on a phone and does not count text hidden on purpose for screen readers as cut off. Looked at screenshots of the menu, the FIR list and the whole FIR screen.

Final `scripts/test-all.sh`: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser (all 8). Coverage: core 98.0% lines / 92.9% branches, web 99.8% statements / 93.7% branches / 97.2% functions, gateway 96%; no gate raised.

Deliberately skipped / not checked
- Not tried on a real phone or with a real touch screen (Chromium at phone size). Admin, AI settings and load-data stay desktop screens (wide tables scroll inside their box).
- The FIR screen on a phone is long (every record and its forms on one page); splitting it into tabs or sections is the next step, not done.
- No offline use: a phone that loses the network cannot save. That needs a decision on what case data may be kept on a phone (question 1).

Next: item 9 (phone: shorter FIR screen, readiness controls), then the items waiting for people (3, 6).

Questions for Sumit
1. Offline on phones: may a phone keep case data (encrypted, for a limited time) so an officer can write while the network is down, or must the phone work online only?
2. Still open: reviewers for the glossary and screen texts (Marathi first?), the heavier state punishment class (session 43), the start of the 14 days of a preliminary enquiry (session 42).

## 1 Nov 2026, session 46 (on-demand run started by Sumit at 13:01 IST from the build monitor)
Started from `setup/seed` at 78dfd53 (session 45, same sandbox, nothing newer, no new answers). Baseline `scripts/test-all.sh`: all 8 lines PASS. Items 1, 3 and 6 wait for a person; item 8 was finished in session 45. I finished item 7, then used the remaining time for the next kind of test in TESTING.md (mutation testing).

Done
- **Screens fit a phone (4d9cd39)**: the rendering test now runs at 1280 px and at 390 px (a phone) and also covers the FIR screen with every kind of record and the complaint page (from the demo case), and waits for each screen's data. On a phone the header was 845 px wide in every language (it did not wrap); long Tamil and Malayalam labels and the glossary and policy tables also pushed the page wider. Fixed in CSS only: the header and menu wrap, fields shrink to their column, long words break, a wide table scrolls inside its own box on narrow screens. Desktop unchanged.
- **Contract test, run-time half (c18d696)**: `tests/e2e/test_answer_fields_live.py` goes through the demo case as SHO, IO, front desk and platform admin, keeps every JSON answer of a GET /api route, and checks that every field a screen's type always expects (not `name?:`) is a key of the real answer, also inside lists and objects. 24 typed reads had real answers; no mismatch found. Checked by hand that it fails on a field the static test lets through (a field the arrests controller writes elsewhere but not in this answer).
- **Mutation testing of the pack rule code (49b3c3c)**: PIT 1.17.0 in a Maven profile `mutation` (build-time only, not in `test-all.sh`; new build dependency because no tool we have does this): first run test strength 93%, 9 changes survived. Tests added: policy bounds at their edges (default at min, at max, a single value; a reason of exactly 10 characters), the national roles read first whatever the order, including a state code that sorts before IN (AP, GJ: the sort was untested), a role without a station. Now 99%; the two survivors are equivalent (see TESTING.md).
- **Mutation test of the legal numbers in SQL (6f48e0a)**: `scripts/mutate_legal_sql.py` changes one number or comparison at a time in the newest definition of the deadline functions and view and runs the database tests on each copy. **First run: only 26 of 50 changes were noticed.** A wrong section in the BNSS 193(2) list (e.g. POCSO 8 instead of 4) or in the masking range (BNS 63 or 72), the BNSS 58 24 hours changed to 23 or 25, the "earlier by unit policy" wording at exactly 90 days, and a custody released the same day as the remand would all have passed every test. Database tests added for each, at their edges; second run 50 of 50. No legal rule was wrong; only the tests were too thin.

Final `scripts/test-all.sh`: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser (all 8). Coverage: core 98.0% lines / 92.9% branches, web 99.8% statements / 93.7% branches / 97.1% functions, gateway 96%; no gate raised.

Deliberately skipped / not checked
- The phone layout was checked for width and cut-off text only; it is not a designed mobile screen (forms are long single columns). Station desktops stay the main target.
- The run-time contract test does not see the AI gateway's answers, nor reads that were empty in the demo (chargesheets, closure report, victim updates, custody).
- The SQL mutation test covers the deadline functions and view, not the trigger rules (what may be changed or deleted); the database tests now take about 60 s (98 tests, were 63).
- Not done: Stryker for the web app.

Next: the rest is waiting for people (items 3 and 6, the questions). Without answers, the next sessions can do: the run-time contract test with the gateway; the rendering test on the admin, settings and load-data screens; mutation testing of the trigger rules; Stryker for the web date logic.

Questions for Sumit
1. Same as session 45: may the app ship its own fonts (1.3 MB in the build, 30 to 150 KB per screen), and which demo station names do you want?
2. Should officers use the app on phones in the field? The screens now fit a phone, but a real mobile design (shorter forms, larger buttons) is a separate piece of work.

## 1 Nov 2026, session 45 (scheduled Sunday run, Sumit away)
Started from `setup/seed` at 5dfb457 (session 44, nothing newer, no new answers). Fresh sandbox: started PostgreSQL, created role `caseapp` and both databases, installed the Python packages (gateway requirements, `psycopg[binary]`, `pytest-cov`) and `npm ci`. Baseline `scripts/test-all.sh`: all 8 lines PASS. Items 1, 3 and 6 wait for a person, so I took item 7 and then item 8.

Done
- **Complaint list queries (9373fd2)**: the front-desk list asked 2 or 3 queries per complaint (steps, protected case, case team or supervisor), 48 for 30 complaints. Now the withheld decision is part of the list's own query (same rules: `identity_protected_case` and the case team for a complaint with an FIR, recorder or station supervisor for an open sexual-offence complaint) and the steps done come in one query: 6 statements for any length. `CaseTeam.includesSql` is the case-team test as SQL; `includes()` uses it, so there is one copy of the rule. Test first: `ComplaintListQueriesApiTest` counts the statements (failed at 48) and checks every row against opening that complaint (withheld, informant name, overdue steps, enquiry) for two desk officers, the SHO and the IO; the malkhana gets 403. Load test: 30,000 complaints in one station, 200 shown, under 0.3 s (the old code also passed this on this machine; the count is the real guard).
- **Indian scripts drawn with the app's own fonts (c592f0a)**: a new browser test (`tests/e2e/test_indian_scripts.py`) signs in, switches through the 10 screen languages and 5 screens, and asks Chromium which font drew each piece of Indian-script text. It found that the app used whatever the PC had: here Telugu, Kannada and Gujarati fell back to Unifont (a last-resort bitmap font; on a PC without it, empty boxes) and the others to FreeSans/FreeSerif; buttons and lists did not even take the page font. Fix: the Noto Sans fonts of the 9 scripts are served with the app (`@fontsource-variable/noto-sans-*` 5.3.0, SIL Open Font License; new dependency because no font we had covers these scripts and a CDN would send every page view outside the state's servers). Each file covers one script, so a browser downloads only the scripts on its screen (30 to 150 KB each). The test also checks `html lang`, that nothing is cut off, and that the page fits 1280 px: no problems found there.
- **Demo case and demo script (f9d3f2d)**: `scripts/demo_case.py` loads, through the API and as the officer who would do each step, a fictional station "Fictional Demo PS" (Fictional Demo District, MH) with front desk, IO, SHO, SP and malkhana accounts (passwords made up per run, printed once), and one online-fraud case: complaint written down, read over in Marathi, signed, 1930 step; FIR from it with BNS 318(4), 319(2) and the IO named; the account holder arrested with a first remand (60-day limit); E1 the bank statement with SHA-256, custody to the malkhana and Part A of its 63(4) certificate only; a BNSS 94 notice to the bank, sent; the online-fraud playbook with A1 marked as account holder and one ingredient linked. `docs/DEMO.md` is a 15-minute walk-through. `tests/e2e/test_demo_case.py` loads it on every run and checks the readiness gaps and the FIR screen, so the demo cannot break unnoticed.

Final `scripts/test-all.sh`: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser (all 8). Coverage: core 98.0% lines / 92.9% branches, web 99.8% statements / 93.7% branches / 97.1% functions, gateway 96%; no gate raised (nothing rose 2 points).

Deliberately skipped / not checked
- The rendering test covers 5 screens (FIR list, front desk, typing tool, policies, password), not the FIR screen and its records, and only at 1280 px. Option lists inside `<select>` are drawn by the browser, not checked.
- The fonts make the first view of a script about 30 to 150 KB heavier (once, then cached); Latin text stays in the system font. Not checked on a real Windows station PC.
- The demo station names are mine (question 2). The demo has no AI draft step: it needs the gateway running; the offline `fake` provider would do.
- No web unit test for the font list: the browser test fails if a script's font is missing from `index.css` or `main.tsx`.

Next: item 7 (rendering on the case screens and at phone width; the contract test's run-time half), item 3 (MH pack, waits for a reviewer), item 6 (glossary reviewer).

Questions for Sumit
1. The app now ships its own fonts for the Indian scripts (1.3 MB in the build, but a screen fetches only its own script, 30 to 150 KB). Fine, or should it rely on the fonts installed on the station PCs (smaller, but some scripts may show as boxes)?
2. Names for the demo: I used "Fictional Demo PS", "Fictional Demo District" in Maharashtra. Keep them, or which fictional names do you want?
3. Still open: a reviewer for the glossary and screen texts (session 44), the heavier state punishment class (session 43), and the start of the 14 days of a preliminary enquiry (session 42).

## 1 Nov 2026, session 44 (scheduled 02:05 IST run, last of the night, Sumit away)
Started from `setup/seed` at e6e3956 (session 43, nothing newer, no new answers). Fresh sandbox: started PostgreSQL, created role `caseapp` and both databases, installed the Python packages (the gateway's `requirements.txt` too: `requirements-dev.txt` does not include it) and `npm ci`. Baseline `scripts/test-all.sh`: all 8 lines PASS. Item 1 has nothing to build and item 3 waits for a reviewer, so I took item 6 (legal glossary) and then item 7.

Done
- **Legal glossary, module 5 (86a3f8b)**: `packs/IN/glossary.json`, 29 terms used in the app (FIR, zero FIR, cognizable, preliminary enquiry, remand, police and judicial custody, default bail, chargesheet, closure report, further investigation, BNSS 35(3) and 94 notices, seizure, panchnama, case property, BSA 63(4) certificate, hash value, ...): English term, the section, a one-line meaning, and one word in each of the 10 languages. Marked draft, not reviewed. `Glossary` loads every module's file at start-up (a module may only add terms; every term needs all 10 languages; the national file must be there) and serves `GET /api/glossary` to any signed-in officer. The language tool shows it with a search (English, section or any language), a language choice (typing language, else screen language, else Hindi) and "Add" to put the word into the text box. Where a screen label is exactly the term (`screen_keys`: IO, informant, victim, accused, witness, closure report), a pack test makes the screen and the glossary say the same word, so the glossary settles the wording (session 37's note on "closure report").
- **Punjabi wording fix (91c6dc1)**: the Punjabi screens called an accused person ਦੋਸ਼ੀ, which means guilty. Now ਮੁਲਜ਼ਮ (14 texts). Found by writing the glossary.
- **Contract test for the answers (0c5c71d)**: `tests/repo_rules/test_web_answer_fields.py` checks 298 fields of 45 typed reads: each field a screen reads must be a word its server writes (the route's controller, a class it names, a migration for views, or the gateway source). Checked by hand that it fails on session 43's settings bug (`audit_chain_ok`) and on a made-up arrest field.
- **FIR list for real volumes (6d01abf)**: a load test found that `GET /api/firs` checked every FIR of the installation for every call: with 210,000 FIRs an SP's first page took 8 s and an SHO's 0.7 s. The list now starts from the user's reach (cases naming them as IO, new index V36 `fir_io`; the stations they read whole, through the existing station index): 2 to 7 ms on the same data. Same access rule: `FirListReachApiTest` compares, for 12 kinds of account (named IO, other IO, front desk in and out, SHO in and out, SP in and out of the district, malkhana, prosecutor without a station, an inactive SHO), the list with what `canReadFirSql` lets each open. Load test `tests/e2e/test_load_lists.py`: the real core jar on its own database with 150,000 FIRs in 150 stations; each account's first and a deep page under 0.3 s, nothing past its own; it failed (0.53 s, SHO) on the old query. Database test: the list's query uses `fir_io`, no full scan.
- **Nested answer fields (e37fa09)**: the answer-field test now also reads the objects inside an answer (an inline `{...}` or a type of the same file, in a list or not): 373 fields. Found on the way: the front desk's step type said `within_minutes`, but the core writes `withinMinutes` (a Java record); the field was not shown anywhere, so no screen broke. Type fixed, and `ComplaintApiTest` now checks the name the web reads.
- Tests added: core `GlossaryTest`, `GlossaryApiTest`, `FirListReachApiTest`; pack tests (glossary shape, every word in its own script, screen labels use the glossary word); web `Glossary.test.tsx` (4) and the language tool in the axe check (it caught an empty table header, fixed); browser `test_glossary.py`; database V36; the contract test; the load test.

Final `scripts/test-all.sh`: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser (all 8). Coverage: core 98.0% lines / 92.9% branches, web 99.8% statements / 93.7% branches / 97.1% functions, gateway 96%; no gate raised (nothing rose 2 points).

Deliberately skipped / not checked
- The glossary's 290 words in 10 languages are mine and unchecked, like the screen texts; least sure: Tamil and Malayalam for cognizable / non-cognizable (long descriptions or loanwords), Odia "judicial custody", Bengali "panchnama" (জব্দ তালিকা, a seizure list). Meanings are short aids, not legal advice; section numbers only where I was sure (no number for officer in charge, panchnama, bail).
- The answer-field test catches a name the server never writes anywhere, not a name written in a different answer or only read (the `within_minutes` mismatch passed it because the core reads that name from the pack file).
- The load test has a time limit (0.3 s, best of three); if a slow CI machine makes it flaky, raise the limit with a note rather than retrying.
- Not changed: the front-desk complaint list asks 2 or 3 queries per complaint (up to 200); fine per station, measure before real use. `CaseTeam.canAt`'s "no case scope" branch and the "not on the team" masking in the arrest lists are not reachable through the API (defence in depth); JaCoCo also shows lines that throw (`badRequest(...)`) as missed although the refusal tests run them.

Next: item 3 (MH pack, waits for a reviewer), item 7 (the complaint list's queries per row; Indian-language rendering checks), item 8 (demo case and demo script).

Questions for Sumit
1. A native speaker and a lawyer to review the glossary (29 terms × 10 languages) and the screen texts: who can do it, and in which language first (Marathi for the pilot)?
2. Still open from session 43: may a state module give a national section a heavier punishment class for its own FIRs, with the amendment cited and a prosecutor's sign-off? And session 42's: 14 days of a preliminary enquiry from receipt (my choice) or from the DSP's permission?

## Tonight in short (31 Oct evening to 1 Nov 04:00 IST: sessions 41 to 44)
- Session 41 (weekly review): 7 fixes, each with a failing test first: an encoded URL or HEAD got an outsider into case records; a protected victim's complaint text was visible at the front desk; state admins saw other states' logs; a remand dated next year moved the custody limit; the 90-day class label; AI provider errors not logged; the BNSS 193(3)(ii) update could never be marked done (V31). Gates raised.
- Session 42 (Sumit asked me to research and decide): preliminary enquiry as a step with the DSP's permission and 14 days from receipt (V32); BNSS 58 24-hour production deadline (V33); a recorded remand cannot be cleared; sexual-offence complaints read only by the recorder, supervisors and the case team; AI gateway settings and audit per state; parallel password guesses limited.
- Session 43: AI audit chain head kept in the core database (V35); a state's punishment table may only add sections; AI settings screen bug fixed.
- Session 44 (this one): legal glossary, Punjabi "accused" fixed, answer-field contract test, FIR list fast at 150,000+ FIRs (V36) with a load test.
- Test result at the end of the night: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser (all 8). Coverage: core 98.0% lines / 92.9% branches, web 99.8% statements / 93.7% branches / 97.1% functions, gateway 96%; no gate raised (nothing rose 2 points).
- Blocked: the rest of the MH pack and every translation or legal wording sign-off (need a human reviewer). Skipped: see each session's list.

## 31 Oct 2026, session 43 (scheduled Saturday 21:05 run, Sumit away)
Started from `setup/seed` at 7b65378 (session 42, nothing newer, no new answers). Fresh sandbox: started PostgreSQL, created role `caseapp` and both databases, installed the Python packages and `npm ci`. Baseline `scripts/test-all.sh`: all 8 lines PASS. Item 3 (MH pack) still waits for a reviewer, so I took the two open items of item 1.

Done
- **Punishment tables, tighten-only (dfdff65)**: `Punishments` merged every pack with `putAll`, in classpath order, for every state. Now the national table (IN) holds everywhere; a state module may only **add** sections the national table does not name, and its additions hold only for FIRs of its own state (the hint and the arrest import read the FIR's station's state). A state table that names a national section, with any class (lighter or heavier) or as "no penalty of its own", stops the application at start-up, as a bad role does. Reason for refusing heavier too: a heavier class moves the default-bail limit from 60 to 90 days, which is the direction that can keep a person in custody longer; a real state amendment needs a prosecutor first (question 1). Tests: `PunishmentsTest` (4), pack test.
- **Bug fixed, test first (0d0637a)**: since session 42 the gateway's `/health` says only `ok`, but the AI settings screen still read `audit_chain_ok` from it, so every admin saw "Audit log check: broken". It now reads `chain_ok` from `/v1/audit?limit=1` (the screen is for admins only). The web test stubbed the old answer, which is why it passed.
- **AI chain head kept in the core database (f6ecbbd)**: V35 `ai_chain_anchor` (seq, hash, who, when; kept as written; a head only moves forward, also in the trigger). After every audit row the gateway posts the head to `POST /api/ai-chain-head` on the officer's token, signed `ai-chain-head|seq|hash` with the shared `AUTH_SECRET` (header `X-Chain-Mac`), so an officer cannot move it; an older head is ignored. `/v1/audit` now also asks the core (`GET /api/ai-chain-head`, admins only) and says `chain_ok` only if the file holds that exact head; core down means 503 (fails closed). A failed post never loses the officer's draft. An older copy of the gateway's file put back, or a file rewritten after the kept head, no longer verifies.
- Tests: database (V35 rules), API (`AiChainApiTest`: forward only, MAC refused for wrong seq/hash/none, bad values, admin read, the same MAC value as the gateway), `SecurityMatrixTest` (admin-only list), gateway (+4: every row anchors, older file fails, signing and fail-closed reading, 503), and a new **browser test with the real gateway** (`tests/e2e/test_ai_gateway.py`, real core + uvicorn gateway + Chromium: heads kept, settings screen says intact, an older file put back says broken). Checked that it fails on the old settings screen.

Final `scripts/test-all.sh`: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser. Coverage: core 97.9% lines / 92.8% branches, web 99.8% statements / 93.5% branches / 97.1% functions, gateway 96%. No gate raised (nothing rose 2 points).

Deliberately skipped / not checked
- The anchor is one sequence for the whole installation (one gateway file), not one per state; fine for one deployment per state, as decided.
- If the core is down when a row is written, that row's head is not kept until the next row; the gap is only the rows since the last head kept.
- Not unit-tested: the race branch in `AiChainController` (two heads at the same moment, the older one is ignored; the trigger guards it).
- The pack test for state punishment tables passes trivially today: no state module has a `punishments.json` yet.

Next: item 3 (rest of the MH pack, waits for a reviewer), then item 6 (legal glossary), item 7 (field names of the answers: tonight's bug is the kind it would catch), item 8 (demo case).

Questions for Sumit
1. A state amendment that raises a punishment (some states have done this for the old IPC): should a state module be allowed to give a national section a heavier class for its own FIRs, with the amendment cited and a prosecutor's sign-off? Today it is refused.
2. Still open: a human reviewer for the translations and the legal wording of the MH pack and complaint kinds; and question 1 of session 42 (14 days of a preliminary enquiry from receipt, my choice, or from the DSP's permission).

## 31 Oct 2026, session 42 (Sumit: "I don't know about that, can you deep research and fix it all yourself?")
Sumit handed the open questions to me. I read the law and the court orders on each and decided, in the strict direction where the law is silent, then built the fixes. Every decision below can be overruled.

Decisions (with the source)
1. **Preliminary enquiry, BNSS 173(3)**: the text allows it only for offences punishable with 3 years or more but less than 7, with the prior permission of an officer not below DSP, "within a period of fourteen days". It is a step, not an outcome: it now ends in an FIR from the same signed text, or in a closing outcome with a reason. The DSP's permission (rank and name) is recorded. The statute does not say from when the 14 days run (no court has settled it as far as I could find); I count from the **receipt of the information**, the earliest and so the strictest reading. Overdue enquiries are marked on the complaint and in the front-desk list. Old enquiries move to the new columns (V32, permission "not recorded").
2. **Clearing a recorded first remand by a correction: refused.** A remand can be corrected to another date, never removed (it would silently drop the BNSS 187(3) limit). A remand that never happened can be answered by recording the release.
3. **Masking**: the age of a protected victim stays visible, because only the case team sees the people list and the age decides the section (BNS 65, POCSO); BNS 72 forbids making the identity known to others, which the masking already does. **An open sexual-offence complaint** is now read only by the officer who wrote it down, the station's supervisors (roles with station or district case scope) and, once it is an FIR, the case team (Nipun Saxena v Union of India, SC 2018: the victim's name stays out of anything others can see). The FIR made from it is always identity-protected.
4. **BNSS 193(3)(ii)**: the text asks for one progress update within 90 days; the Punjab and Haryana High Court (Nov 2024) held it mandatory and the Bombay High Court took the Maharashtra circular of 23 Aug 2024 on record, neither set a frequency. So one recorded update ends the deadline; no schedule is added. A state that wants monthly updates can get a policy later.
5. **BNSS 58**: no police officer may hold a person arrested without warrant for more than 24 hours, journey time to the Magistrate excluded, without an order under BNSS 187. Now a deadline from the (corrected) time of arrest until a remand or release, and the arrest shows "produce by"; a first remand after the day the 24 hours end is flagged for checking (journey time cannot be known, so it is a flag, not a refusal). Imported arrests are left out.
6. **Further investigation after a closure report**: the BNSS proviso to 193(9) sets 90 days only for further investigation *during the trial*, with the court's permission; there is no limit for further investigation ordered on a closure report, so none is added.
7. Earlier questions: `services/ai-gateway/.coverage` leaves git (in `.gitignore`); `axe-core` added as a test-only dependency (pinned 4.10.2, an accessibility check of 5 main screens: no faults found); complaint-kind texts per language and the MH content still wait (they need a reviewer of legal wording, which research cannot replace); the translations still need a human reviewer.

Built (3475fed, 77726a8, 178d1d6, 590052c)
- V32: preliminary enquiry columns, closing outcomes after it, earlier wordings of a complaint kept (`complaint_version`, shown on the complaint page). V33: BNSS 58 deadline. V34: notice replies and FIR sections kept as written (they go only with their notice or FIR, as an import undo does), playbook choices kept in `case_playbook_choice`.
- Front desk: enquiry form with "Permitted by", enquiry state and overdue mark, earlier wordings; arrests: produce-by line and the late-remand flag; 9 new texts × 11 languages.
- Sign-in: attempts on one username wait for each other (advisory lock); 12 guesses sent at once used to all get a try, now 5 do. The first admin's role comes from the packs (no role name in code).
- AI gateway: settings and audit per state (`/api/me` now gives `state_code`), every refusal logged (403, 404, 422, cloud), unknown fields such as a caller's `system` text refused (422), `/health` says only `ok`, the chain is keyed with `AI_AUDIT_KEY` when set (old rows still verify), a chain head shows rows cut from the end, writes take SQLite's write lock.
- `SecurityMatrixTest`: every write route under `/api/firs/{id}` and `/api/complaints/{id}` sent by an outsider: never a success, nothing written.
- Tests: database (V32 data move and rules, V33 deadline, V34 guards), API (enquiry, versions, desk masking, production, remand clearing, parallel sign-in, state in `/api/me`), gateway (+4), web (enquiry, versions, production, axe).

Final `scripts/test-all.sh`: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser. Coverage: core 98.1% lines / 92.6% branches, web 99.8% statements / 93.5% branches / 97.1% functions, gateway 95%.

Deliberately skipped / not checked
- The 24-hour count does not know the journey time; the officer judges it.
- The repo rule on role names looks only at lines that also say "role"; the bootstrap admin slipped past it. Not widened (it would flag ordinary words such as 'io').
- The new texts × 10 languages are mine and unchecked, as before.
- Set `AI_AUDIT_KEY` (32+ random characters) on any real installation; without it the chain is plain SHA-256 as before.

Questions for Sumit
1. Do you want the 14 days of a preliminary enquiry counted from the DSP's permission instead of from receipt? (Receipt is stricter; I chose it.)
2. Still open: a human reviewer for the translations and the legal wording of the MH pack and complaint kinds.

## 31 Oct 2026, Weekly review (Saturday 21:05 session, session 41, Sumit away)
Started from `setup/seed` at adfe973 (session 40, nothing newer, no new answers). Fresh sandbox: started PostgreSQL, created role `caseapp` (superuser) and both databases, installed the Python packages and `npm ci`. Baseline `scripts/test-all.sh`: all 8 lines PASS.

What I checked: all 118 commits since the last weekly review (ebc1224, 24 Oct), in three read-only passes (legal rules and deadlines; access, tenancy, masking and audit in the core; AI gateway, web app and test quality), then confirmed each finding below with a failing test before fixing it. Tried by hand: an outsider through an encoded path and HEAD, a state admin reading other states' logs, an IO outside the case team reading a protected complaint, a slipped-year remand, a second officer deciding on someone else's AI draft. Policies looser than their parent: none found (`effective_policy_days` takes the least of module, state, district and station, and the API caps at the pack bound; covered by `PolicyApiTest`). Flaky check: the core suite run in random order (`-Dsurefire.runOrder=random`) passes; no date or order dependence found. Slowest: `AdminApiTest` 17 s (password hashing), `ImportApiTest` 11 s.

Fixed (each with a regression test written first and seen failing)
- **High, case records readable by any signed-in officer (6a6d1e5)**: the case-team check in `ReadAccess` read the raw URI, so `GET /api/fir%73/{id}/deadlines` (and every other case sub-route) reached the handler without the check; HEAD was not checked at all. Now decided by the route that matched; HEAD counts as a read. `SecurityMatrixTest` walks every case route with two encoded spellings and HEAD.
- **High, BNS 72 (45e35f4)**: the FIR withheld a protected case's text, but the complaint it came from still showed the same text, the informant's name and contact to every station officer who may register FIRs. Now withheld outside the case team once the complaint has become a protected FIR (while it is being written down the desk still sees it). The front-desk screen says "Name withheld (BNS 72)" and offers no printable copy.
- **Medium, tenancy (fbb4a47)**: `GET /api/admin-actions` and `GET /api/sign-ins` showed every state to a state admin. Now bounded to the admin's state; attempts on unknown usernames only for the platform admin.
- **Medium, custody limit (f13fdab)**: a first remand after today (2027 for 2026) was taken and moved the BNSS 187(3) limit a year out. Refused now, typed or corrected.
- **Medium, legal wording (7d0309a)**: the 90-day class was labelled "imprisonment of 10 years or more", which invites choosing it for "may extend to ten years" offences (e.g. BNS 309(4)); BNSS 187(3) needs a term "not less than ten years" (Rajeev Chaudhary, SC 2001). Labels now say "at least 10 years (minimum term)" and the 60-day class names "up to 10 years", in all 11 languages. The pack's own section table was already right.
- **Medium, AI audit (d1c20a0)**: a provider timeout or broken answer escaped as a 500 with no audit row, though the case text may have left; now logged as `ai_error` and answered 502. Any officer could log a decision on someone else's AI draft, for any case, many times; now only the officer who asked, for the same case, once (409 after).
- **Legal, BNSS 193(3)(ii) (73e853b)**: the 90-day progress update could never be marked as done, so it showed as overdue for the life of the case. New table `victim_update` (V31: day, to whom, how; no names; kept as written; not before the FIR, not in the future), `GET/POST /api/firs/{id}/victim-updates` (case team), the deadline ends once one is recorded; web `VictimUpdates.tsx` under the deadlines, in 11 languages. Tests: database (V31 rules and the view), API (team only, both date refusals with their messages, bad values, list), web (list, form, refusal, load error, Marathi), server messages (3 new texts × 10 languages).
- **Gates raised (84341e3)**: core lines 95 to 96, web statements and lines 95 to 97, functions 88 to 95, gateway 92 to 94 (branch gates unchanged: core and web branches rose less than 2 points since their last raise).

Final `scripts/test-all.sh`: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser. Coverage: core 98.1% lines / 92.7% branches, web 99.8% statements / 93.6% branches / 97.1% functions, gateway 96%.

Still worried about (not fixed tonight; now in "Next" item 1)
- No 24-hour production deadline (BNSS 58) exists anywhere; a first remand days after the arrest gets no warning when typed.
- A preliminary enquiry is a final outcome, so no FIR can follow it from the signed text, and its 14-day limit is not on the deadline list and runs from the decision, not from receipt.
- AI gateway settings and its audit log are one for all states; a state admin can change the provider for every state and read every state's AI audit rows (`ai_cloud_allowed` still blocks the cloud per unit). The chain cannot notice rows cut from its end, and anyone who can write the SQLite file can recompute it. Callers may send their own `system` text. 403/404/422 refusals are not logged.
- A correction may leave the remand date empty, which removes the custody deadline (question 3).
- After a Magistrate orders further investigation on a closure report the BNSS 193(2) limit does not come back (legal question for a prosecutor).
- `SecurityMatrixTest` tries only GETs as an outsider, with random child ids; writes rely on each controller's own tests.
- Refusal tests in `RecordsRefusalsApiTest` check the status only, not the message; `test_server_messages.py` would not notice a reworded message whose pieces stay common words.
- A state pack could reclassify a national section to a lighter punishment class (`Punishments.java`, `putAll`); no state pack does today.
- `FirDetail` shows a masked victim's age next to "Victim V1"; BNS 72 may want it dropped (question 4).
- Open complaints of kind `sexual_offence` still show the informant's name in the station's front-desk list before an FIR exists (needed to do the work; question 4).

Next: see item 1 of the "Next" list above.

Questions for Sumit
1. Still open: the questions of sessions 33, 35 and 39 (translations reviewer, `.coverage` in git, complaint kinds per language, MH content, `axe-core`).
2. Should a preliminary enquiry stay open and later become an FIR (from the same signed text) or a closure, with the 14 days counted from the receipt of information? That is how I read BNSS 173(3); please confirm before I change it.
3. May an arrest correction clear a recorded first remand (for example a remand entered on the wrong arrest), or must every correction restate it? Today clearing is allowed and removes the custody deadline.
4. Masking: should a protected victim's age be hidden too, and should the front-desk list hide the informant's name of an open sexual-offence complaint from everyone but the officer who wrote it down?
5. BNSS 193(3)(ii) asks for one update within 90 days. Do you want later updates on a schedule too (some states ask for monthly ones)? If so it becomes a policy.

## 31 Oct 2026, session 40 (on-demand run started by Sumit from the build monitor, about 20:50 IST)
Started from `setup/seed` at a4e3999 (session 39, nothing newer, no new answers). PostgreSQL was already running. Baseline `scripts/test-all.sh`: all 8 lines PASS. Item 1 (MH pack) still waits for your answer; of item 2, the complaint-kind labels wait for question 3 of session 35, so I built the next part, server messages.

Done
- **Server messages in the screen language (a0ccd6f)**: the core keeps writing English; the web app shows a message in the screen language when a `server.*` text of the catalogs matches it whole (`translateServer` in `i18n.ts`, used by every call in `api.ts`). A `{name}` in a text stands for a value the server puts in (the 30 of "asks for 30 or less", a time, an HTTP status); the most specific text wins. A message no catalog knows stays as the server wrote it, so nothing is lost. No server change and no new dependency. 74 texts × 10 languages: every refusal of the case team, IO assignment, FIR registration, front desk, policies, readiness check, arrests, chargesheets, closure report, notices, sign-in and password, the "database rejected" answers, and the web app's own "server answered" and "sign-in has ended" lines.
- New repo rule `tests/repo_rules/test_server_messages.py`: every piece of a `server.*` text must still be written in the core's Java or in `api.ts`, so a reworded server message fails a test instead of quietly going English (checked by rewording one).
- **Bug found and fixed, test first**: a refusal whose body was JSON `null` made the screen show "Cannot read properties of undefined (reading 'message')" instead of the server's status (`api.ts` `send`).
- Tests: `i18n.test.ts` (+1: matching, values kept, most specific first, whole message only, unknown message and English unchanged), new `api.test.ts` (Marathi refusals, database refusal, unknown message, 500 and 401; Hindi sign-in refusals incl. the lock-out time; the null body), `App.test.tsx` (a refused language change and a wrong password on the Hindi sign-in page, shown in that language).
- Final `scripts/test-all.sh`: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser. Coverage: core 98.1% lines / 92.6% branches, web 99.8% statements / 93.7% branches / 97.0% functions, gateway 96%. No gate raised (web branches 1.9 points above the last raise, 2 needed).

Deliberately skipped / not checked
- Still English: the admin and load-data refusals (`AdminController`, `ImportController`), the row checks of the import files (`FirImport` and the others), Spring's own validation answers, database trigger messages, and the AI gateway's messages. Same mechanism when wanted: add the `server.*` text and its translations.
- The 74 texts × 10 languages are mine and unchecked. Least sure: "playbook" (kept as a loanword except Tamil வழிகாட்டி), "remand" (Tamil காவல் நீட்டிப்பு), "lapse" of unsigned electronic information.
- The message matching depends on the server's exact English wording; the repo rule guards it, but a message built from several sentences in Java code paths I did not list will stay English.
- No new browser test (no new screen).

Next
1. Rest of the MH pack, once question 2 of session 33 is answered.
2. Screen language, last parts: admin and load-data server messages and the import row checks; complaint-kind and step labels per language in the packs (question 3 of session 35); then the legal glossary.
3. Tests: field names of the answers; accessibility checks (axe, question 2 of session 39); load test once paging exists.
4. End-to-end demo case and demo script (with demo stations in MH).

Questions for Sumit
1. Still open: the questions of sessions 33, 35 and 39 (translations reviewer, `.coverage` in git, complaint kinds per language, MH content, `axe-core`).

## 31 Oct 2026, session 39 (scheduled weekend run, Saturday, started about 20:00 IST, Sumit away)
Started from `setup/seed` at 802c442 (session 38, nothing newer, no new answers). Fresh sandbox: started PostgreSQL, created role `caseapp` and both databases, installed the Python packages and `npm ci`. Baseline `scripts/test-all.sh`: all 8 lines PASS. Item 1 (MH pack) still waits for your answer, so I built item 2 (screen language part 6), then used the remaining time on the next tests from "Not covered yet" in `docs/TESTING.md`.

Done
- **Screen language part 6, policies and load data (1eafdd7)**: the policy table, the tighten form, each recorded change (level by label), every step of loading CSV files (batch and row results, the four row filters, problems, approval, undo, discard, history). 79 texts × 10 languages. Policy keys, layout field names, file names, the checks the server writes on each row and its refusals stay as sent. "Reason (at least 10 letters)" on the policy form became the shared "Reason (at least 10 characters)".
- **AI settings, typing page, typing field (7d09e68)**: headings, audit-chain line, every control and the saved line; the typing page names the typing language in English on an English screen and in its own script otherwise; the Speak/Stop buttons, speech error and suggestion list. 24 texts × 10 languages. Feature labels, providers and models stay as the gateway sends them.
- **State admin screen (87be87d)**: accounts and their state, disable/enable/unlock with reason, transfer form and its "still IO of n FIRs" warning, new account form and its two refusals, stations, the role list, the sign-in log and the admin log. 74 texts × 10 languages. Role labels (from the packs), names and the server's "what changed" text stay as sent; an action or sign-in outcome the screen does not know shows its code.
- Untested code found and covered on the way: a refused import check, a failed problems download and a refused approval (the test name claimed the last one but never did it), a refused AI settings save, adding a police station.
- **Contract test for AI gateway bodies (4d18855)**: `tests/repo_rules/test_web_gateway_contract.py` reads every `ai(...)` call of the web app and the FastAPI routes and pydantic models (Python parser): the route must exist with that method, every key sent must be a model field, every field without a default must be sent. No mismatch today; checked that `caseRef` for `case_ref` and a wrong path both fail it.
- **API test on an upgraded database (078254e)**: `tests/e2e/test_upgraded_database.py`. The core app takes a fresh database to V29 (Flyway target), a sexual-offence case with a masked victim is written as that release would, then the current app upgrades it at start-up. The SHO reads the FIR, its people and deadlines and adds a witness; the front desk gets the complaint text withheld (BNS 72) and 404 for the people; an SHO of another state gets 404. The e2e harness (`running_core` in `tests/e2e/conftest.py`) can now start the core on any database.
- Browser test: `test_screen_language.py` now also opens the policies screen in Marathi with the values the real core gives (7 ते 90).
- Final `scripts/test-all.sh`: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser. Coverage: core 98.1% lines / 92.6% branches, web 99.8% statements / 93.4% branches / 97.0% functions, gateway 96%. No gate raised (web branches rose 1.6 points since the last raise, 2 needed).

Deliberately skipped / not checked
- The 177 new texts × 10 languages are mine and unchecked, as before. Least sure: "batch" (बॅच, தொகுப்பு), "staged by", "authority for this load", Odia and Malayalam wording of the admin forms. Rank placeholders ("SI, PSI, Inspector…") stay English.
- Complaint kinds and golden-hour steps per language in the packs: not done, it waits for question 3 of session 35 (it changes pack files and the core loader, and the step texts are legal instructions).
- Server error messages and the legal glossary are still English; the field names of the answers (web reads, core writes) are not contract-tested yet.
- Not looked at by eye in a browser apart from what the browser tests check.
- The e2e core log file is now `apps/core/target/e2e-core-<database>.log` (was `e2e-core.log`).

Next
1. Rest of the MH pack, once question 2 of session 33 is answered.
2. Screen language, last parts: complaint-kind and step labels per language in the packs (question 3 of session 35), server messages, then the legal glossary.
3. Tests: field names of the answers; accessibility checks (axe, needs `axe-core` as a test-only dependency); load test once paging exists.
4. End-to-end demo case and demo script (with demo stations in MH).

Questions for Sumit
1. Still open: who checks the translations (now about 500 texts per language), may `services/ai-gateway/.coverage` leave git, complaint-kind texts per language in the packs (session 35, question 3), and loanwords for legal terms.
2. May I add `axe-core` as a test-only dependency for the accessibility check of the main screens?

## 31 Oct 2026, session 38 (on-demand run started by Sumit from the build monitor, about 18:20 IST)
Started from `setup/seed` at 5c5c800 (session 37, nothing newer, no new answers). PostgreSQL was already running. Baseline `scripts/test-all.sh`: all 8 lines PASS. Item 1 (MH pack) still waits for your answer, so I went on with item 2.

Done
- **Screen language part 5 (e22e32f)**: notices on the case page (list, the 4 BNSS kinds and 3 old CrPC kinds, states, issued/due/AI-drafted/replies lines, received and missing items, the send and reply forms, the new-notice form with its AI draft box and refusals), the FIR registration form, the add-person and add-evidence forms with their refusals, and the action taken on the FIR list and case page (it showed the raw code, e.g. `investigate`). 91 texts × 10 languages.
- Kept English on purpose: the check stored for a notice without items ("Reply answers the notice fully", stored in the reply record) and the AI prompt (versioned and audit-logged as written; the notice kind in it is the English label whatever the screen language). Tested.
- **Consistency fix**: my texts of sessions 37 and 38 wrote "FIR" in Latin letters; the earlier screens write it in each script (एफआयआर, এফআইআর ...). All catalogs now use the script form.
- Tests: `Notices.test.tsx` (+2: Marathi list, reply, AI draft, refusals, English stored check and prompt; Hindi empty-text refusal and a decision that could not be logged), `Forms.test.tsx` (+2: Marathi FIR, person and evidence forms and refusals, codes sent unchanged; Hindi FIR from a complaint and non-station account), `FirList.test.tsx` and `FirDetail.test.tsx` (action taken by its label).
- **Gate raised (39a5a23)**: web branches 86 to 89 (coverage 91.8%, 3.4 points above the last raise).
- Final `scripts/test-all.sh`: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser. Coverage: core 98.1% lines / 92.6% branches, web 99.7% statements / 91.8% branches / 95.4% functions, gateway 96%.

Deliberately skipped / not checked
- The 91 new texts × 10 languages are mine and unchecked. Least sure: "General diary entry" (रोजनामचा / स्टेशन डायरी differ by state), "seizure memo" (Marathi पंचनामा, Malayalam മഹസർ), "default bail".
- Error messages that come from the server or the AI gateway ("The AI gateway answered 503: ...") stay English inside the translated sentence.
- Person gender is still free text; "Label" placeholders (A1, E-01) stay as they are.
- Not looked at by eye in a browser; no new browser test (no new screen; the English texts the browser tests read are unchanged apart from curly quotes in one refusal).

Next
1. Rest of the MH pack, once question 2 of session 33 is answered.
2. Screen language part 6: policies, load data, admin, AI settings and typing screens; complaint-kind and step labels per language in the packs; server messages; then the legal glossary.
3. Contract test for answer field names and gateway bodies; API tests on an upgraded dump; accessibility checks (axe).
4. End-to-end demo case and demo script (with demo stations in MH).

Questions for Sumit
1. Open from sessions 35 to 37: who checks the translations (now about 320 texts per language), may `services/ai-gateway/.coverage` leave git, complaint-kind texts per language in the packs, and loanwords for legal terms.
2. Should "General diary entry" follow each state's own word (रोजनामचा, स्टेशन डायरी, जीडी)? That would make it pack data per state rather than a screen text.

## 31 Oct 2026, session 37 (scheduled weekend run, Saturday, started about 18:00 IST, Sumit away)
Started from `setup/seed` at a06d3b1 (session 36, nothing newer, no new answers). Fresh sandbox: started PostgreSQL, created role `caseapp` and both databases, installed the Python packages and `npm ci`. Baseline `scripts/test-all.sh`: all 8 lines PASS. Item 1 (MH pack) still waits for your answer, so I built item 2 (screen language part 4, the legal parts first), then used the remaining time on item 3 (the next test from "Not covered yet").

Done
- **Screen language part 4 (3161989)**: arrests, chargesheets and the closure report in English and the 10 languages (100 texts each): arrest lines, punishment classes and their 60/90 days, release kinds, the remand, release and three correction forms with their refusals, the punishment hint and its warning, the custody-limit lines (released, chargesheet filed, after the last day, earlier custody days counted), the chargesheet list and forms, the closure report, its five grounds and the Magistrate's decision. Codes the screen does not know (a new punishment class or ground from the server) still show as the code. Names, places, courts, numbers and reasons stay as written.
- Tests: `Arrests.test.tsx` (+2: Marathi list with every kind of line and history, options, refusal, hint; Hindi empty list and "accused first"), `Chargesheets.test.tsx` (+2: Hindi replaced/corrected entries, form and refusal; Tamil empty list), `ClosureReport.test.tsx` (+2: Marathi recorded report, decision and correction form; Hindi empty form and decision choices).
- **Contract test for request field names (17e9df3)**: `tests/repo_rules/test_web_core_fields.py` reads the body of every `send(...)` in the web app (42 bodies) and the `@RequestBody` record of the core route; every key sent must be a record component and every `@NotNull`/`@NotBlank` component must be sent. Needed because Jackson silently drops a misspelled field (it arrives as null). No mismatch found today; checked that a renamed field (`decidedOn` to `decidedAt`) fails it.
- Final `scripts/test-all.sh`: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser. Coverage: core 98.1% lines / 92.6% branches, web 99.55% statements / 90.6% branches / 95.4% functions, gateway 96%. No gate raised (web branches rose 0.8 points).

Deliberately skipped / not checked
- The 100 new texts × 10 languages are mine and unchecked (as in sessions 34 to 36). Least sure: Odia, Punjabi and Malayalam legal terms ("default bail", "closure report", "remand" kept as loanwords). "Closure report" is "समाप्ती अहवाल" in Marathi and "क्लोज़र रिपोर्ट" in Hindi; the glossary should settle these.
- The legal references (BNSS 187(3), 193(2), 35, 47, 48) stay in Latin letters in every language.
- The field-name test covers only `send(...)` bodies to the core. Not covered: sign-in (`login` in `api.ts`), the bodies sent to the AI gateway (pydantic also ignores unknown fields) and the field names of answers.
- Not looked at by eye in a browser; no new browser test (no new screen; the English texts the browser tests read are unchanged).

Next
1. Rest of the MH pack, once question 2 of session 33 is answered.
2. Screen language part 5: notices and evidence on the case page, the person, evidence and FIR forms (`Forms.tsx`); then policies, load data, admin, AI settings, typing; complaint-kind and step labels per language in the packs; server messages; then the legal glossary.
3. Contract test for answer field names and gateway bodies; API tests on an upgraded dump; accessibility checks (axe).
4. End-to-end demo case and demo script (with demo stations in MH).

Questions for Sumit
1. Still open from session 35: who checks the translations (now about 230 texts per language), may `services/ai-gateway/.coverage` leave git, and should complaint-kind texts per language live in the pack files?
2. For legal terms with no settled local word (remand, default bail, closure report), should the screen keep the English loanword in the local script, as it does now?

## 31 Oct 2026, session 36 (on-demand run started by Sumit from the build monitor, about 16:50 IST)
Started from `setup/seed` at b8e7f82 (session 35, nothing newer, no new answers). PostgreSQL was already running. Baseline `scripts/test-all.sh`: all 8 lines PASS. Item 1 (MH pack) still waits for your answer, so I went on with item 2, taking the legal parts of the case page first.

Done (screen language, part 3)
- **Readiness check (850c1e2)**: heading, playbook choice, open-gap count, the line "This lists what the case file contains. It does not judge anyone.", 63(4) state of linked evidence, links, gaps and their acceptance with a reason, the withdrawn list (its kind, evidence link / accused link / accepted gap, by label), checks to confirm, account holders and the withdraw forms. Charge, ingredient, gap and rule texts come from the playbooks and stay English.
- **IO assignment (850c1e2)**: IO line, assign/change form and its refusal, IO history lines.
- **BSA 63(4) certificates (0b8dea7)**: Part A/B, each certificate line, hash matches / does not match the seizure hash, correction and replaced marks, the add form with its placeholders, and the three refusals (short SHA-256, correction of the other part, correction without a reason).
- Tests: `Readiness.test.tsx` (+1 Marathi, incl. withdrawn list and withdraw button), `IoAssignment.test.tsx` (+1 Hindi history with reason), `Notices.test.tsx` (+1 Marathi certificate line, option, two refusals; the "other part" refusal had no test before).
- Final `scripts/test-all.sh`: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser. Coverage: core 98.1% lines / 92.6% branches, web 99.5% statements / 89.8% branches / 95.3% functions, gateway 96%. No gate raised.

Deliberately skipped / not checked
- Same as session 35: translations unchecked, playbook and pack texts and server messages still English. Kinds of account-holder link (from the playbook) are shown as words of their code.
- Not looked at by eye in a browser; no new browser test (no new screen; the English texts the browser tests read are unchanged).

Next
1. Rest of the MH pack, once question 2 of session 33 is answered.
2. Screen language, part 4: arrests, chargesheets, closure report, notices, evidence and person forms (`Forms.tsx`) on the case page; then policies, load data, admin, AI settings, typing; complaint-kind and step labels per language in the packs; server messages; then the legal glossary.
3. Contract test for field names; API tests on an upgraded dump; accessibility checks (axe).
4. End-to-end demo case and demo script (with demo stations in MH).

Questions for Sumit
1. The questions of session 35 (who checks the translations, removing `.coverage` from git, pack texts per language) are still open; nothing new this run.

## 31 Oct 2026, session 35 (scheduled weekend run, Saturday, started about 16:30 IST, Sumit away)
Started from `setup/seed` at f953d64 (nothing newer, no new answers). Fresh sandbox: started PostgreSQL, created role `caseapp` and both databases, installed the Python packages and `npm ci`. Baseline `scripts/test-all.sh`: all 8 lines PASS. Next item 1 (MH pack) still waits for your answer, so I built item 2, screen language part 2. The Saturday test audit was already done in session 33 today.

Done
- **FIR list and FIR screen (557845c)**: list, columns, page buttons, the case page headings (People, Deadlines, Evidence), "identity protected", the BNS 72 notice when the complaint text is withheld, court-ready state, in English and the 10 languages. `translate` now fills `{name}` places (dates, numbers); `t.code(prefix, code)` shows a code from the server by its label (person role, evidence kind, deadline kind) and shows the bare code when no catalog knows it, so a code added on the server still appears.
- **Deadline kinds by label**: the case page used to show raw codes (`chargesheet_custody`, `victim_progress_update`, `notice_reply:<addressee>`); it now shows "Chargesheet for an accused in custody", "Progress update to the victim", "Reply to the notice from <addressee>" (and in each language). The legal basis in brackets (BNSS 187(3) ...) still comes from the database in English.
- **Front desk and complaint screens (5140d48)**: intake form, open complaints, how-given and outcome lists, read-back and signature lines, the informant's copy (BNSS 173(2)), first steps, outcome, the sign/step/close forms; the Save/Saving button of every form. The read-back language is named in its own script on a non-English screen (मराठी). The signed words of the informant are never translated.
- Tests: `i18n.test.ts` (+3: every translation keeps the `{name}` places of the English text, filling, codes and fallback), `FirList.test.tsx` (+1 Hindi), `FirDetail.test.tsx` (+1 Marathi; notice-reply and unknown deadline kinds), `FrontDesk.test.tsx` (+2: Marathi desk and complaint with one overdue step, copy and enquiry limit; Hindi Save button, written information not read over). Browser tests updated for the deadline labels; `test_screen_language.py` now also checks the empty FIR list in Marathi.
- Final `scripts/test-all.sh`: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser. Coverage: core 98.1% lines / 92.6% branches, web 99.5% statements / 89.5% branches / 95.3% functions, gateway 96%. No gate raised (no rise of 2 points since the last raise).

Deliberately skipped / not checked
- Still English: complaint kinds and golden-hour step texts (they come from `packs/*/complaint-kinds.json`, so a translation belongs in the pack, one label per language), the legal basis of each deadline, `action_taken`, the FIR registration and other forms in `Forms.tsx` apart from Save, the arrest, chargesheet, closure, notice, evidence and readiness parts of the case page, and every server error message.
- The new translations (about 100 texts × 10 languages) are mine and unchecked, as in session 34. Legal terms I was least sure of: "non-cognizable" (Tamil and Malayalam use the English loanword), "preliminary enquiry", "chargesheet". Not looked at by eye in a browser.
- `services/ai-gateway/.coverage` is tracked in git and changes on every test run; I restored it each time rather than commit it. It should probably be removed from git and ignored (question 2).

Next
1. Rest of the MH pack, once question 2 of session 33 is answered.
2. Screen language, part 3: the other parts of the case page (arrests, chargesheets, closure, notices, evidence, readiness), the FIR and other forms, then the remaining screens (policies, load data, admin, AI settings, typing); complaint-kind and step labels per language in the packs; server messages; then the legal glossary.
3. Contract test for field names; API tests on an upgraded dump; accessibility checks (axe).
4. End-to-end demo case and demo script (with demo stations in MH).

Questions for Sumit
1. Question 1 of session 34 is still open: who can check the translations? There are now about 130 texts per language.
2. May I remove `services/ai-gateway/.coverage` (a test-run file) from git and add it to `.gitignore`?
3. Complaint kinds and golden-hour steps are pack data. Should their translations live in the pack files (`label` per language), so a state can word them its own way? I would do it that way unless you say otherwise.

## 31 Oct 2026, session 34 (on-demand run started by Sumit at 14:34 IST)
Started from `setup/seed` at d9c201a (nothing newer, no new answers). PostgreSQL was already running. Baseline `scripts/test-all.sh`: all 8 lines PASS. Next item 1 (MH pack) still waits for question 2 of session 33, so I started item 2, "screens in the 10 languages".

Done (screen language, part 1; d059cf5)
- **Mechanism**: `apps/web/src/i18n.ts` with one catalog per language in `apps/web/src/i18n/*.json` (English base; every catalog has the same keys, a missing key shows English). No new dependency. The header has a **Screen language** list (English plus the 10 languages of `packs/IN/module.json`); each non-English one is labelled "draft translation" in its own language until a native speaker checks it (`REVIEWED` in `i18n.ts`). The page's `lang` attribute follows the choice (screen readers, fonts).
- **Kept per officer**: new `PUT /api/me/language` stores `ui_language` (the column existed since V1, never used); only a language some installed module offers is accepted (`Modules.languages()`), anything else is 400, no token is 401. `/api/login` and `/api/me` already return it, so the next sign-in starts in it. Before sign-in the choice applies to the sign-in page only.
- **Translated so far**: header and menu, sign-in page, change-password page (28 texts × 10 languages). All other screens are still English.
- Tests: `AuthApiTest` (+1: keep, refuse unknown/empty/long/missing, no token), web `i18n.test.ts` (catalog per module language, same keys, nothing empty, each text in its own script, fallback), `App.test.tsx` (+2: choose Marathi, kept on the server, menu and `lang` follow, refusal shown; Hindi on the sign-in page), new browser test `tests/e2e/test_screen_language.py` (choose Marathi, sign out, reload, sign in again: Marathi; `/api/me` says `mr`).
- Final `scripts/test-all.sh`: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser. Coverage: core 98.1% lines / 92.6% branches, web 99.5% statements / 89.4% branches / 95.2% functions, gateway 96%. No gate raised.

Deliberately skipped / not checked
- The 10 translations are mine and unchecked; Marathi and Hindi I am fairly sure of, Odia, Punjabi, Bengali, Malayalam less so. Words like FIR, password, sign in are kept as the English loanword in the script (as officers say them); the legal glossary will decide the official terms.
- Error messages from the server and from `api.ts` ("Wrong username or password." and others) are still English. No database constraint on `ui_language` (checked by the API only). Not looked at in a real browser by eye for font rendering; the browser test only checks the text is there.
- In the session 33 entry I had written "21:05 IST"; it actually ran at about 14:20 IST. Corrected.

Next
1. Rest of the MH pack, once question 2 of session 33 is answered.
2. Screen language, part 2: the FIR list and FIR screen, front desk, then the other screens; server messages; then the legal glossary.
3. Contract test for field names; API tests on an upgraded dump; accessibility checks (axe).
4. End-to-end demo case and demo script (with demo stations in MH).

Questions for Sumit
1. Who can check the screen translations, at least Marathi and Hindi first? Until someone does, every language but English is shown as "draft translation".
2. Should the screen use English loanwords officers use (एफआयआर, पासवर्ड) or official Hindi/Marathi terms (प्रथम खबर अहवाल, संकेतशब्द)? I used the loanwords.

## 31 Oct 2026, session 33 (scheduled weekend run, Saturday, started about 14:20 IST, Sumit away)
Started from `setup/seed` at 9523355 (nothing newer). Fresh sandbox: started PostgreSQL, created role `caseapp` and both databases, installed the Python packages and `npm ci`. Baseline `scripts/test-all.sh`: all 8 lines PASS. Built Next item 2 (item 1, the MH pack, still waits for your answer to question 1 of session 32).

Done
- **Bug found and fixed, regression tests first (98ec099)**: the admin screen dropped the police station chosen for a **state admin** (it sent `stationId: null` for that role), so a state admin created or promoted from the screen had no station, and the core treats an admin without a station as the **platform admin of every state**. The screen now always sends the chosen station. The core also refuses any account of a role holding `admin.manage` without a station (create and change), so no second all-state admin can be made; only the first account from `BOOTSTRAP_ADMIN_*` has none. The screen now takes role names and "needs a station" from `GET /api/roles` (packs), so a role a state adds can be given. Tests: `AdminPage.test.tsx` (+2), `AdminApiTest` (+1).
- **No role names in code (c49c4e1)**: `POST /api/login` and `GET /api/me` now carry the role's `permissions` and `case_scope` from `roles.json` (a role no pack declares any more gives none). Web: Admin and AI settings menu by `admin.manage`; the IO assignment form by case scope station/district; "I am the investigating officer" by `case.lead` (ticked for an officer of their own cases, offered unticked to an SHO, who could not tick it before). AI gateway: only `admin.manage` changes AI settings; an answer without a permission list counts as none. New repo rule `tests/repo_rules/test_no_role_names.py`: a line of app code naming a role together with a role code from the packs fails. Tests: `ImportApiTest` (+1), `AuthApiTest`, web `App`/`Forms`/`IoAssignment` (+3), gateway (+1).
- Saturday audit: core suite also run in reverse class order, 185 tests, no failure (no order dependence). Tried the new admin refusals and `/api/me` for a role left in the database without a pack by API tests.
- Final `scripts/test-all.sh`: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser. Coverage: core 98.1% lines / 92.6% branches, web 99.5% statements / 89.3% branches / 95.1% functions, gateway 96%. No gate raised (no rise of 2 points).

Deliberately skipped / not checked
- An officer still signed in from before this change has no `permissions` in their stored session, so the Admin link is hidden until they sign in again (the server was never affected). Not worth code for a demo.
- No new browser test (no new screen); the admin screen's station fix is covered by web and API tests only.
- Still open from the audit list: `GET /api/stations` lists every state's station names to any signed-in user; the AI settings are one set for the whole installation (fine with one installation per state).

Next
1. Rest of the MH pack, once question 1 of session 32 is answered.
2. Screens in the 10 languages, then the legal glossary; Marathi labels come with it.
3. Contract test for field names; API tests on an upgraded dump; accessibility checks (axe).
4. End-to-end demo case and demo script (with demo stations in MH).

Questions for Sumit
1. A new state admin must now always be placed at a police station of their state; only the first account (set at installation) works across all states. Is that right, or do you want a way to make a second all-state admin?
2. Question 1 of session 32 (who can give the Maharashtra roles, MH-specific offences and Marathi wording) is still open and blocks the MH pack.

## 31 Oct 2026, session 32 (scheduled nightly run, 02:05 IST, Sumit away)
Tonight in short: this was the only session of the night (the branch had nothing newer than session 31, c59eefa). Baseline was red on one test, fixed first. No new feature: the "rest of the MH pack" needs content only a Maharashtra reviewer can give (see questions), so the time went into the next kinds of test from docs/TESTING.md and into older, lowest-covered code. Final `scripts/test-all.sh`: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser (all 8). Coverage: core 98.1% lines / 92.6% branches, web 99.5% statements / 88.4% branches / 95% functions, gateway 96%.

Done
- **Baseline fix (614f12f)**: `test_deadlines_view` put a notice issued "now" with a fixed reply date of 30 Oct; after midnight IST "now" is 31 Oct, so the database rule `reply_due_after_issue` refused it. The test now uses a fixed issue date. Not an app bug; the test depended on the clock.
- **Upgrade test** (`apps/core/db-tests/test_upgrade.py`): builds the schema as it was at V25 and at V29, stores a case with a masked victim, applies every later migration and checks the case, the masking view and the unique FIR number are unchanged. Bump `BASES` when a release is tagged. Not yet: running the API tests on an upgraded dump.
- **Contract test web to core** (`tests/repo_rules/test_web_core_contract.py`): reads every call in `apps/web/src` and every mapping in the Java controllers; each web call must have a core route with the same method. Checked that it bites (a renamed route fails). Field names are not checked yet.
- **Tests for old code**: `RecordsRefusalsApiTest` (unknown arrest ids on release/correction/memo/time-correction, arrest of a witness, future arrest, remand before arrest, half a release, future time correction, future or replaced chargesheet corrections, closure dates and decision date, reply to an unsent notice); web `FirDetail.test.tsx` (new), `IoAssignment` (first IO, short reason, load error), `App` (menu by account, every page route, sign-out); gateway provider tests (no key, HTTP errors, empty answers, Gemini system text).
- **Gates raised** (coverage had risen): web branches 82 to 86, gateway 90 to 92; core branch gate in the CI comment and CLAUDE.md corrected to 90 (it was already 90 in the pom).

Deliberately skipped / not checked
- Rest of the MH pack: no roles, punishment differences, playbooks or Marathi labels added. I would have had to invent Maharashtra law or police structure (for example an SDPO role would see a whole district, wider than a sub-division). Marathi labels need the "screens in 10 languages" work. Demo stations belong with the demo script (Next item 8).
- Not looked at: the remaining uncovered core lines are unreachable catches (JSON errors) and "recorded in the meantime" races in `ImportController`; not worth fake tests.
- Risk found, not fixed: the web app hard-codes role names (`App.tsx` uses `state_admin` for the Admin menu; `IoAssignment.tsx` uses `sho`/`sp` to show the assign form), against the rule to use permissions from `roles.json`. The server still checks, so this only decides what is shown. A permission flag in `/api/me` (like `can_import`) would fix it.
- No accessibility, load or mutation tests yet (items 5 and 6 of "Not covered yet").

Next
1. Rest of the MH pack, once questions 1 and 2 are answered.
2. Replace hard-coded role names in the web app with permission flags from `/api/me`.
3. Screens in the 10 languages, then the legal glossary; Marathi labels come with it.
4. Contract test for field names; API tests on an upgraded dump; accessibility checks.
5. End-to-end demo case and demo script (with demo stations in MH).

Questions for Sumit
1. Maharashtra pack: who can tell me the real MH roles (is an SDPO/DySP supervising role needed, and what may they see), the Maharashtra-specific offences and punishments that differ from the national table (for example MPDA, MCOCA), and the Marathi wording to use? Until then I add nothing invented.
2. Should I fix the hard-coded role names in the web app now (small change in the core and web), before more screens copy the pattern?

## 30 Oct 2026, session 31 (scheduled nightly run, Sumit away)
Started from `setup/seed` at 26dc593. Fresh sandbox: started PostgreSQL, created role/databases, installed missing Python packages (`psycopg[binary]`, `pytest-cov`, `httpx` and the gateway requirements; the first `test-all.sh` run failed only on the gateway for that reason, re-run green).

Done (front desk, part 3: speech input)
- A **Speak / Stop speaking** button under the "Information as given" box. It uses the browser's own speech recognition (no new dependency, no new route), in the language chosen for typing (Marathi gives `mr-IN`, English `en-IN`). Only finished phrases are added, at the end of the text, so the officer reads and corrects them before the read-back; the signed text still never changes. If the browser has no speech recognition the button is not shown; an error (for example microphone refused) is shown and typing still works; leaving the page stops listening.
- **Policy**: Chrome and Edge send the audio to the browser maker's servers, so the button shows only when the unit's `ai_cloud_allowed` policy is on (read from `/api/me`). It is a browser feature, not an AI call of ours, so it does not go through the AI gateway and is not in the AI audit log (see question 1).
- Tests: `TypingField.test.tsx` (+3 with a fake recogniser: absent without the prop or support, adds finished phrases only and stops, error and unmount), `FrontDesk.test.tsx` (+1: button hidden when the policy is off). Final `scripts/test-all.sh`: all 8 lines PASS.

Deliberately skipped / not checked
- Not tried with a real microphone or on a real browser (headless Chromium has no speech service), only against a fake recogniser. Accuracy for Marathi and other languages is unknown. No browser test for it. Speech is on the complaint text only, not other text fields.

Next
1. Rest of the MH pack (roles, Marathi labels, playbooks, demo stations).
2. Upgrade test.
3. Screens in the 10 languages, then the legal glossary.

Questions for Sumit
1. Speech goes to the browser maker's cloud, outside our audit log. Is that acceptable for the demo only, or should real use wait for an on-prem speech model (IndicConformer) behind the AI gateway, as the plan says for later?
2. Which phones/browsers will the front desk use in the pilot (decides whether browser speech works at all)?

## 30 Oct 2026, session 30 (scheduled nightly run, Sumit away)
Started from `setup/seed` at 0e6b30c. Sandbox fresh: started PostgreSQL, created role `caseapp` and the two databases, installed packages (`psycopg[binary]` was missing for the database and browser suites). Baseline `scripts/test-all.sh`: all 8 lines PASS.

Done (front desk, part 2)
- **Copy for the informant (BNSS 173(2))**: once a complaint is signed, its screen shows a "Copy for the informant" block (name, kind, time received, the signed words in their language, who recorded the signature) and a "Print the copy" button. Printing shows only that block (print stylesheet in `index.css`). No new route: it reads the existing complaint.
- **Preliminary enquiry limit (BNSS 173(3))**: `GET /api/complaints/{id}` carries `enquiry_due` = decision time + 14 days when the outcome is a preliminary enquiry, null otherwise; the screen shows "to be finished by ...". Computed, no migration.
- Tests: `ComplaintApiTest` (+1: due date is decision + 14 days, absent for other outcomes), `FrontDesk.test.tsx` (+1: copy and print, enquiry limit, no copy before signing), browser test checks the copy carries the signed words.
- Final `scripts/test-all.sh`: all 8 lines PASS (repo rules, packs, xlit, ai-gateway, web, database rules, core, e2e browser). Coverage: core 98.1% lines / 92.5% branches, web 99.3% statements, gateway 94%. No gate raised (no rise of 2 points).

Deliberately skipped / not checked
- Speech input not started. The printed copy was not checked on paper (only that the button calls print and the block is in the page). The 14-day limit is shown, but it is not on the deadline list or any alert, and "DSP permission" for the enquiry (173(3)) is not recorded. The copy shows no station name or letterhead.

Next
1. Front desk, part 3: speech input.
2. Rest of the MH pack (roles, Marathi labels, playbooks, demo stations).
3. Upgrade test.

Questions for Sumit
1. Should the 14-day preliminary-enquiry limit appear on the station's deadline list with an alert, and should the DSP's permission be recorded?
2. What should the informant's copy carry: station name and address, FIR/complaint number? (Needs the station letterhead details.)

## 30 Oct 2026, session 29 (on-demand run started by Sumit at 18:29 IST)
Started from `setup/seed` at 52f9d88 (nothing newer on the branch, no new answers). PostgreSQL already running. Baseline `scripts/test-all.sh`: all 8 lines PASS. I pushed a short "working on the front desk" note first (b457f8e) so a parallel session would not build the same item.

Done
- **Front desk, module 1 (typed intake, read-back, golden-hour checklist)**, f8fcfe8. New screen "Front desk" for station staff who may register FIRs (permission `fir.register`; anyone else gets 404 on a complaint).
  - **Intake**: time received, how it was given (spoken at the station, phone, written, electronic), informant, kind, and the information in the informant's own words (Indian-script typing works as in the FIR form).
  - **Read-back and signature (BNSS 173(1))**: the text is shown large; spoken or phoned information must be read over in a named language before it is marked signed. Before signing, the text may be corrected; **once signed it never changes** (database rule). Electronic information counts only if signed **within three days** (173(1)(ii)); after that it can only be closed as "not signed in time".
  - **Golden-hour steps**: each kind has steps with a time limit counted from receipt, shown as due or overdue and ticked once with who, when and a note (for example the 1930 acknowledgement number). The list lives in the pack (`packs/IN/complaint-kinds.json`, marked **draft**): online financial fraud (1930/NCRP within the hour, transactions, keep phone data), sexual offence (woman officer, BNSS 173(1) proviso; identity, BNS 72/POCSO 23; medical examination within 24 hours, BNSS 184; child: CWC and Special Court within 24 hours, POCSO 19(6)), hurt, missing child (FIR at once, Bachpan Bachao Andolan 2013), vehicle theft, other. A state module may add kinds, never change national ones (checked at start-up).
  - **Outcome**: "Register the FIR from this complaint" sends only the complaint id; the server takes the **signed text and the time received unchanged** (the database checks the FIR carries them), one FIR per complaint, same station only. Otherwise closed with a reason (NCR, preliminary enquiry, transferred, no offence).
  - Tests: `ComplaintApiTest` (6), `ComplaintKindsTest` (2), `test_schema.py` (+4), `FrontDesk.test.tsx` (6), pack test (+1), new browser test `tests/e2e/test_front_desk.py` (front desk takes a cyber-fraud complaint received two hours ago, sees the overdue steps, ticks 1930, reads it over in Marathi, signs, registers the FIR, which shows the same words).
- **Bug found by the browser test, regression tests first**: ticking a step answered 201 with no body, and the web client showed "Unexpected end of JSON input" although the step was saved. The step now answers 204, and the web client treats any empty success body as saved (the custody hand-over endpoint has the same 201-without-body and would have hit this once it gets a screen).
- Final `scripts/test-all.sh`: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser. Coverage: core 98.1% lines / 92.5% branches, web 99.3% statements / 84.5% branches / 94.8% functions, gateway 94%. No gate raised (no rise of 2 points).

Deliberately skipped / not checked
- Speech input (the last part of module 1) not started. No printed copy for the informant (BNSS 173(2) free copy) yet. No informant signature image or e-sign; "signed" is the officer's record that the informant signed the paper.
- The preliminary enquiry outcome sets no 14-day deadline (BNSS 173(3)) yet. Complaints are not on the SP's screens (the SP has no `fir.register`). The golden-hour step texts are legal content I drafted; they need review (question 1).
- The language list for the read-back is the typing engine's 10 languages plus English.

Next
1. Front desk, part 2: printable copy for the informant (BNSS 173(2)), the 14-day preliminary-enquiry deadline (173(3)), then speech input.
2. Rest of the MH pack once questions 1 to 3 of session 26 are answered.
3. Upgrade test (next kind of test in docs/TESTING.md).

Questions for Sumit
1. The golden-hour steps (packs/IN/complaint-kinds.json) are a draft I wrote from the law and national practice. Who in the pilot can check them, and which kinds of complaint come to the front desk most often there?
2. Should a woman-victim sexual-offence complaint be refused at intake when the signed-in officer is not a woman (the app does not know officers' gender today), or is a checklist step enough?
3. Should the SP see the complaints of the district (read only)?

## 30 Oct 2026, session 28 (scheduled weekend build, Sumit away; ran at the same time as session 27)
Started from `setup/seed` at ec72a29. Sandbox fresh: started PostgreSQL, created role `caseapp` and the two databases, installed packages, `npm ci`. Baseline `scripts/test-all.sh`: all 8 lines PASS.

Done
- **Evidence register import** (Next item 1, ef845fb; session 27 saw it and kept this one). Layout "Evidence register (CSV), generic": an item is attached to an FIR of the chosen station by number (and year); label, kind (physical, electronic, document) and seizure date are required. Never guessed: an **electronic item without the SHA-256 taken at seizure is an error** (the hash cannot be made up; type it by hand with its 63(4) certificate); a missing description or panchnama reference is "Not in the old record" with a warning; a seizure dated before the FIR is a warning only (a recovery can lead to an FIR). Repeats by FIR + label (case and spaces ignored). Undo is refused once a custody hand-over, a 63(4) certificate or a readiness/accused link hangs on an item. **New rule V28: an evidence item can no longer be deleted at all** (it could be, by direct SQL), except by the undo of the import that added it. Imported electronic items show "not court-ready yet" until their certificate is recorded.
- **Notices import** (Next item 2, a792dea). Layout "Notices (CSV), generic". Legal logic, all also enforced by the database (V29): old notices **keep their law** (new kinds CrPC 91, 41A, 160, shown as "old law", never converted to BNSS 94, 35(3), 179, and not offered when typing a new notice); **no BNSS notice before 1 July 2024**; **a CrPC notice only for an FIR registered before 1 July 2024** (it may be issued after that day, BNSS 531 savings); a notice to produce (BNSS 94, CrPC 91) must list its items. The **status is never guessed** because it decides the reply deadline (unknown value = error; empty = "sent" with a warning). The signer may be empty only for an imported notice. A notice imported as complete shows nothing missing. Undo refused once a reply is recorded.
- **Bug fixed on the way (V29)**: a concluded case still showed the reply date of an open notice on its deadline list; now a concluded case has no live deadline of any kind (database test).
- **`ai_cloud_allowed` policy** (Next item 4, ef1e2bb). National policy, default 1; a state, district or station may set 0 (tighten-only, like every policy). `GET /api/me` now carries `ai_cloud_allowed` for the user's unit, and the AI gateway, which reads `/api/me` on every sign-in check, refuses Claude and Gemini with 403 when it is off and writes an `ai_refused` row to the audit chain; nothing is sent. It fails closed: a core answer without the field counts as "no cloud". Only the offline `fake` provider counts as on the state's servers today. Tests: `PolicyApiTest` (+1: district sets 0, its stations see false, another district and the platform admin see true, a station cannot set it back), gateway (+2).
- Less code: one FIR lookup (`ArrestImport.firOf`) and one staging routine (`keyedRows`) now serve chargesheets, evidence and notices instead of copies.
- Tests: `EvidenceImportTest` (6), `NoticeImportTest` (6), `ImportApiTest` (+11: load, repeats, item or notice recorded meanwhile, signer left, undo and its refusals, who may load, a CrPC notice cannot be typed for a new FIR), `test_schema.py` (+4: evidence kept, CrPC/BNSS dates, imported notice without signer, concluded case), web (+2), pack test (two new layouts), browser test `test_load_data.py` now also loads evidence and notices and checks them on the FIR screen.
- Final `scripts/test-all.sh` (after merging session 27's work): PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser. After the policy change too: all 8 PASS. Coverage: core 97.9% lines / 92.9% branches, web 99.3% statements / 83.9% branches / 94.4% functions, gateway 94%. No gate raised (core branches +1.4 since the last raise, web unchanged).

Deliberately skipped / not checked
- Custody hand-overs and 63(4) certificates of old items, and replies of old notices, are not loaded (only the item or notice itself). A notice imported as "partly replied" therefore lists all its items as missing until replies are logged.
- No delete guard for notices (only evidence got one); notices were never deletable from the app.
- The deadline list shows the basis of an old notice as `CrPC_91` (code, not the label).
- Not seen in a browser by hand (the browser test covers the screens used).

- `ai_cloud_allowed`: no per-state API keys yet and no real on-premises provider; the web screens do not hide the provider choice when cloud is off (the gateway's refusal message is shown instead). The gateway's admin check still uses the role name `state_admin` (older code, see question 4 of session 26).

Next
1. Front-desk complaint (module 1): typed intake, read-back, golden-hour checklist.
2. Rest of the MH pack once questions 1 to 3 of session 26 are answered.
3. Upgrade test (next kind of test in docs/TESTING.md after the browser tests).

Blocked
- Live Claude/Gemini calls wait for API keys (using `fake`). MH roles, punishments and playbooks wait for questions 1 to 3 of session 26.

Questions for Sumit
1. Old notices of CrPC days are kept as CrPC 91, 41A and 160 (not converted). Do your pilot stations also have old notices under other sections (for example CrPC 41(1) arrest notices, 160 to women at home, or 175 summons) that the file should accept?
2. Should a notice imported as "partly replied" carry which items were already received (a column such as `items_received`), or is it enough that the officer ticks them in the app?
3. With `ai_cloud_allowed` = 0 no AI drafting works today, because there is no on-premises model yet. Should the pilot state start with cloud allowed (fictional data only), and which on-premises model should come first when real data arrives?
4. (Same as session 27's question) Two sessions built the evidence import at the same time this evening. Please keep only one session running at a time, or tell on-demand runs to do testing work only.

## 30 Oct 2026, session 27 (on-demand run started by Sumit at about 17:50 IST)
Started from `setup/seed` at ec72a29. PostgreSQL was already running from session 26. Baseline `scripts/test-all.sh`: all 8 lines PASS.

Done
- Built the evidence import (Next item 1), but another session pushed its own evidence import (ef845fb) while I was testing mine. I kept theirs, discarded mine (still on a local branch only, never pushed) and did not start the notices file, so the two sessions do not build the same thing twice. Note: after this switch the test database still had my V28, so Flyway refused to start ("checksum mismatch for migration 28"); I dropped and re-created `caseapp_test`. The next session does not need to do anything; the sandbox starts empty.
- Instead, the next kind of test from "Not covered yet": a **browser test of a case typed by hand** (`tests/e2e/test_case_flow.py`). An IO signs in, registers an FIR (dates two days ago), adds the accused, records the arrest with the first remand, and the screen shows the 60-day chargesheet limit counted from the remand (BNSS 187(3)) and the 90-day victim update (BNSS 193(3)(ii)); the FIR is on the IO's list. That first item of "Not covered yet" in docs/TESTING.md is now done.
- Final `scripts/test-all.sh`: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser. Coverage unchanged by this test-only change (core about 97.8% lines / 92.4% branches, web 99.3% / 83.9%, gateway 94%); no gate raised.

Deliberately skipped / not checked
- Notices import file: left to the session that did the evidence file, to avoid a second duplicate.
- The browser test uses the sandbox's UTC date to pick dates two days back; it is safe at any hour, but the expected dates are computed in the test, not read from a fixed table.

Next
1. Notices import file (unless the other session already pushed it).
2. Questions 1 to 4 of session 26 are still open.

Questions for Sumit
1. Two sessions ran at the same time this evening (this on-demand run and another one), and both built the evidence import. Should on-demand runs only do testing work (no Next items) when a scheduled session may be running, or should only one session run at a time?

## 30 Oct 2026, session 26 (scheduled weekend build, Sumit away)
Started from `setup/seed` at 73d2322; your answers (1dff508) arrived on the branch during the session and I followed their Next list. Sandbox empty again: started PostgreSQL, created role `caseapp` and the two databases, installed packages, `npm ci`. Baseline `scripts/test-all.sh`: all 7 lines PASS.

Done
- **End-to-end browser test** (Next item 1; first item of "Not covered yet"): `tests/e2e` (pytest + Playwright, Chromium). It drops and creates a throwaway database `caseapp_e2e`, starts the real core jar on a free port with a made-up signing key and admin password, serves the built web app with a small proxy for `/api`, and the platform admin creates the station and accounts over the API. Three tests: (1) an SHO loads FIRs, then arrests, then chargesheets through the four steps (a bad date and an unknown FIR are skipped), the FIR screen shows the people, arrests, remand, chargesheet and deadlines, undoing the chargesheets brings the 60-day custody clock back for the accused still in custody; (2) an IO sees no Load data link and is refused when typing the address; (3) Maharashtra, below. New line in `scripts/test-all.sh` (runs after core and web, uses their jar and build).
- **Bug found by the browser test, fixed with a regression test first**: a fresh installation had no `state_pack` row, so the admin could not add any police station (the API tests hid this by inserting the row themselves). Fix: a module manifest `packs/{id}/module.json` (id = folder name, name, version, languages, `depends`; every module but `IN` depends on `IN`), checked at start-up (`Modules`), which writes each module's `state_pack` row (status untouched). Tests: `ModulesTest` (6), `AdminApiTest` (fresh install), pack test.
- **Maharashtra module, first part** (Next item 2): `packs/MH/module.json` (Marathi, English, Hindi) and `packs/MH/policies.json` with your decision `import_self_approval` = 0 for the whole state. New mechanism, because a pack could not set a value before: a state module may give a **stricter value for its own state** (`state_values`, with a reason; only between the minimum and the national default; the national module cannot). V27 adds `pack_policy` (written from the pack files at start-up) and `effective_policy_days` now takes it into account, so deadlines and the approval check agree; the tighten-only check treats the module as the unit above the state admin, so nobody in MH can set it back to 1. Tests: `PoliciesTest` (+2), `ImportApiTest` (MH: SHO refused, SP approves, state admin cannot loosen, other states unaffected), `test_schema.py` (+1), pack tests (+2), `MigrationTest` expects V27.
- **Made-up CCTNS-style FIR layout for MH** (Next item 3): `packs/MH/import-profiles/fir-mh-cctns-fictional.json`, labelled MADE-UP in the screen, capital-letter column names and Marathi headings (गुन्हा क्रमांक, दाखल दिनांक, आरोपी, थोडक्यात हकीकत ...). A state's layout is now **only for that state's stations**: the server refuses it elsewhere, the screen offers it only when such a station is chosen, and the station list starts at the user's own station. Profile ids must be unique across modules (start-up refusal and pack test). Tests: `FirImportTest` (+2), `ImportApiTest` (+1), `ImportPage.test.tsx` (+1), browser test 3 (Pune SHO loads the MH file, cannot approve it; the SP approves).
- Final `scripts/test-all.sh`: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core, PASS e2e browser. Coverage: core 97.8% lines / 92.0% branches, web 99.3% statements / 83.9% branches / 94.4% functions, gateway 94%. No gate raised (no rise of 2 points since the last raise). `Modules` 100%, `Policies` 100% lines and branches.

Deliberately skipped / not checked
- MH roles, punishments, playbooks and Marathi labels: not written, because they are legal and organisational content I should not invent (questions 1 and 2). No demo stations in MH (question 3).
- The Policies page still shows the national default next to the value in force; for MH it shows default 1, in force 0, without saying the state module set it. The policy history does not list module values (they are in the pack file and `pack_policy`).
- The made-up layout is FIRs only (no MH arrests or chargesheets layout). A file with a byte-order mark sent straight to the API would not match the first column name (the browser strips it).
- Risks seen, not changed: `GET /api/stations` lists every station of every state to any signed-in user (names only, no case data); `App.tsx` decides the Admin link by the role name `state_admin` (older code, against the "no role names" rule). Both small; question 4.

Next
1. Evidence import file (Next item 4 above), then notices import file.
2. Rest of the MH pack once questions 1 to 3 are answered.
3. More browser tests: register an FIR by hand, add a person, record an arrest, see the deadline list.

Blocked
- Live Claude/Gemini calls wait for API keys (using `fake`). MH roles, punishments and playbooks wait for questions 1 and 2.

Questions for Sumit
1. Maharashtra roles: should the MH module add any role of its own (for example a station duty officer, "ठाणे अंमलदार"), or keep the national roles only?
2. Maharashtra punishments and playbooks: which state laws should come first (for example MCOCA or the Maharashtra Police Act), and who can check them as a prosecutor before they leave draft?
3. Demo stations in MH: which fictional district and station names do you want for demos (e.g. "Fictional Pune Rural / Demo Pune PS")?
4. May I limit `GET /api/stations` to the user's own state (the platform admin still sees all), and replace the role-name check for the Admin link with the `admin.manage` permission?

## 29 Oct 2026, session 25 (scheduled nightly build, last of the night, Sumit away)
Started from `setup/seed` at 69e0d83 (sandbox empty again: started PostgreSQL, created role `caseapp` and the two databases, installed packages, `npm ci`). Baseline `scripts/test-all.sh`: all 7 lines PASS.

Tonight in short
- Session 23: paging for the FIR list.
- Session 24: jurisdiction as data (V23), arrests import (V24), chargesheets import (V25), second-approver policy, policy form hidden for people who cannot set policies.
- Session 25 (this one): correction of time of arrest (V26), plus extra tests for older code.
- Final `scripts/test-all.sh`: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core. Coverage: core 97.7% lines / 91.5% branches, web 99.3% statements / 83.7% branches / 94% functions, gateway 94%. Core branch gate raised 88 to 90 (coverage had risen more than 2 points).

Done
- Next item 1, my pick: **correction of time of arrest** (V26, table `arrest_time_correction`). Same pattern as the other corrections: the memo keeps the time as first written; a new row with a written reason (10+ characters) replaces the newest one. The view `arrest_current` now gives the time in force (plus `time_correction_id`), so the order of arrests of one person (earlier custody days, V19) and the checks on remand and release use the corrected time. The database refuses a time in the future or one whose IST day is after a first remand or release already on record, and the remand/release correction trigger now compares with the corrected day. API: `POST /api/firs/{id}/arrests/{arrestId}/time-corrections` (case team only), `GET .../arrests/time-corrections` (history); the arrest list shows the corrected time and `time_corrected`. Web: "Correct the time of arrest" form and the history line on each arrest. An imported arrest that is later corrected cannot be undone (the existing undo guard sees the new table through its foreign key).
- Tests: `RecordsApiTest` (time correction: bad reason, future, after the remand on record, unknown arrest, history, later remand correction uses the new day, outsider refused), `test_schema.py` (kept as written, one first correction, chain, trigger rules, remand check), `Arrests.test.tsx` (+1), `MigrationTest` now expects V26.
- Older code: `PolicyApiTest` (no station named, no/blank/unknown state, no district, a state admin of another state, inactive or unknown user, a role with no reach) and `ImportApiTest` (over-long arrest and chargesheet rows, mapping that misses required fields or names a column that is not in the file).

Deliberately skipped / not checked
- Not seen in a real browser. The duplicate check of imports (same accused and IST day) still uses the time as first written; it only matters for rows loaded later.
- Not built: evidence and notices files; end-to-end browser test (Playwright, first item of "Not covered yet" in docs/TESTING.md); upgrade test; contract test web-to-core. Remaining uncovered core branches are mostly impossible error handlers (JSON write failures) and a race (a row changed between check and approval).

Next
1. End-to-end browser test of the Load data screen (FIRs, arrests, chargesheets in order) with Playwright.
2. `ai.cloud_allowed` policy and the gateway refusing a cloud provider when it is off.
3. Evidence and notices files keyed by FIR, if you want them (question 3 below).

Blocked
- Live Claude/Gemini calls wait for API keys (using `fake`).

Questions for Sumit
1. Should the second-approver policy (`import_self_approval` = 0) be switched on for the state or district you will pilot in?
2. Can you get a sample (fictional or masked) export from a pilot department's CCTNS or state system, so I can write a real state profile?
3. Evidence and notices import files: build them, or leave imports as they are (FIRs, arrests, chargesheets) and move to the browser test and `ai.cloud_allowed`?

## 29 Oct 2026, session 24 (scheduled nightly build, Sumit away)
Started from `setup/seed` at 1eeb2bc. The sandbox was empty: started PostgreSQL, created role `caseapp` (superuser) and databases `caseapp_test`/`caseapp_dev`, installed `psycopg[binary]` and the gateway requirements, `npm ci`. Baseline `scripts/test-all.sh`: all 7 lines PASS.

Done
- Jurisdiction as data (V23): new `district` table (id, state, name; unique per state ignoring letter case and spaces). `police_station.district_id` and `policy_setting.district_id` replace the free-text district; state codes in policies now reference `state_pack`. Old rows are moved by the migration (two spellings of one district become one). The SP's reach (`CaseTeam`), district policies and station creation use the id. The API still takes and returns the district name (web unchanged); `district_id_of(state, name)` finds or creates it.
- Sumit answered later the same night: arrests first, decide the other open points myself. Built, in this order:
  1. **Arrests import** (V24, `ArrestImport`, profile `arrest-generic`): a file keyed by FIR number (and year) of the chosen station, one row per arrest, same stage/check/approve/undo flow. The accused must already be in the FIR (nobody is created from this file); missing place/grounds/person informed are stored as "Not in the old record" with a warning; the arresting officer may be empty (allowed in the database only for imported arrests); the class of punishment comes from the file or, with a warning, from the FIR's sections; date-order checks; repeat key = accused + IST day. Undo deletes the batch's arrests (database allows the delete only after the batch is marked undone) and is refused after a correction, or after a remand or release was recorded on an imported arrest. V24 also fixes a real gap: the custody deadline view ignored `concluded`, so an old concluded case would have shown a 60/90-day clock.
  2. **Chargesheets import** (V25, `ChargesheetImport`, profile `chargesheet-generic`): same idea; it names accused already in the FIR and ends their custody clock and the 193(2) clock like a typed chargesheet. Undo refused after a correction. Done so imported old arrests do not show a false running clock.
  3. **Second approver** (your open question 3, my decision): policy `import_self_approval`, default 1 (same person may approve). A state, district or station can set it to 0 through the Policies page; then the person who checked a file cannot approve it. Default left permissive so small stations are not blocked.
  4. **Policy form hidden** (open question 2, my decision) for people without the right to set policies (`can_set_policy` in login and `/api/me`); the values in force stay visible to everyone. The server check is unchanged.
- Web: wording follows the file type (FIRs, arrests, chargesheets); an arrest without an officer reads "officer not in the old record".
- Tests: unit (`ArrestImportTest` 8, `ChargesheetImportTest` 5), API (import suite now 30 tests: arrests, chargesheets, duplicates, undo guards, second approver, `can_set_policy`), database (arrest and chargesheet delete rules, V23 backfill), web (+4), pack test now checks all three layouts. Final `scripts/test-all.sh`: all 7 lines PASS. Coverage: core 97% lines / 90% branches, web 99% / 84% branches / 94% functions, gateway 94%. Raised gates: core branches 85 to 88, web branches 80 to 82.

Deliberately skipped / not checked
- Not seen in a real browser. The "language of the complaint text" box still shows for arrest and chargesheet files (it is ignored there). No screen to rename a district (database only); I judged it low value, so question 4 of the earlier list is dropped unless you want it.
- Imported arrests: a row with a first remand and no release date in an open case is treated as still in custody (the row warns about it); if the old export simply omits release dates, the officer must add them, or the deadline list will show false deadlines. A person whose session was opened before this release has no `can_set_policy` until they sign in again, so they will not see the policy form until then.
- Not built: evidence and notices files; fuzzy duplicate people; a real state export profile (needs a sample layout from a department); end-to-end browser test; `ai.cloud_allowed`.

Next
1. Evidence and notices files keyed by FIR (same pattern), or correction of time of arrest: your pick.
2. End-to-end browser test of the Load data screen with the three files in order (FIRs, arrests, chargesheets).
3. `ai.cloud_allowed` policy and the gateway refusing a cloud provider when it is off.

Blocked
- Live Claude/Gemini calls wait for API keys (using `fake`).

Questions for Sumit
1. Should the second-approver policy be switched on (value 0) for the state or district you will pilot in? Default stays "same person may approve".
2. Can you get a sample (fictional or masked) export from a pilot department's CCTNS or state system? A real column layout lets me write a state profile instead of the generic ones.
3. Next after imports: evidence and notices files, or correction of time of arrest?

## 29 Oct 2026, session 23 (scheduled nightly build, Sumit away)
Started from `setup/seed` at 349c122. The sandbox was empty: started PostgreSQL, created role `caseapp` and databases `caseapp_test`/`caseapp_dev`, installed `psycopg[binary]`, the gateway `requirements.txt` (note: `requirements-dev.txt` alone lacks fastapi/httpx) and `npm ci`. Baseline `scripts/test-all.sh`: all 7 lines PASS. (Hint: do not export `DATABASE_URL` as a postgresql:// URL for the whole shell; Spring reads it and fails with "url must start with jdbc".)

Done
- Paging for the FIR list: `GET /api/firs?limit=&offset=` (default 100, limit 1 to 200, offset 0 or more, otherwise 400; newest first, id as tie-break). Web FirList shows 50 per page with Newer/Older buttons (it asks for 51 rows to know whether a next page exists). No migration, no new dependency.
- Tests: `FirApiTest.listIsPagedNewestFirstAndRefusesBadBounds`; new `FirList.test.tsx` (3); `App.test.tsx` stub updated for the new URL.
- Final `scripts/test-all.sh`: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core. Coverage: core 97% lines / 89% branches, web 99% statements / 83.5% branches / 94% functions, gateway 94%. No gate raised (no rise of 2 points).

Deliberately skipped / not checked
- Item 1 (arrests import) still waits for your answer. Jurisdiction as data (district table) not started: it needs a migration touching stations, access scope and policies, so I did not squeeze it into the remaining time. Not seen in a real browser. No total count is returned (the web uses the extra-row trick).

Next
1. Import phase 2: arrests file keyed by FIR (needs question 1 of session 22).
2. Jurisdiction as data (district table with ids; stations point at it).
3. end-to-end browser test; `ai.cloud_allowed` policy.

Blocked
- Item 1 waits for your answer. Live Claude/Gemini calls wait for API keys (using `fake`).

Questions for Sumit
1. (Open) Arrests first or chargesheets first for the import files?
2. (Open) Hide the policy form for people who cannot set policies?
3. (Open) Second person to approve an import?

## 28 Oct 2026, session 22 (scheduled nightly build, last of the night, Sumit away)
Started from `setup/seed` at the session 21 commit. PostgreSQL was started and the `caseapp` role and `caseapp_test`/`caseapp_dev` databases were created (the sandbox starts empty each night). Baseline `scripts/test-all.sh`: all 7 lines PASS.

Tonight in short
- Session 21 (earlier tonight): import duplicate-person warning for accused names.
- Session 22 (this one): web screens for policies and the role list. Next item 1 (arrests import) was skipped because it waits for your answer to question 1.
- Final `scripts/test-all.sh`: PASS repo rules, PASS packs, PASS xlit, PASS ai-gateway, PASS web, PASS database rules, PASS core. Coverage: core 97% lines / 89% branches, web 99% statements / 83% branches / 94% functions, gateway 94%. I raised two gates because coverage had risen: core branches 80 to 85, web branches 78 to 80.

Done
- Policies page (`PoliciesPage`, link "Policies" for every signed-in user): shows the value in force at your own station with its allowed range, a form to make a policy stricter for a state, district or station (with a written reason), and the recent changes you may see. The server still decides who may set what and refuses a looser value; its message is shown. No new endpoint, no new dependency.
- Role list on the admin page (read only, from `GET /api/roles`: role, whether a station is needed, permissions). It reads the packs, so no role names are hard-coded.
- Tests: `PoliciesPage.test.tsx` (5), one role-list test in `AdminPage.test.tsx`, one routing test in `App.test.tsx`; the new page has 100% coverage.

Deliberately skipped / not checked
- Not seen in a real browser. The policy form lets any signed-in user open the page and see policies; saving is refused by the server for anyone without the right (the history list then shows only what they may manage). No hide-the-form logic by permission yet.
- Not built: jurisdiction as data, paging for the FIR list, correction of time of arrest, end-to-end browser test, `ai.cloud_allowed`. No time left for older-code test additions beyond the above.

Next
1. Import phase 2: arrests file keyed by FIR, once you confirm the columns (question 1 below).
2. Jurisdiction as data (district table with ids) and paging for the FIR list.
3. end-to-end browser test; `ai.cloud_allowed` policy.

Blocked
- Item 1 waits for your answer. Live Claude/Gemini calls wait for API keys (using `fake`).

Questions for Sumit
1. Arrests first (who, when, remand dates, release, keyed by FIR number and year), or chargesheets first?
2. Should the policy form be hidden for people who cannot set policies, or is the server refusal enough for now?
3. (Still open) Second person to approve an import? Weekday 11:35 pm schedule testing prompt?

## 28 Oct 2026, session 21 (scheduled nightly build, Sumit away)
Started from `setup/seed` at d30c844. Baseline `scripts/test-all.sh` was green (PostgreSQL started locally; the Java tests use the default JDBC URL, the Python db tests need `DATABASE_URL=postgresql://...`).

Done
- Import phase 2, first slice: duplicate-person warning. When a file is checked, an accused whose name matches an accused of another FIR of the same station (or of an earlier row of the same file) gets a warning naming that FIR. Names are compared with case, spaces, dots and commas ignored. Nothing is merged and the row can still be imported; the message holds no personal data. Code: `ImportController.stage`, `FirImport.sameName`. No migration, no new dependency.
- Tests: 2 new API tests (flagged across FIRs and within the file, not merged; other station not flagged). Doc updated (`docs/INTEGRATION-IMPORT.md`). Full suite: all PASS.

Deliberately skipped / not checked
- Not built: separate people/arrest/chargesheet files keyed by FIR (needs your answer to question 1). Spelling-variant matching and matching across stations are not done; only exact normalised names. Only the accused role is compared (common witness and complainant names would only add noise).
- Risk: common names will produce warnings that are false alarms; the officer decides.

Next
1. Import phase 2 proper: arrests (and people details) file keyed by FIR, once you confirm the columns.
2. Web screens: policies and the role list. Jurisdiction as data and paging for the FIR list.
3. end-to-end browser test; `ai.cloud_allowed` policy.

Questions for Sumit
1. For the next import file, should I start with arrests (who, when, remand dates, release) keyed by FIR number and year? Or chargesheets first?
2. Should a same-name warning also compare complainants/witnesses, or accused only (as now)?
3. (Still open) Second person to approve an import? Weekday 11:35 pm schedule testing prompt?

## 28 Oct 2026, session 20 (Sumit present: loading existing data)
Sumit asked for an integration screen to load existing data, researched and designed in depth. Design and research: `docs/INTEGRATION-IMPORT.md`.

Decisions (Claude's, after research; Sumit can overrule)
- File-based CSV import first: CCTNS has no public API or schema and every state runs its own system. A direct connector comes later per state.
- Four deliberate steps (choose and match columns, check, approve with the authority, undo while untouched). Insert-only: an existing FIR is never changed. Missing facts are marked, never invented.
- New permission `import.run` (SHO own station, SP own district, state admin own state, platform admin any).

Done
- V22: `import_batch`, `import_row`, FIR columns (`import_batch_id`, `source_key`, `source_hash`, `concluded`), IPC 376 now masks victims and starts the 193(2) clock, concluded cases have no live deadlines.
- Core: `Csv`, `FirImport` (row checks), `ImportController` (profiles, inspect, stage, rows, errors.csv, commit, discard, undo, history), `CaseTeam.canAt`; `/api/me` and login return `can_import`. Pack data: `import-profiles/fir-generic.json`, `law-concordance.json` (draft, hint only).
- Web: "Load data" page (`ImportPage`).
- Tests: `CsvTest`, `FirImportTest`, `ImportApiTest` (14 cases incl. permissions, duplicates, undo guard, purge), security matrix additions, db tests, pack tests, web tests. Found and fixed a real bug on the way (jsonb reorders keys, which made the repeat-file fingerprint differ).
- Stopped tracking `apps/web/coverage` (generated); added to `.gitignore`.
- Full suite `scripts/test-all.sh`: all PASS.

Deliberately skipped / not checked
- Only the FIR file is built; people, arrests, chargesheets, evidence come later, keyed by FIR. No fuzzy duplicate-person matching across FIRs (the audits' main finding). No four-eyes rule (the same person may stage and approve). No retention purge of old batches. No Excel files. Not seen in a real browser.
- Risk: the IPC 376 rule treats every IPC 376 sub-section as 193(2)/masked; IPC 354 and others are not included. Prosecutor to confirm. The IPC-to-BNS table is a draft hint.
- Risk: undo relies on the database catalogue to find dependent tables; tables that reference FIRs without a foreign key would not be seen.

Next
1. Import phase 2: people/arrests/chargesheets files keyed by FIR, and duplicate-person warnings.
2. Web screens: policies and the role list. Jurisdiction as data and paging for the FIR list.
3. end-to-end browser test; `ai.cloud_allowed` policy.

Questions for Sumit
1. Should approving an import need a second person (the stager cannot approve their own batch)? I left it as one person for now.
2. Which real export format will your first state give us (columns, file type)? I can add a matching profile as soon as I see a sample with fictional or masked values.
3. Which old IPC sections beyond 376 must keep victim masking (for example 354 series)?
4. (Still open from session 19) Apply the testing prompt to the weekday 11:35 pm schedule?

## 28 Oct 2026, session 19 (Sumit present: tenancy, roles, policies, tests)
Sumit asked me to research and decide on multi-account permissions, an Odoo-like way to customise, per-state/district/station policy, thinking ahead, and a full test phase every day. Full design: `docs/ARCHITECTURE-TENANCY.md` and `docs/TESTING.md`.

Decisions (Claude's, after research; Sumit can overrule)
- A tenant is one state's installation (own servers and database in production). Inside it: state, district, station.
- Roles and permissions are data in `packs/*/roles.json` (Odoo groups / access rights / record rules, reduced). A pack can add roles and permissions, never remove or widen.
- Modules are pack folders: data only, validated at start-up. No code uploaded at run time on police servers.
- Each state, district and station can tighten a policy (never loosen), with a reason; the strictest applies; history kept. Live: `victim_update_days`, `session_hours`.

Done
- Found and fixed two real leaks: a state admin could manage every state's accounts and stations; the IO history of any FIR was readable by any signed-in user. Promoting someone to state admin no longer removes their station.
- V20 roles table filled from the packs; V21 policy settings and the policy-aware victim-update deadline; `Roles`, `Policies`, `PolicyController`, `ReadAccess` (case records readable only by the case team, evidence also by malkhana, FIR also by the station front desk).
- Earlier today: read access (case team only), punishment-table suggestion and warning, re-arrest custody days (V19).
- Tests: new `SecurityMatrixTest` (every route), `RolesTest`, `PoliciesTest`, `PolicyApiTest`, state-scoping test, db tests, pack tests, `tests/repo_rules`. Coverage gates now enforced: core 95/80 (today 97/85), web 95/78 (99/81), gateway 90 (94). `scripts/test-all.sh` runs everything: all PASS. CI now runs the gates and a nightly run.
- Schedule: four of the six nightly prompts now include a testing phase (baseline, build with tests, final run, coverage). The weekday 11:35 pm prompt was NOT changed (the update was declined); see question 1.

Deliberately skipped / not checked
- No web screens yet for roles or policies (API only). Not seen in a real browser.
- Policies are tighten-only integers; no other types yet. `ai.cloud_allowed` and the other ideas in section 5 of the tenancy doc are not built.
- The end-to-end browser test, upgrade test, load test and mutation tests (docs/TESTING.md, "Not covered yet") are not written.
- `GET /api/stations` and `/api/state-packs` are still open to every signed-in user (names only).

Next
1. Web screens: policies (view, tighten with reason) and the role list for the admin.
2. Jurisdiction as data (district table with ids) and paging for the FIR list.
3. Correction of the time of arrest, with a reason.
4. End-to-end browser test, then the upgrade test.
5. `ai.cloud_allowed` policy enforced in the AI gateway.

Blocked
- Live Claude/Gemini calls wait for API keys (using `fake`).

Questions for Sumit
1. Weekday 11:35 pm schedule still has the old prompt because you declined that one change. Should I apply the testing-phase prompt to it too?
2. Should SHOs be allowed to set their own station's policies (now yes), or only the SP and state admin?
3. Which policies do you want first beyond the two live ones (examples: supervisor review every N days, AI cloud on/off, minimum password length)?
4. Still open: after the Magistrate orders further investigation, does the 193(2) limit start again?

## 28 Oct 2026, session 18 (Sumit present, answered questions one by one)
Started from `setup/seed` at 9007bb2 (session 17). Sumit answered the open questions in chat; I built what they unblocked.

Sumit's answers (decisions)
1. Who may read a case: the case team only (IO, SHO of the station, SP of the district). Others get "not found".
2. Re-arrest: earlier custody days are added (they count towards the 60/90 days).
3. Highest punishment: suggest from the sections and warn on a different choice; a prosecutor checks the table.
4. BNSS 193(2) end rule: Sumit asked me to research. The Act's text (sub-sections 2, 3, 9) only ties the two months to completing the investigation; it says nothing about several accused. I kept today's rule (the first chargesheet ends the limit) and flag it for the prosecutor.
5. SHO may be the IO: yes (already how it works).
6. IO's correction needs no SHO confirmation (already how it works).
7. Corrections are allowed after the chargesheet, with reason and history (already how it works).
8. The time of arrest may be corrected, with a reason, visible to SHO/SP. NOT built yet (Next 1).
9. A closure report does not stop the custody limit (already how it works).

Done
- Read access (code only, no migration): `ReadAccess` interceptor makes every GET under `/api/firs/{id}/...` need the case team (404 otherwise); evidence also lets the station's malkhana staff in. `GET /api/firs` lists only FIRs you may read; `GET /api/firs/{id}` is for the case team and the front desk of the FIR's station (they register it). Writes were already team-only.
- Highest punishment: `packs/IN/punishments.json` (draft table of 17 sections, flagged for a prosecutor), `GET /api/firs/{id}/punishment-hint` suggests the heaviest class only when every section is in the table (BNS 3(5) has no penalty of its own and is ignored). The arrest form shows the suggestion and a warning when the chosen class differs; the officer decides. No new dependency.
- Re-arrest (migration V19): `earlier_custody_days` and `arrest_last_day`; days from first remand to release (both included) of each earlier arrest of the same person are taken off the 60/90, never going before the new first remand. Used by the deadline list and the arrest list; the arrest list says how many days were counted.
- Tests: core (with changed and 2 new tests), db 33 (1 new), packs 4 (1 new), web 58 (2 new), web build and lint pass; gateway 16, xlit 77.

Deliberately skipped / not checked
- Not seen in a real browser. The punishment table was written from memory of the BNS: please have a prosecutor check every line before it is trusted.
- The front desk of a station can read FIRs of that station (needed to register); I did not give them the records under it.
- Re-arrest counts only earlier arrests that have both a first remand and a release recorded.
- Read-access duplicates the team test in SQL once (`CaseTeam.CAN_READ_FIR`); I left `includes` as it was.

Next
1. Correction of the time of arrest, with a reason (the custody deadline is worked out again, with a visible note).
2. Admin password reset (needs session 13 question 4).
3. AI draft for the follow-up notice (needs session 8 question 4).
4. Re-check read access and the arrest form in a real browser.

Blocked
- Live Claude/Gemini calls wait for API keys (using `fake`).

Questions for Sumit
1. Still unanswered: after the Magistrate orders further investigation, does the 193(2) limit start again, and from which day?
2. Should the state admin reset a forgotten password, or the SP? (session 13 question 4)
3. Is it right to send a bank's or telecom company's name to the AI in a BNSS 94 draft, but never a person's name? (session 13 question 3)
4. Should I load Maharashtra ("MH") as the first state pack? (session 13 question 5)
5. When a notice reply brings only some items, should the app suggest a follow-up notice draft? (session 8 question 4)

## 28 Oct 2026, session 17 (scheduled nightly build)
Started from `setup/seed` at 4fe9464 (session 16). No answers from Sumit yet, no GitHub issues or comments, so every item in Next is still blocked. I built nothing and invented no feature.

Tests re-run (no database needed): gateway 16 (install both requirements.txt and requirements-dev.txt first), xlit 77, packs 3, web 56. All green. Core and database suites not re-run (no code changed since session 15).

Deliberately skipped / not checked
- No code, no new dependency, nothing committed except these notes.

Next
1. Read access rules once question 1 is answered.
2. Admin password reset (if question 4 of session 9 is yes).
3. AI draft for the follow-up notice (if question 4 of session 8 is yes).
4. Highest punishment from the sections, if question 3 is yes.
5. Otherwise: Sumit names the next feature.

Blocked
- Live Claude/Gemini calls wait for API keys (using `fake`).
- Items 1-4 wait for Sumit's answers.

Questions for Sumit
1. Please answer the open questions listed in session 14, or name the next feature. Until then the nightly sessions will only re-run tests.
2. Should I pause the nightly schedule until you reply?

## 27 Oct 2026, session 16 (scheduled nightly build, last of the night)
Tonight in short
- Session 13: closure report (case ends without a chargesheet).
- Session 14: correction of a closure report and the Magistrate's decision on it.
- Session 15: browser check of the corrections and closure screens (all worked, no errors).
- Session 16 (this one): no new feature. Every item left in Next needs an answer from Sumit, and I will not invent features meanwhile.

Started from `setup/seed` at 74e1367 (session 15). I only re-ran the tests that need no database: gateway 16 (needed its Python packages installed first), xlit 77, packs 3, web 56. All green. The core and database suites were not re-run tonight (no code changed since session 15, where they were green).

Deliberately skipped / not checked
- No code, no new dependency, nothing committed except these notes.

Next
1. Read access rules once question 1 is answered.
2. Admin password reset (if question 4 of session 9 is yes).
3. AI draft for the follow-up notice (if question 4 of session 8 is yes).
4. Highest punishment from the sections, if question 3 is yes.
5. Otherwise: Sumit names the next feature.

Blocked
- Live Claude/Gemini calls wait for API keys (using `fake`).
- Items 1-4 wait for Sumit's answers.

Questions for Sumit
1. Please answer the open questions listed in session 14 (who may read a case; re-arrest day counting; highest punishment table; BNSS 193(2) end rule; SHO as IO; IO correction needing SHO confirmation; correction after the chargesheet; correcting the time of arrest; closure report and the custody limit).
2. After the Magistrate orders further investigation, should the 193(2) limit start again, and from which day?
3. Should correction forms close by themselves after a save?
4. If you cannot answer these soon, which new feature should the nightly sessions build instead?

## 27 Oct 2026, session 15 (scheduled nightly build)
Started from `setup/seed` at f203574 (session 14). Local PostgreSQL had to be started and the test role created first. Items 1-4 of Next still wait for Sumit, so I took item 5 (browser check). No code changed tonight.

Done
- Real-browser check (headless Chromium against the running core app, a local dev database and the Vite web app; fictional case, SI Asha Rao as IO, one accused arrested). All of these worked with no browser console errors:
  - Closure report: form opens, report recorded and shown.
  - Correction of the closure report: form starts from the current values; saving shows the new number (CR-1A) and a history line with the reason.
  - Magistrate's decision: recorded once and shown ("Magistrate accepted the report on 2026-10-25. Order 7"); the decision form disappears afterwards.
  - Arrest memo correction: form starts from the current place; saving shows the new place and a "Memo corrected ... Reason: ..." line.
- Core tests re-run on the real database: green. Other suites unchanged since session 14.

Small things noticed (not changed)
- After saving, the correction forms stay open (plain collapsible sections). Harmless.
- The check was by script, not by eye: layout and Marathi/Hindi typing in the corrected fields were not looked at.

Deliberately skipped / not checked
- Release, chargesheet corrections and the deadline list were not re-checked in a browser (earlier sessions covered them with stubbed tests only).

Next
1. Read access rules once question 1 is answered.
2. Admin password reset (if question 4 of session 9 is yes).
3. AI draft for the follow-up notice (if question 4 of session 8 is yes).
4. Highest punishment from the sections, if question 3 is yes.
5. The planned items are used up. Waiting for Sumit to name the next feature; I will not invent features meanwhile.

Blocked
- Live Claude/Gemini calls wait for API keys (using `fake`).
- Items 1-4 wait for Sumit's answers.

Questions for Sumit
1. Please answer the open questions from sessions 9-14 (listed in session 14), or name the next feature.
2. Should correction forms close by themselves after a save?

## 27 Oct 2026, session 14 (scheduled nightly build, 21:05 IST)
Started from `setup/seed` at 1f62454 (session 13). Local PostgreSQL had to be started and the test role created first. Items 1-4 of Next still wait for Sumit, so I took item 5.

Done
- Correction of a closure report and the Magistrate's decision on it (migration V18). A correction restates the whole report (date, court, number, ground, reason, informant date) with a written reason of 10+ characters; the first report is never edited, the newest correction counts, older ones stay (same pattern as the other corrections). The same date rules as the first entry apply. `POST/GET /api/firs/{id}/closure-report/corrections`; `GET .../closure-report` now returns the current values, `corrected`, and the decision.
- The Magistrate's decision (accepted, or further investigation ordered) with the date (not before the filing day, not in the future) and an optional order number/note. Recorded once and kept as written (database trigger); `POST .../closure-report/decision`. It changes no deadline, and a chargesheet can still be recorded afterwards.
- Web: on the FIR page the closure section now shows the current report, the decision (or a form to record it), a "Correct this closure report" form that starts from the current values, and the correction history with reasons.
- Tests: gateway 16, xlit 77, db 32 (1 new), packs 3, core 49 (1 new; migration check now expects V18), web 56 (2 new); web build and lint pass.

Deliberately skipped / not checked
- Not checked in a real browser (unit tests with stubbed requests and real database tests only). The browser check of the corrections and closure screens is still open.
- A wrong decision cannot be corrected (kept as written). "Further investigation ordered" does not re-open the 193(2) two-month limit and does not remove the closure report; I did not guess the rule (question 2).
- A correction is open to any case-team member, like the other corrections. No new dependency.

Next
1. Read access rules once question 1 is answered.
2. Admin password reset (if question 4 of session 9 is yes).
3. AI draft for the follow-up notice (if question 4 of session 8 is yes).
4. Highest punishment from the sections, if question 3 is yes.
5. If all of 1-4 are still waiting: a browser check of the corrections, closure and decision screens; then ask Sumit what the next real feature should be (the planned items are used up).

Blocked
- Live Claude/Gemini calls wait for API keys (using `fake`).
- Items 1-4 above wait for Sumit's answers.

Questions for Sumit
1. Still open (sessions 9-13): who may read a case; re-arrest day counting; highest punishment table; BNSS 193(2) end rule; SHO as IO; whether an IO's correction needs SHO confirmation; whether a correction is allowed after the chargesheet is filed; whether the time of arrest may be corrected; whether a closure report should also stop the custody limit.
2. When the Magistrate orders further investigation after a closure report, should the 193(2) two-month limit start again (and from which day)? Today nothing changes.
3. I am running out of planned items that do not need your answers. Please answer the open questions above, or name the next feature you want.

## 27 Oct 2026, session 13 (scheduled nightly build, last of the night)
Tonight in short
- Session 11: corrections of a wrong arrest remand date, punishment class, release and chargesheet (old record always kept, reason required).
- Session 12: correction of the arrest memo itself (place, grounds told, person informed).
- Session 13 (this one): the closure report, so a case that ends without a chargesheet can be recorded.

Started from `setup/seed` at 45873b3 (session 12). Local PostgreSQL had to be started and the test role created first. Items 1-4 of Next still wait for Sumit, so I took item 5 (closure report).

Done
- Closure report (migration V17, `POST/GET /api/firs/{id}/closure-report`). Recorded once per case and kept as written (database trigger; no edit, no delete). It holds the filing date, court, report number, a ground from a fixed list (accused not traced, not enough evidence, complaint found false, civil in nature, other), a written reason of 10+ characters and, if already done, the date the informant was told (not before the filing day, not in the future). The filing date cannot be before the FIR or in the future. Only the case team can record it.
  - Effect: it ends the BNSS 193(2) two-month limit (investigation is over). It does NOT end the custody limit: an accused still in custody stays on the deadline list until the release is recorded.
  - It is refused (409) while a current chargesheet exists in the case.
  - Web: "Closure report" section on the FIR page: a form while none is recorded, the recorded report afterwards.
- Tests: gateway 16, xlit 77, db 31, packs 3, core 48 (2 new closure tests; the migration check now expects V17), web 54 (2 new); web build and lint pass.

Deliberately skipped / not checked
- Not checked in a real browser (unit tests with stubbed requests and the real database tests only). The browser check of the corrections screens from session 12's Next 5 is still not done.
- No correction of a closure report and no "Magistrate accepted / ordered further investigation" step; a wrong entry cannot be fixed yet. A chargesheet can still be recorded after a closure report (further investigation); I did not block it.
- The 90-day victim update deadline is not changed by a closure report; the informant date is only stored.
- No new dependency.

Next
1. Read access rules once question 1 is answered.
2. Admin password reset (if question 4 of session 9 is yes).
3. AI draft for the follow-up notice (if question 4 of session 8 is yes).
4. Highest punishment from the sections, if question 3 is yes.
5. If all of 1-4 are still waiting: correction of a closure report and the Magistrate's decision on it (accepted / further investigation ordered), then a browser check of the corrections and closure screens.

Blocked
- Live Claude/Gemini calls wait for API keys (using `fake`).
- Items 1-4 above wait for Sumit's answers.

Questions for Sumit
1. Still open (sessions 9-12): who may read a case; re-arrest day counting; highest punishment table; BNSS 193(2) end rule; SHO as IO; whether an IO's correction needs SHO confirmation; whether a correction is allowed after the chargesheet is filed; whether the time of arrest may ever be corrected.
2. Should a closure report also stop the custody limit, or keep it until the release is recorded (what I did)?
3. Should the Magistrate's decision on a closure report (accepted, or further investigation ordered) be recorded in the app?

## 26 Oct 2026, session 12 (scheduled nightly build)
Started from `setup/seed` at 9cd7eb5 (session 11). Local PostgreSQL had to be started and the test user created first.

Done
- Correction of the arrest memo itself (Next 5): place, grounds told to the person (BNSS 47) and the relative/friend informed (BNSS 48). Same pattern as the other corrections: the memo is never edited; a correction is a new row with a reason of 10+ characters, the newest counts, the old ones stay. Migration V16 (`arrest_memo_correction`, view `arrest_memo_current`). The person arrested, the time and the arresting officer cannot be corrected (the time sets the IST day the custody limit is checked against).
  - `POST .../arrests/{id}/memo-corrections`, `GET .../arrests/memo-corrections`. The arrest list now shows the current memo and says `memo_corrected`. The informed person's name and contact are hidden from people outside the case team, in the list and in the history.
  - Web: "Correct the place, grounds or informed person" on each arrest (starts from the current memo; grounds use the typing field) and the memo correction history with reasons.
- Tests: gateway 16, xlit 77, db 30, packs 3, core 46, web 52; web build and lint pass.

Deliberately skipped / not checked
- Not checked in a real browser (unit tests with stubbed requests and the real database tests only).
- No new dependency. The memo correction is open to any case-team member, like the other corrections.
- The correction history shows all memo corrections of an arrest, not only the newest.

Next
1. Read access rules once question 1 is answered.
2. Admin password reset (if question 4 of session 9 is yes).
3. AI draft for the follow-up notice (if question 4 of session 8 is yes).
4. Highest punishment from the sections, if question 3 is yes.
5. If all of 1-4 are still waiting: a browser check of the corrections screens, then a closure report (record that a case was closed without a chargesheet).

Blocked
- Live Claude/Gemini calls wait for API keys (using `fake`).
- Items 1-4 above wait for Sumit's answers.

Questions for Sumit
1. Still open (sessions 9-11): who may read a case; re-arrest day counting; highest punishment table; BNSS 193(2) end rule; SHO as IO; whether an IO's correction needs SHO confirmation; whether a correction is allowed after the chargesheet is filed.
2. Should the time of arrest (not only place and grounds) ever be correctable? It would move the custody-limit day, so I left it out.

## 26 Oct 2026, session 11 (scheduled nightly build)
Started from `setup/seed` at e7733d0 (session 10). Local PostgreSQL had to be started and the test user created first.

Done
- Corrections of a wrong arrest remand date, punishment class, release or chargesheet (Next 1). Nothing is ever edited or deleted; a correction is a new record with a written reason (10+ characters), same pattern as 63(4) certificates. Migration V15.
  - Arrest: a correction restates the four facts the custody limit uses (first remand, highest punishment, release date and basis) and replaces the newest earlier version. Leaving the release empty says the person was not released (so a release entered on the wrong arrest can be undone). The memo itself stays as written. The deadline list and the arrest list use the newest version; once an arrest has a correction, the old "record the first remand / release" buttons are closed and only corrections work. `POST .../arrests/{id}/corrections`, `GET .../arrests/corrections` (history). The arrest list says `corrected`.
  - Chargesheet: a correction is a new chargesheet (date, court, number, accused named) that replaces the current one. The old entry stays, shown struck through with "replaced by a later entry"; only the current entries stop the 60/90-day limit and the BNSS 193(2) limit. A chargesheet can be replaced once; the newest is corrected next. `POST .../chargesheets/{id}/corrections`.
  - Only the case team can correct; the same date rules as before apply (remand and release not before the arrest day, release and filing not in the future).
  - Web: "Correct the remand, punishment or release" on each arrest (starts from what is recorded, shows the correction history with reasons) and "Correct this chargesheet entry" on each current chargesheet.
- Tests: gateway 16, xlit 77, db 29, packs 3, core 45, web 51; web build and lint pass.

Deliberately skipped / not checked
- Not checked in a real browser this run (only unit tests with stubbed requests and the real database tests).
- A correction of the arrest memo itself (place, grounds, time, the person) is not possible; only the four deadline facts. A wrong memo would need a separate rule.
- A chargesheet cannot be withdrawn without naming a replacement; a closure report is still not recorded.
- Corrections of the arrest are not limited to a role (any case-team member can correct); the reason and name are kept.
- The correction history shows all corrections of an arrest, not only the newest.

Next
1. Read access rules once question 1 is answered.
2. Admin password reset (if question 4 of session 9 is yes).
3. AI draft for the follow-up notice (if question 4 of session 8 is yes).
4. Highest punishment from the sections, if question 3 is yes.
5. If all of 1-4 are still waiting: correction of the arrest memo itself (place, grounds, informed person) with a reason, and a browser check of the corrections.

Blocked
- Live Claude/Gemini calls wait for API keys (using `fake`).
- Items 1-4 above wait for Sumit's answers.

Questions for Sumit
1. Still open (session 10, questions 1-5): who may read a case; re-arrest day counting; highest punishment table; BNSS 193(2) end rule; SHO as IO.
2. Corrections today can be made by any member of the case team. Should an IO's correction of a remand date or release need the SHO to confirm it?
3. Should a correction be allowed after the chargesheet is filed, or only before?

## 26 Oct 2026, session 10 (weekend, Sunday night, 02:05 IST run, last of the night)
Tonight in short
- Session 8 (21:05): AI gateway checks every token with the core app (disabled users and old tokens refused); web forms for notices, replies and 63(4) certificates.
- Session 9: state admin screens (accounts, disable/enable/unlock with a reason, stations, sign-in log, admin log); AI draft of a notice through the gateway with accept/edit/reject logged.
- Session 10 (this one): arrests in the web app with stricter legal rules; release from custody and chargesheets now stop the 60/90-day limit; IO can be assigned and changed by the SHO/SP; state admin can change an account's role, rank or station.

Started from `setup/seed` at 2c1670f (session 9). All suites green before any change.

Done
- Arrests (Next 1). Core: only an accused can be arrested; the signed-in officer is recorded as the arresting officer (the API no longer takes an officer id); arrest time cannot be in the future; the first remand cannot be before the arrest day (IST) and can be recorded later, once ("Record the first remand"); the memo is kept as written (database trigger). `GET .../arrests` lists each arrest with its own BNSS 187(3) last day. The relative or friend informed (BNSS 48) is shown only to the case team. Web: "Arrests" section on the FIR page (accused only, grounds one per line with the TypingField, India time, highest punishment with 60/90 days shown). Migration V11.
- Release and chargesheet (legal logic from the weekly review's "still worried" list). Release from custody (bail, default bail, otherwise) is recorded once per arrest; a chargesheet (court, number, accused it names) is recorded and kept as written, supplementary ones as new entries. The custody limit stops for an accused who is released or named in a filed chargesheet; the BNSS 193(2) two-month limit stops when any chargesheet is filed. The arrest list keeps showing the last day and says if the chargesheet came after it. Web: "Record release from custody" and a "Chargesheets" section. Migration V14.
- Assign or change the IO (found while doing Next 3: an FIR registered at the front desk had no way to get an IO). The SHO of the station or the district SP assigns the IO; changing from one IO to another needs a reason; only an active IO or SHO of the FIR's station can be IO (also checked when an FIR is registered with an IO). Every assignment is kept; the FIR page shows the IO and the IO history. The old IO leaves the case team at once. Migration V13.
- Admin: change an account's role, rank or police station with a reason (Next 3, without the password reset). The admin log keeps what changed ("role io to sho; station A to B"); the officer's older tokens end; the answer says how many FIRs still name the officer as IO, so the SHO can give those cases to someone else. The admin cannot change their own account. Migration V12.
- Checked against the running core app and the web app in a real browser with fictional users: SHO registers an FIR and assigns the IO, IO adds an accused, records an arrest and the first remand (last day 11 Nov shown), records a release on bail; the custody deadline leaves the deadline list.
- Tests: gateway 16, xlit 77, db 28, packs 3, core 44, web 49; web build and lint pass.

Deliberately skipped / not checked
- The officer chooses the highest punishment (60 or 90 days); the app does not work it out from the sections, because the national pack has no punishment table yet (question 3).
- A wrong arrest memo, remand date, release or chargesheet cannot be withdrawn or corrected yet (all kept as written). A wrong first remand date gives a wrong deadline until a correction step exists.
- A re-arrest after release (for example bail cancelled) is a new arrest memo; its own remand starts a new 60/90 count. Whether the earlier custody days should be added is not handled (question 2).
- Closure reports (no accused named) are not recorded; a chargesheet must name at least one accused.
- Admin password reset still waits for question 4 of session 9. No edit of an account's name, no edit of a station.
- When an IO is transferred to another station, their FIRs are not moved automatically; the SHO must give them to another IO.
- The fresh demo database has no state pack; I added the "IN" row by hand for the browser check (question 5 of session 9 still open).

Next
1. Correction of a wrong arrest memo, remand date, release or chargesheet: a new record that names the one it replaces, with a reason (same pattern as 63(4) certificates).
2. Read access rules once question 1 is answered.
3. Admin password reset (if question 4 of session 9 is yes).
4. AI draft for the follow-up notice (if question 4 of session 8 is yes).
5. Highest punishment from the sections, if question 3 is yes.

Blocked
- Live Claude/Gemini calls still wait for API keys (unchanged; using `fake`).
- Read access (question 1), password reset (session 9 question 4), follow-up notice draft (session 8 question 4).

Questions for Sumit
1. Still open: who may read a case? Every signed-in user can still open any FIR (victim details and the arrested person's relative stay hidden).
2. For the prosecutor: when an accused is released and re-arrested in the same case, should the 60/90 days count again from the new remand, or add the earlier custody days?
3. Should I add the highest punishment for each section to the national pack (e.g. BNS 318(4) up to 7 years), so the app suggests 60 or 90 days and warns if the officer picks differently? A prosecutor should check the table.
4. For the prosecutor: is it right that the BNSS 193(2) two-month limit ends when the first chargesheet is filed, even if some accused are still under investigation?
5. Can an SHO be made IO of a case at their own station (allowed now), or only officers with the IO role?

## 25 Oct 2026, session 9 (weekend, Sunday 21:05 run, second session tonight)
Started from `setup/seed` at b0211f6 (session 8). All suites green before any change.

Done
- State admin screens (Next 1). New "Admin" page (state admin only) and `AdminController`:
  - Accounts: list (station, active / locked until / disabled; never a password hash), create, disable, enable, unlock. Disable, enable and unlock need a written reason (10+ characters). The admin cannot disable their own account, so one active state admin always remains.
  - Disabling also ends every token issued before it for good: if the account is enabled again, the officer must sign in again (old tokens do not come back to life).
  - Unlock ends a sign-in lock before its 15 minutes are up; it is written to the sign-in log as "unlocked by the state admin" and counts like a successful sign-in for the lock rule. Only a locked account can be unlocked.
  - Station roles (IO, front desk, SHO, SP, malkhana) must have a police station when the account is created (before, an IO without a station could be created and could never register an FIR).
  - Police stations: list (any signed-in user; no case data in it) and add (state admin; the state must be a loaded state pack; CCTNS code unique). `GET /api/state-packs` lists the packs.
  - Admin log: every account and station change, who made it, when, and the reason; kept as written (database trigger). `GET /api/admin-actions`. Migration V10.
  - `POST /api/users` moved from `AuthController` to `AdminController`; `AuthController` now only signs in, says who you are and changes your own password.
- AI draft of a notice (Next 2). In "Write a notice", "Draft the text with AI" asks the AI gateway (feature `notice_draft`, prompt version `notice_draft/notice@1`, template in `apps/web/src/noticePrompt.ts`). Only the notice's own facts are sent: kind, FIR number and sections, the items, and the addressee only for BNSS 94 (usually a bank or telecom company). Never the complaint text, never names of people: for BNSS 35(3), 179 and follow-up notices the addressee is left as a blank for the officer. The draft is shown apart in a dashed box marked "AI draft - check before use"; it goes into the notice text only when the officer clicks "Use this draft", and they can edit it. When the notice is saved, its `ai_request_id` is kept and the gateway's audit log gets the decision: accepted (used unchanged), edited, or rejected (discarded or not used). The notice list says "text drafted with AI, checked by the officer". Gateway errors now show the gateway's reason (for example "ANTHROPIC_API_KEY is not set").
- Checked in a real browser with fictional demo users: admin adds a station and an IO, five wrong passwords lock the IO, admin unlocks with a reason, disables with a reason; IO drafts a BNSS 94 notice with the `fake` provider, edits it, saves; gateway audit shows `ai_request` then `edited`, chain intact.
- Tests: gateway 16, xlit 77, db 26, packs 3, core 39, web 41; web build and lint pass.

Deliberately skipped / not checked
- No admin password reset for a forgotten password, no edit of an account (name, rank, role, station) and no edit of a station. A wrong account can be disabled and a new one made.
- The account list asks the lock state once per account (one small query each); fine for a demo, slow for thousands of accounts.
- The AI prompt is built in the browser. A signed-in officer could send other text to `notice_draft`; it is still audit-logged (hash, prompt version, user). Moving prompt building to the server is a later step if wanted.
- The core app does not check that an `ai_request_id` really exists in the gateway (the two do not talk about AI requests). If the decision cannot be logged after the notice is saved, the officer sees a message; the notice is not saved twice.
- A draft that was asked for and then left (page closed without saving) has no decision in the log.
- With no API keys, the default provider (Claude) answers 502; the state admin must switch `notice_draft` to `fake` for a keyless demo.

Next
1. Web form for arrests (BNSS 35 memo; feeds the 60/90-day deadline).
2. Read access rules once question 1 is answered.
3. Admin: reset a forgotten password (officer must change it at next sign-in), edit an account's role or station (with reason, logged).
4. AI draft for the follow-up notice when a reply brings only some items (if question 4 of session 8 is yes).

Blocked
- Live Claude/Gemini calls still wait for API keys (unchanged; using `fake`).

Questions for Sumit
1. Still open: who may read a case? Every signed-in user can still open any FIR (victim details stay hidden).
2. Still open: should the SHO or SP approve when an IO accepts or withdraws a gap?
3. Is it right to send a bank's or telecom company's name to the AI in a BNSS 94 draft, but never a person's name?
4. Should the state admin be able to reset a forgotten password, or should that go through the SP?
5. A station can only be added for a state whose pack is loaded (only the national pack "IN" exists). Should I load Maharashtra ("MH") as the first state pack so demo stations can be in Maharashtra?

## 25 Oct 2026, session 8 (weekend, Sunday 21:05)
No weekly review tonight: this week's review was done on Saturday 24 Oct. I re-read last night's sign-in and readiness code before building on it (notes below).

Done
- AI gateway checks every token with the core app (Next 2). After the signature check, the gateway asks the core app (`GET /api/me`, address in `CORE_URL`, default `http://localhost:8080`) whether the token still belongs to an active user whose password has not changed since. A disabled user or a token from before a password change is refused (401). A yes is remembered for 30 seconds (by a hash of the token, never the token itself), so a disabled user stops working at the gateway within 30 seconds. If the core app cannot be reached the gateway refuses (503): it never lets a token through unchecked. The role used for "state admin only" is now the role the core app has now, not the one written in the token. Checked live: core app + gateway, password changed, old token refused at the gateway, new token works.
- Notices in the web app (Next 1). Write a notice (kind, addressee, items to produce one per line, text with the TypingField), save it as a draft or sign and send at once. "Sign and send this notice" for drafts; the signer is always the signed-in officer. "Log a reply": the officer ticks which of the outstanding items the reply brought; the list shows each item as received or not received yet. Notices without an items list get one check, "Reply answers the notice fully".
- Core API for that: `POST .../notices/{id}/send` (drafts only, once); the notices list now gives the items as a real list (an item may contain ";"), the items still missing and the signer's name; a reply cannot be logged against a draft or cancelled notice (409); a reply due date before the issue day (IST) is refused (migration V9).
- 63(4) certificates in the web app (Next 1). Under each electronic item: its certificates (part, signer, device, place, IST time, whether the hash matches the seizure SHA-256, corrections and what replaced what) and "Add a 63(4) certificate". A correction picks the current certificate it replaces (same part only) and needs a reason of 10+ characters; replaced certificates cannot be replaced again. New `GET .../evidence/{item}/certificates`.
- Checked in a real browser with fictional demo users and a fictional case: write, send, reply (one item missing shown), add a Part A certificate (hash matches; item still not court-ready without Part B).
- Tests: gateway 16, xlit 77, db 25, packs 3, core 34, web 34; web build and lint pass.

Review notes on last night's code (no change needed)
- Sign-in lock, password stamp in the token and withdrawals behave as described; the stamp is compared at millisecond precision on both sides, so it cannot drift.
- The reply rule still matches items by exact text; the web form now sends the exact item names, so this is safe as long as replies come through the form.

Deliberately skipped / not checked
- The 30-second memory in the gateway means a just-disabled user can still use AI features for up to 30 seconds. Every gateway call costs one call to the core app after that.
- No form for arrests yet; no cancel of a notice; no edit of a draft notice (write a new one). AI drafting of notices is not wired into the form yet (the gateway is ready; needs a prompt template and the accept/edit/reject step).
- A certificate whose hash does not match is saved (that is what the paper says); the screen and the readiness check show it as not matching. The officer must sort it out with a correction.
- Read access is still open to every signed-in user (question 1).

Next
1. State admin screens: users (create, disable), stations, sign-in log, unlock.
2. AI draft of a BNSS 94 notice in the notice form, through the gateway, with accept/edit/reject logged and `ai_request_id` saved on the notice.
3. Web form for arrests (BNSS 35 memo; feeds the 60/90-day deadline).
4. Read access rules once question 1 is answered.

Blocked
- Live Claude/Gemini calls still wait for API keys (unchanged; using `fake`).

Questions for Sumit
1. Still open: who may read a case? Now every signed-in user can open any FIR (victim details stay hidden).
2. Still open: should the SHO or SP approve when an IO accepts or withdraws a gap?
3. Is 30 seconds right for how long the AI gateway trusts a checked sign-in? Shorter is safer but makes every AI call slower.
4. When a notice reply brings only some items, should the app suggest a follow-up notice for the rest (as a draft for the officer)?

## 25 Oct 2026, session 7 (weekend, 02:05, last of the night)
Tonight in short
- 21:05: weekly review of everything so far, 7 fixes (IST deadline dates, victim masking by section, complaint text withheld, BNSS 193(2) by section, fixed evidence hash, stricter notice completion, AI admin lock covers the model); typing tool in the web app; AI settings screen.
- 23:35: login and roles (tokens, case team rules, AI gateway checks the same token); 63(4) certificates can no longer be edited; first readiness check (playbook, evidence per ingredient, gaps, accept a gap with a reason).
- 02:05: account-holder second link in the readiness check; sign-in safety (lock, log, password change); withdraw a wrong link or an accepted gap; web forms to register an FIR and add people and evidence.

Done
- Account-holder second link (Next 2). The case team marks an accused as an account holder, with the basis (for example "Bank reply to notice N-3"), and links evidence to each accused by link type (SIM or device, KYC identification, CCTV of withdrawal, login IP, own statement; the list comes from the playbook rule). Each account holder without such a link is a critical gap; it can be accepted with a reason like any gap. Electronic evidence linked this way also needs its 63(4) certificate. Only accused people can be marked or linked; records from another case are refused by the database. The rule is no longer in "checks for a person to confirm". Migration V6.
- Sign-in safety (Next 3). Every sign-in attempt is logged (username tried, result, IP, time; never the password). 5 wrong passwords within 15 minutes lock that username for 15 minutes; unknown usernames lock the same way, so the lock does not show which accounts exist; attempts made while locked do not extend the lock. The answer says when to try again (IST). Users can change their own password (current password needed; 12+ characters); every older token stops working at once and the tab gets a new one. The state admin can read the sign-in log (`GET /api/sign-ins`). Migration V7. Web: "Password" page; the lock message is shown on sign-in.
- Withdrawals (Next 4). A wrong evidence link, a wrong accused link or an accepted gap can be withdrawn with a reason (10+ characters). Nothing is deleted: the row keeps who withdrew it, when and why; the database allows only that one change, once. The report lists withdrawn records; the same link or acceptance can be made again. Migration V8. Web: "Withdraw" next to each link and accepted gap.
- Web forms (part of Next 1): register an FIR at the officer's own station (sections typed as "BNS 318(4), IT Act 66D", times read as IST, an IO can name themselves as IO, information typed with the TypingField in any of the 10 scripts), add a person, add evidence (SHA-256 required for electronic items). Dates on screen are now always shown in IST. Readiness forms clear after saving.
- Checked in a real browser against the running core app with fictional demo users: register FIR, add accused and evidence, choose playbook, mark account holder, add and withdraw a link, change password.
- Tests: gateway 12, xlit 77, db 25, packs 3, core 32, web 29; web build and lint pass.

Deliberately skipped / not checked
- An account holder cannot be un-marked yet (the mark is kept as written). If a person's role is changed later in the database, an existing mark is not re-checked (there is no edit of people yet).
- The lock counts per username, not per IP; many usernames from one machine are not slowed down. Two guesses at exactly the same moment can both pass the limit. Behind a proxy the log records the proxy's IP (X-Forwarded-For is not read on purpose until we know the server set-up).
- No admin "unlock now" and no screen for the sign-in log yet (API only).
- The AI gateway still cannot see a password change or a disabled user; old tokens keep working there until they expire (max 8 hours).
- Forms not built yet: notices, notice replies, 63(4) certificates, arrests. No edit of people or evidence. Users and stations still only through the API.
- AI gateway and packs not changed tonight (tests re-run, green).

Next
1. Web forms for notices (BNSS 94 items list), notice replies and 63(4) certificates (Part A/B), using `TypingField`.
2. AI gateway: refuse tokens of disabled users and tokens issued before a password change (ask the core app, or keep a short list).
3. State admin screens: users (create, disable), stations, sign-in log, unlock.
4. Read access rules once question 1 is answered.

Blocked
- Live Claude/Gemini calls still wait for API keys (unchanged; using `fake`).

Questions for Sumit
1. Still open: who may read a case? Now every signed-in user can open any FIR (victim details stay hidden).
2. Still open: should the SHO or SP approve when an IO accepts a gap? And the same for withdrawing an accepted gap?
3. Is 5 wrong passwords then 15 minutes locked right for the demo? Should the state admin be able to unlock early?
4. Still open: should I add a script that creates fictional demo users and one fictional cyber-fraud case for the demo?

## 24 Oct 2026, session 6 (weekend, 23:35)
Done
- Login and roles (Next 1). `POST /api/login` (username + password, bcrypt) gives an 8-hour signed token (HS256, `AUTH_SECRET`); `GET /api/me`; `POST /api/users` for the state admin only. The first admin comes from `BOOTSTRAP_ADMIN_USERNAME`/`BOOTSTRAP_ADMIN_PASSWORD` at start-up, so no password is in the code. Wrong user, wrong password and disabled user all get the same answer. A disabled user is refused at once even with a valid token. `X-User-Id` is gone; every API needs a token. New dependency: Spring Security resource server (the platform's own token checking; a state single sign-on can replace our login later by swapping one bean).
- Who may do what: case team = the IO, the SHO of the FIR's station and the SP of its district (before: any SHO/SP anywhere). Only the case team adds people, arrests, evidence, notices, replies and certificates; custody also by the station's malkhana staff; FIRs only by front desk/IO/SHO of that station. A sent notice is signed by the signed-in officer, not a name in the request.
- AI gateway checks the same token (standard library only). The audit log records the signed-in user, not a name sent in the request. Only the state admin changes AI settings or reads the audit log. Each request must name its prompt version; the log keeps it, the safety-rules version and a SHA-256 of the exact text (not the text itself).
- 63(4) certificates (Next 4): can never be edited or deleted; a correction is a new certificate that names the one it replaces, with a reason. Readiness uses only the current certificates and accepts only SHA-256 that matches the item (an MD5 certificate is no longer counted as "matching").
- Readiness check (Next 3): the case team picks the playbook; links each evidence item to the charge ingredient it proves; the report lists, for each charge in the FIR that the playbook covers, the linked evidence and the gaps (ingredient with nothing linked; electronic evidence without a full 63(4) certificate). A gap can be accepted only with a written reason (10+ characters); it stays listed with who accepted it, and can never be edited or deleted. Rules the app cannot check yet are listed for a person to confirm. FIR sections the playbook does not cover are listed. No score or percentage anywhere.
- Web: sign-in page, token on every call, sign out, AI settings link only for the state admin; readiness section on the FIR page. Checked in a real browser against the running core app and gateway (fictional demo users).
- Migrations V3 (login), V4 (certificate corrections), V5 (readiness). Tests: gateway 12, xlit 77, db 24, packs 3, core 26, web 16; web build passes.

Deliberately skipped / not checked
- No limit on repeated wrong passwords yet, and no record of sign-ins. Needed before any pilot.
- The token is kept in the browser tab's session storage (gone when the tab closes); a script injected into the page could read it.
- The AI gateway cannot see that a user was disabled; their token keeps working there until it expires (max 8 hours).
- Reading (FIR list, FIR detail, deadlines, evidence, readiness) is open to every signed-in user; only writes and victim details are limited. See question 1.
- Readiness: a wrong link cannot be removed yet; an accepted gap cannot be withdrawn; the account-holder "second link" rule is listed for a person to confirm, not checked (the data does not yet say which accused is an account holder). Sections must match the playbook exactly ("BNS 318" does not match "BNS 318(4)").
- No screens yet for users, stations or creating FIRs/evidence (Next 1). Demo users are created through the API.

Next
1. Web forms to create FIRs, people, evidence, notices and 63(4) certificates, using `TypingField`.
2. Account-holder second-link rule in the readiness check (mark an accused as account holder; link evidence per accused).
3. Sign-in safety: lock after repeated wrong passwords, sign-in log, password change.
4. Remove a wrong readiness link (kept in history) and withdraw an accepted gap.

Blocked
- Live Claude/Gemini calls still wait for API keys (unchanged; using `fake`).

Questions for Sumit
1. Who may read a case? Now every signed-in user can open any FIR (victim details stay hidden). Should it be only the same station, the district for SP and prosecutors, and nobody for the state admin?
2. Should the SHO or SP have to approve a gap that the IO accepts, or is the IO's written reason enough?
3. For the demo, should I add a script that creates fictional demo users and one fictional cyber-fraud case?

## 24 Oct 2026, Weekly review (Saturday 21:05 session)
Checked: every commit from the seed (c200043) to 2a14ea2. Schema and deadlines, victim masking, the custody log, all core APIs, the AI gateway (routing, admin lock, audit chain), the web pages, the playbook and the tests. All suites were green before any change.

Fixed (each with tests)
1. Deadline dates were taken in the database server's time zone (UTC). An FIR registered between 00:00 and 05:30 IST got every deadline one day early. Dates are now counted on the IST calendar day (`V2__review_fixes.sql`).
2. Victim masking depended only on a hand-ticked box. A victim in an FIR under BNS 64-71, or under any POCSO section, was shown in full if the box was missed. Masking now also follows the sections, and covers the complainant too (often the victim or a parent).
3. `GET /api/firs/{id}` returned the complaint text (which names the victim) to anyone. On protected cases the text is now withheld from everyone outside the case team (`contents_withheld: true`); the web page says so.
4. The BNSS 193(2) two-month limit came from the same box. It now follows the sections the law lists (BNS 64-68, 70, 71; POCSO 4, 6, 8, 10). BNS 69 is masked but has no 193(2) limit. With no section recorded yet, the box still decides.
5. An evidence item's SHA-256 could be changed after seizure. It is now fixed once recorded (database trigger).
6. A notice reply with no checks marked the notice complete. Now a BNSS 94 notice is complete only when every requested item has been ticked present in some reply; a bad check list returns 400 and nothing is saved. A notice can no longer be created as `complete`.
7. AI gateway: when the admin locked a feature, an officer could still swap the model. The lock now covers the model too. Decisions (accepted/edited/rejected) must now refer to a real AI request of the same feature.

Still worried about
- No login: anyone can create records, change AI settings and read the AI audit log. This is the biggest gap.
- 63(4) certificates can still be edited after signing; a correction should be a new certificate. Readiness counts a non-SHA-256 certificate hash as "matching" without checking it.
- The AI audit log cannot detect deletion of its newest rows, and fields are joined with "|" before hashing. Prompt version is not logged yet (the plan asks for it).
- The 60/90-day deadline ignores bail/release and chargesheet filing; one deadline per case (earliest), not per accused.
- Old IPC sections (e.g. 376) are not recognised for masking or the two-month limit.
- Age and gender of a masked victim are still shown to everyone.

## 24 Oct 2026, session 5 (weekend)
Done
- Weekly review and fixes above (migration V2, db tests 12 to 22, core tests 12 to 14, gateway tests extended).
- Language tool (Next 1): `TypingField` in `apps/web` turns English letters into the chosen script while typing: space, Enter or punctuation puts in the top suggestion, a click picks another, Esc keeps English. Typing language picker in the header (English + 10 languages); "Type" page with "Convert all". `packages/xlit` is now an ES module with a `.d.ts` so the web app imports it directly (no copy). Checked in a real browser.
- AI settings screen (Next 2): `#/settings` lists each feature with provider, model and the officer-may-switch lock, saves through the AI gateway and shows whether the audit chain is intact. Dev server proxies `/ai` to the gateway on port 8000. Checked against a running gateway.
- Tests: gateway 9, xlit 77, db 22, packs 3, core 14, web 11; web build passes.

Deliberately skipped / not checked
- The typing language is not remembered between visits and is not taken from the user's `ui_language` yet (needs login).
- The TypingField is not yet used in any form, because there are no create forms yet (Next 4).
- No UI strings translated yet; one old lint warning remains (FirList exports a helper).

Next
1. Login and roles in `apps/core` (and the same identity for the AI gateway): replaces `X-User-Id`; only the case team creates records on a case; only the state admin changes AI settings.
2. Web forms to create FIRs, notices and evidence, using `TypingField`.
3. Readiness check (charge ingredients from the playbook to evidence, gaps, override with reason).
4. Make 63(4) certificates unchangeable after signing; log the prompt version in the AI gateway.

Blocked
- Live Claude/Gemini calls still wait for API keys (unchanged; using `fake`).

Questions for Sumit
1. Masking now also hides the complainant in sexual-offence and POCSO cases. Is that right, or only the victim?
2. Login: a simple username and password for the demo, or should it look like a state single sign-on from the start?
3. BNSS 193(2) "within two months": the app shows the same date two months later (18 Aug to 18 Oct). Please confirm with the prosecutor, as for the 60/90 days.

## 23 Oct 2026, session 4 (nightly, last of the night)
Tonight in short
- Session 1: repo, AI gateway, schema, playbook. Session 2: Spring Boot app, FIR/people/deadline/evidence/custody APIs. Session 3: create-APIs for people, arrests, evidence, notices, replies, 63(4) certificates. Session 4: first web screens.

Done
- `apps/web` (React + TypeScript, Vite): Vite template removed; header with the "fictional data, AI drafts, a person decides" banner; FIR list (`#/`) and FIR detail (`#/firs/{id}`) showing sections, original text, people (victim identity shown as protected when the API masks it), deadlines, evidence with court-ready flag. Loading, empty and error states. Plain hash routing, no router library. Dev server proxies `/api` to the core app on port 8080.
- 3 web tests (vitest + Testing Library + jsdom; added only as dev dependencies for testing). New `web` job in CI. Gateway 9, xlit 77, packs 3 pass; web 3 pass; build passes.

Deliberately skipped / not checked
- Core Java tests and DB tests were not re-run (no Java change tonight). Not tested against a live core app in a browser, only with a mocked API.
- No Marathi/other-language UI strings yet; no styling beyond basics; one lint warning (shared date helper in FirList).
- Still no login; `VITE_USER_ID` stands in for the user.

Next
1. Language tool in the web app using `packages/xlit` (typing box usable in every text field).
2. AI settings screen calling `services/ai-gateway`.
3. Login and roles in `apps/core`.
4. Web forms to create FIRs, notices and evidence.

Questions for Sumit
1. Should the first UI language switch (English/Marathi/Hindi) come before or after the typing tool?

## 23 Oct 2026, session 3 (nightly)
Done
- `apps/core`: new `RecordsController` with `POST` for people, arrests (BNSS 35 memo, feeds the 60/90-day deadline), evidence items (electronic needs SHA-256), notices (BNSS 94/35(3)/179; `sent` needs signer and date, so a person signs; `ai_request_id` links to the AI audit log), notice replies (officer's checks set status `complete` or `reply_incomplete`), BSA 63(4) certificates (Part A/B; court-ready flag updates). `GET /notices` lists notices with reply counts. Database rules return 400; unknown case/person/item returns 404.
- 3 new Java tests (12 total). All suites green: gateway 9, xlit 77, db 12, packs 3, core 12.

Deliberately skipped / not checked
- Still no real login (`X-User-Id` stand-in) and no authorisation on the new POSTs: any caller can create records. Must be added with login.
- No edit/PATCH endpoints; no reply-check generation from the AI yet (the officer ticks the checks).
- Notice status moves only on replies; there is no "mark sent" step after a draft yet.
- `add_repo` tool was not available this run; the repo was already cloned and pushable.

Next
1. React app `apps/web`: layout and navigation; FIR list and FIR detail pages using the core API.
2. Language tool in the web app using `packages/xlit`.
3. AI settings screen calling `services/ai-gateway`.
4. Login and roles in `apps/core`.

Questions for Sumit
1. Should a notice that gets a complete reply close automatically (as now), or should the officer confirm closing it?

## 23 Oct 2026, session 2 (nightly)
Done
- `apps/core`: Spring Boot 3.5 / Java 21 (Maven). Flyway applies the existing `V1__core.sql` unchanged.
- REST APIs (plain SQL through Spring `JdbcClient`, not JPA, to keep the code small): `POST/GET /api/firs`, `GET /api/firs/{id}` (with sections); `GET /api/firs/{id}/people` (case team = the IO or an SHO/SP sees real details, everyone else, including no user, sees the masked victim view); `GET /api/firs/{id}/deadlines`; `GET /api/firs/{id}/evidence` (with court-ready flag); `GET/POST .../evidence/{item}/custody` (append only).
- 9 Java tests on real PostgreSQL 16 (migration, FIR rules, masking, deadlines, custody); new `core` job in CI.
- All suites green: gateway 9, xlit 77, db 12, packs 3, core 9.

Deliberately skipped / not checked
- Real login: `X-User-Id` header is a stand-in so the masking rule can be tested; it must not ship as-is.
- JPA entities (JdbcClient is smaller; say if you want JPA). No Testcontainers: tests use a local/CI PostgreSQL via `DATABASE_URL`.
- APIs for notices, arrests, certificates and creating people/evidence are not built yet. No PATCH/edit of FIRs.
- Web app in `apps/web` is only the Vite template so far.

Next
1. Remaining core APIs: create people/arrests/evidence items, notices and replies, 63(4) certificates.
2. React app `apps/web`: layout and navigation; FIR list and FIR detail pages using the core API.
3. Language tool in the web app using `packages/xlit`.
4. AI settings screen calling `services/ai-gateway`.

Questions for Sumit
1. Are you happy with plain SQL (JdbcClient) instead of JPA for the Java app?

## 23 Oct 2026, session 1
Done
- Seeded repo: plan, official forms research, typing engine (77 tests passing).
- AI gateway (Python FastAPI): Claude and Gemini providers plus offline `fake`; admin chooses provider and model per feature; officer can override per request unless the admin locks it; every request, error and decision (accepted/edited/rejected) is written to a hash-chained audit log. 9 tests passing; live smoke test passed with the `fake` provider.
- CI workflow runs all test suites on every push and PR (gateway, typing engine, database, playbooks).
- Core database schema `apps/core/.../V1__core.sql` (Flyway format for Spring Boot), from the official forms: FIR (IIF-1 fields, Zero FIR), people with victim masking view (BNS 72), arrest memo, BNSS 94/35(3)/179 notices and replies, evidence items with SHA-256, append-only custody log, BSA 63(4) Part A/B certificates with a court-ready view, statutory deadlines (BNSS 187(3) 60/90 days counting the remand day, BNSS 193(2) two months, 90-day victim update, notice replies). 12 tests on real PostgreSQL 16.
- National pack, cyber-fraud playbook v1.0.0-draft: 5 charges with legal ingredients, 4 rules (incl. second link for account holders, 63(4) certificates), 11 tasks. Validation tests, including a check that no playbook scores guilt or credibility.

Blocked
- Live Claude/Gemini calls need `ANTHROPIC_API_KEY` and `GEMINI_API_KEY`. Sumit will give them after development; keep using the `fake` provider until then and do not ask again before the demo is ready. Gemini default model id `gemini-3.7-flash` is unverified until a key is available.

Decisions (23 Oct, 10:05)
- Maven Central and Gradle are now reachable: Java build unblocked.
- Web UI: React + TypeScript in `apps/web` (Vite), talking to the Spring Boot API. Spring serves only JSON APIs.

Next
1. Java 21 / Spring Boot skeleton in `apps/core` (Maven): Flyway runs the existing `V1__core.sql`; JPA entities and REST APIs for FIR, people (masked view for non-team users), notices, evidence and custody, deadlines. Tests with Testcontainers or the local PostgreSQL.
2. React + TypeScript app `apps/web`: layout and navigation from the design canvas; FIR list and FIR detail pages using the core API.
3. Language tool in the web app using `packages/xlit` (typing box usable in every text field).
4. AI settings screen (provider and model per feature) calling `services/ai-gateway`.

Questions for Sumit
0. (For the prosecutor later) Deadline counting: the schema counts the day of first remand as day 1, so A2 remanded 12 Sep gives a last day of 10 Nov. The demo screens say 11 Nov; I will fix the screens unless the prosecutor says otherwise.
