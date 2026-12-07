# Design: the screens follow the board

The owner's design is the canvas "Case Assistant: FIR to Court screens" (22 Oct 2026,
https://claude.ai/artifact/J2rrwZNTnB1vK8oo2nnS9F). A copy of its 21 boards is in `docs/design/boards/` (static HTML, all
names and numbers in them fictional). **Every screen is built to its board and compared with it before it is
committed** (CLAUDE.md, "Screens"). Where the app differs on purpose, the difference is listed at the end.

## Look (tokens, `apps/web/src/index.css` `:root`)
Every colour, size, space, radius and shadow of a screen is a token; a new one is added to `:root` and to this list,
never written inline. The tokens keep the board's colours and give each a role.

**Colour roles**
| Role | Tokens | Used for |
|---|---|---|
| Ground | `--ground` `#F4F6F8` | the page behind the cards |
| Surface | `--surface` `#FFFFFF`, `--surface-2` `#F7F9FB` (sunken) | cards, panels, fields; table heads, quotes, read-only fields |
| Lines | `--line` `#DDE3EA`, `--line-soft` `#EEF1F4`, `--line-strong` `#C3CCD6` | card borders; rows inside a card; a secondary button's border |
| Field | `--field` `#808C99` (hover `--field-hover` `#5B6775`) | text fields, lists, check boxes: 3.4:1 on white (WCAG 1.4.11) |
| Text | `--text` `#16202A`, `--text-2` `#3B4754`, `--muted` `#5B6775` (5.3:1 on the ground) | body; secondary; captions, hints |
| Primary | `--primary` `#1F4E8C`, hover `--primary-dark` `#163B6B`, pressed `--primary-press` `#102C52`, `--selected` `#DCE7F5`, `--on-primary` white | the one main action, links, the selected menu item |
| Focus | `--focus` `#2B6CD4`, `--focus-soft` (it at 18 %) | the keyboard ring, 3 px with a 2 px gap; 5:1 on white and on the ground; the soft ring around a field being typed in |
| Hover | `--hover` `#EEF2F6` | a neutral control or menu item under the pointer |
| Scrim | `--scrim` (text colour at 45 %) | the page dimmed behind a side panel |

Status pairs (background / ink, each 6:1 or more): critical `#FBE7E5/#9B1C13` (border `--crit-line`, soft box
`--crit-soft`, ring of a refused field `--crit-ring`), warning `#FDF0DC/#8A4B06` (border `--warn-line`, `--warn-ink` `#6E3B05` for the demo chip), ok `#E6F4EC/#155D35`, info
`#E3ECF7/#163B6B` (border `--info-line`, message box `--info-soft`), neutral `#EEF1F4/#3B4754`, AI `#EEE9FA/#4B2E91` (border `--ai-line`, draft box `--ai-soft`).
Colour never carries meaning alone: the chip always has a word.

**Type** (`--fs-*`): 11 menu group and calendar month, in capitals (`2xs`), 12 caption and table head (`xs`), 13 label (`sm`), 14 control and table (`md`), 15 body (`body`),
17 section title h2 (`lg`), 20 figure (`xl`), 26 page title h1 (`2xl`), 30 dashboard tile (`3xl`). Line heights
`--lh-tight` 1.25 (titles, buttons), `--lh-snug` 1.35 (fields, h2), `--lh-body` 1.5. Weights 600 (`--fw-semi`) and 700
(`--fw-bold`). Numbers in tables and tiles are tabular. The board uses IBM Plex Sans; the app keeps **Noto Sans**
(system Latin + the bundled Noto Indian scripts), because Plex has no Bengali, Gurmukhi, Gujarati, Odia, Tamil, Telugu,
Kannada or Malayalam.

**Space** (`--sp-*`, 4 px steps): 4, 8, 12, 16, 20, 24, 32, 40, 48. Cards 20 x 24 px inside on a desktop, 14 px on a
phone; 20 px between the cards of a screen.

**Shape and depth**: radius `--r-sm` 6, `--r-md` 8 (controls), `--r-lg` 12 (cards), `--r-pill` (chips). Shadows
`--shadow-1` (a card or a button on the ground, barely there), `--shadow-2` (floating: the tour, the sign-in card),
`--shadow-3` (the side panel). A card inside a card has no shadow.

**Controls**: `--control` 40 px high on a desktop, `--touch` 44 px on a phone (and every tap target there); `--control-sm`
36 px for a line inside a menu group (the case's parts) and the sidebar's language lists on a desktop.
- Buttons, 8 px radius: secondary (default) white with a `--line-strong` border, hover `--hover`; primary
  (`button[type=submit]`, `.btn-p`) filled `--primary`, hover darker, pressed darkest; disabled at 55 %.
- Text fields and lists: `--field` border, darker on hover, `--primary` while typing, `--surface-2` when read-only or
  disabled, `--crit` when `aria-invalid`; lists draw their own chevron; check boxes and radios in `--primary`.
- Chips (`.chip` + `.c-crit` `.c-warn` `.c-ok` `.c-info` `.c-neu` `.c-ai`): pill, 12 px semibold, 22 px high; critical
  and AI chips carry a hairline border of their colour.
- Tables: head in `--surface-2`, 12 px capitals in `--muted`; rows divided by `--line-soft`; the row under the pointer
  in `--surface-2`; `table.cards` is a card (and one card per row on a phone; see "Lists and tables").

## Lists and tables (`index.css` "tables", phone block; FIRs, front desk, property, court)
- Every list an officer reads is a `table.cards` with a `data-label` on each cell (Court's three tables too): a card on
  a desktop, one card per row on a phone. Its caption is the list's title, 12 px above the card.
- The first column names the row: its link (FIR 1/2026, a complaint's time) is semibold, not underlined until the
  pointer is on it, and never broken over two lines.
- A second line under a value (`.sub`: a station, a court and case number, a description) is 13 px `--muted`.
- A row picked to open below the list (a property item, a court case) shows it three ways: its button is filled in
  `--selected` with a `--primary` border and text, the row is in `--info-soft`, and a 3 px `--primary` edge runs down
  its left side. The pick button is 32 px high in a desktop row, 44 px on a phone.
- Phone cards: 12 px radius, 16 px sides. The first value is the card's title: its column name in 11 px capitals above
  it, the value at 15 px, a hairline under it. Every other value has its column name in a 13 px `--muted` column on
  the left (38 % of the card) and the value beside it; a long column name wraps in its column and makes the row
  taller. A picked row's card has a `--primary` border and edge.

## Forms (`index.css` "forms", `Forms.tsx` `Form`)
- One label style everywhere (record forms, the typing field, sign-in, the tour, small inline forms): 13 px semibold
  `--text-2` above its field, 14 px on a phone. The field's own text is in the body weight.
- Fields: 12 px inside; while typing a `--primary` border with a soft 3 px ring (`--focus-soft`); a field the browser or
  server refused (`:user-invalid`, `aria-invalid`) has a `--crit` border and a red ring (`--crit-ring`) only after the
  officer touched it or pressed Save, never on a form just opened. File pickers draw their button like a small secondary
  button. Text areas grow downwards only.
- The typing field (`TypingField.tsx`) inside a form has the same label and text size as the other fields (it was larger).
- Check boxes and radios: the box first, the words beside it in the body text, the whole line clickable; 44 px on a phone.
- Help text: `small`, `.note`, `.sub` inside a form are 13 px `--muted`; a paragraph is 14 px `--text-2`.
- Groups: an `h4` inside a form is a group title (12 px capitals, a hairline above); each repeated block (a witness, an
  item) is a `fieldset` in `--surface-2` with its fields side by side (one to a row in a panel).
- Messages: an error (`p[role=alert]`) is a red box with a 4 px red edge (`--crit-soft`, `--crit-line`); a confirmation
  (`p[role=status]`) is a blue one (`--info-soft`, `--info-line`). The words always say what happened.
- Save: the one filled button, at least 128 px wide, a little apart from the fields. A form that stands on the page by
  itself (`main > form.record-form`, e.g. Court) is a card.
- Side panel: 480 px from the right (the whole width on a phone), page dimmed; a 72 px head with the title (17 px bold)
  centred on one to three lines and a 32 px close mark; 24 px sides (16 on a phone); the Save button sits in a white
  bar with a hairline above it, always in view at the foot of the panel.

## Case screen (boards 2 to 10, `FirDetail.tsx`, `index.css` "the case screen")
- Head (`.case-head`): the breadcrumb (All FIRs / part), the FIR number (h1), registered and action on one line, the
  section chips under it on the left; a hairline closes the head off from the parts.
- Sidebar "This case" group: a tinted box (`--surface-2`) with a 3 px `--primary` edge on the left, its title in
  `--primary-dark`, lines 36 px (`--control-sm`; 44 px on a phone); the open part is white with a thin blue ring.
- Parts: a column of cards 20 px apart; a block a part puts there without a card (the 90-day letter) gets one; a
  component that brings several cards keeps the same gap. A card's title is 17 px bold whether the part used h2 or h3.
- Lists of a part (people, deadlines, arrests, checks): ruled lines, no bullets; `small` notes 13 px `--muted`; a
  short hash in `code` never breaks. A line's actions (show the memo, record a release, correct ...) sit side by side
  under it, one full-width button to a row on a phone.
- A button that sends something to the AI gateway: the sentence saying what it sends is a quiet 13 px line under it.
- Check boxes in a fieldset outside a form: one to a line, the box beside its words.
- Small inline forms repeated down a list (Link, Add link) use a secondary button with brand text, so the readiness
  check is not a column of filled blue; the panel's Save stays the one filled button.
- Phone: the part picker is a sticky bar under the head, its label in small capitals and the list with a brand border.

## Dashboard (board 1, `Dashboard.tsx`)
- Page head: the date, "Welcome, ..." (h1) and one sentence with the count due in 7 days.
- Tiles: label on top, figure at the bottom (figures line up when a label wraps); a figure that asks for action is red
  and its tile carries a 3 px red line along the top.
- Two columns from 1024 px up (`.dash-grid`: the rest and 300–360 px), one below. "Needs your attention" lines up its
  chips, texts and buttons in three columns (CSS subgrid); the first line's button is the screen's one primary button.
  "Coming deadlines" draws each date as a small calendar leaf, red within 3 days and amber within 7 (the words "n days
  left" say it too).
- "FIRs" is one card (`FirList inCard`, `section.cases`): an h2 and "Register a new FIR" in its head, the table flush
  with the card's edges. On a phone the card goes and its rows are the usual row cards.
- Empty lists say so in one muted, centred line (`.empty`).

## Frame (every signed-in screen; `index.css` "the frame", "signed out", phone block)
- Left sidebar (white, 248 px): the brand head ("CA" tile, "Case Assistant", the user's station) closed off by a hairline;
  the menu in groups (11 px capitals, 16 px above each group); the foot: the screen and typing languages, then the
  officer's name and rank with Sign out beside them (a 36 px secondary button).
- Menu lines are 36 px on a desktop (`--control-sm`; the board draws 40), 44 px on a phone; the open screen is filled
  `--selected` with `--primary-dark` semibold text.
- On a desktop window at least 600 px high the menu scrolls on its own between the brand and the foot, so the languages
  and Sign out are always in view; a shorter window scrolls the whole sidebar.
- When a FIR is open, the sidebar shows a "This case" group (tinted, see "Case screen") with the parts of the case as separate pages.
- Top strip over the content: the "demo, fictional data" chip on the left; "Take the tour" and "Help" on the right as
  quiet buttons with brand text and no border (Help, while open, filled `--selected`), so they do not compete with the
  screen's own buttons.
- Phone (up to 640 px): the brand and a secondary "Menu" button with three bars (brand-tinted while open); the open
  menu takes the whole width under the brand, with a hairline above it; Sign out sits on the officer's line.
- Content column up to 1180 px, 24–32 px padding; each screen opens with a breadcrumb, an h1 and one plain sentence.

## Sign-in (`LoginPage.tsx`, `.signed-out`)
- Centred column, 420 px at most: the 56 px brand tile and name, then one card. The card has a 4 px `--primary` line
  along its top; the form (Sign in h1 22 px, username, password, a full-width 44 px Sign in button); its foot, tinted
  `--surface-2` behind a hairline, holds the screen language and the typing language, one to a row, so an officer
  chooses the language before signing in, on a phone too. The demo chip sits under the card.
- An error is the usual red message box inside the card, above the button.

## Station screens (front desk, a complaint, the live board, 112 events, custody clock, money holds, notice replies, court calendar, district view, supervisor review, duty roster, policies; `index.css` "station screens")
- Front desk: the page head has "Take a complaint" at its right as the screen's one filled button (full width under the
  words on a phone); "On duty now" is a card; the open complaints are a `table.cards` straight on the ground (no card
  around the card); no open complaint is one muted, centred line in a card (`p.empty.card`).
- A complaint (`section.sheet`): a page of cards on the ground, not one card holding the others. Its head is the case
  screen's: the crumb (Front desk), the complaint's title as h1, the kind, mode, time and officer as the lede, a hairline.
  Cards, 20 px apart, each with a 17 px h2: the words (large read-back quote with a brand edge; the signed line a quiet
  green box, because it is final; the informant's copy a sunken box with a small-capitals title), AI fact check (the
  reason under its button), First steps, Outcome.
- First steps (`ol.steps`): each step on a ruled line with its number in a 28 px brand-tinted round (a tick in green when
  done), the due chip after its words (on its own line on a phone) and Mark as done under them.
- Outcome (`.actions`): "Register the FIR from this complaint" filled, "Close without an FIR" secondary, side by side
  (one to a row, full width, on a phone).
- A card that links to its full screen (`section.panel`: On duty now, the live board's lists): the title on the left,
  the link at the top right in brand text; its list in ruled lines, the second line 13 px `--muted`; on a phone each link
  keeps its line's height but takes a 44 px tap area.
- Live board: the four cards in two columns from 1024 px up (`.live-grid`), one column below.
- 112 events (`#/calls-112`, no board): the usual page head; "On duty now" a card; then the events card on the left and,
  for the duty officer, "Write down a 112 call" as a 22 rem card on the right (`.calls-grid`; one column below 1024 px,
  the form first). The form's rule about victims' names is an amber note box at its top; Save event full width.
  Each event (`ul.events`) is a ruled line with a 3 px edge: amber and an amber "Not acknowledged" chip while new, grey
  after. Order: time (bold), kind and place; the caller's words (14 px; withheld ones muted italic); who wrote and
  acknowledged it and where it was sent (13 px `--muted`); how it was opened (green, semibold); then Acknowledge, the
  filled button. Sending to an officer and opening as a complaint or diary entry are sunken boxes (`.event-act`) with the
  labels over their lists (full width, one to a row, on a phone). The general diary is a card with its `table.cards`.
- Custody clock (`#/custody`): a `table.cards` (cards on a phone, each field labelled); a time past its limit (past the
  24 hours, chargesheet day overdue) is red and semibold under its date; none in custody is `p.empty.card`.
- Money holds (`#/money-holds`, no board): a `table.cards holds` (cards on a phone); columns Case 15 %, 1930 report
  24 %, Money 11 rem (so "Held by banks: Rs 15,000" stays on one line), Freezes the rest. Under the case its chip and
  "n waiting" on one 13 px line; a 1930 report made after its due time says so in red. Each freeze (`ul.freezes`) is a
  sunken box (`--surface-2`) with a 3 px edge: red while its report to the Magistrate is overdue, amber while it waits,
  grey once reported or released; its last line (the report) in `--text-2`. On a phone the freezes take the card's whole
  width with their column name above them. None open is `p.empty.card`.
- Notice replies (`#/notice-replies`, no board): one card per addressee (`section.late-group`): its name (h2) and "n
  late, the oldest n days" (13 px `--muted`) in the head, a hairline, then the table flush with the card's edges; the
  table's caption is read by screen readers only (the head says it). Fixed columns (Case 17 %, Notice 36 %, Reply 24 %,
  Follow-up the rest) so the cards line up down the page. The chip and "n days late" on one semibold line; "Draft a
  follow-up" a secondary button with brand text, never broken; "Open the Notices part" on its own line under the draft
  note. On a phone the card goes: the head on the ground, the rows the usual cards, the button full width.
- Court calendar (`#/court-calendar`, no board): "Open the court and trial tracker" at the right of the page head in
  brand text (`.page-head > a.head-link`). One card per day (`section.court-day`): the date (h2, tabular figures) and
  "today" / "in n day(s)" (13 px semibold, `--muted`; brand for today) in the head, a hairline, the table flush with the
  card's edges; today's card has a 3 px brand line along its top. The table's caption is for screen readers only. Fixed
  columns (Case 14 %, Stage 21 %, Officer 17 %, Summons 17 %, Duty roster the rest) so the days line up. A witness not
  yet served or a roster clash (off, other duty, nothing rostered) is semibold in its row's chip colour (red or amber;
  plain when the row is blue); "Open the duty roster" semibold under it. On a phone the day's head stays on the ground
  with a hairline (brand for today), each court date a labelled card with the FIR, station and chip on its first line.
  No court date is `p.empty.card`.
- District view (`#/district`, no board of its own): the stations as a `table.cards stations` with fixed columns (Station
  18 %, gaps 17 %, the five counts sharing the rest); the counts right-aligned, 15 px semibold, tabular figures; a nought
  in `--muted` at the body weight; an overdue count red and a count of cases without an IO amber (the figure is always
  there, the colour never alone); the column titles break between words only. "n gap(s) in n case(s)" semibold. On a
  phone each station is a card: its name and chip on one line, then the five counts as small sunken boxes three to a
  row (13 px name over a 20 px figure; overdue a pale red box with a red hairline, no IO an amber box), the gaps line
  full width. The cases at risk (`table.cards at-risk`, Case 18 %, Station 24 %, Gaps 14 %): an overdue date red and
  semibold, open gaps a red chip with the figure (as on the supervisor review); on a phone the chip beside the FIR.
- Supervisor review (`#/supervisor`, board 11): the page head with the two counts as chips at its right (under the words
  on a narrow screen). The table (`table.cards review`, its caption visible as the list's title) has fixed columns
  (Case 10 %, Sections 12 %, IO 14 %, Gaps 7 %, Report 10 %, buttons 10.5 rem, the deadline the rest); the FIR number
  semibold on one line; an overdue date red and semibold; the row's buttons one under the other at the same width
  ("Open the report" in brand text), a head cell over them tinted like the rest of the head. On a phone an empty cell
  (no sections yet) is left out and the two buttons sit side by side, full width, 44 px. "Cases whose IO has left the
  station" is a card with its title and words in the head over a hairline and the table flush (`table.cards io-left`);
  on a phone the card goes and its rows are the usual cards. No open case is `p.empty.card`.
- Duty roster (`#/roster`, no board): the usual page head (title and lede). "On duty now" (`section.panel`, ruled lines)
  and "Court dates to check" side by side (2 : 3) from 1024 px up, one column below; the court card has a 3 px amber
  line along its top, each clash a ruled line with the date chip, the FIR link semibold and the officer's entry in
  `--text-2` under it. "Write an entry" and "Ask for a swap" are `record-form` cards, three fields to a row (fewer when
  narrow), Save filled. Swap requests: each a sunken box with a 3 px edge (amber waiting, green approved, grey refused or
  lapsed), the exchange semibold, the reason in `--text-2`; the officer in charge's note and the two buttons under a
  hairline, on one row (full width, side by side, on a phone). "Next 31 days" is an agenda: the date (tabular figures) in
  a 7.5 rem column, one ruled line per entry with its kind as a 3 px edge (duty `--info-line`, leave amber, weekly off
  grey; leave and off in `--text-2`); the take-back field and a quiet secondary "Take back" in red text at the line's
  right (36 px; its label for screen readers, the same words as its placeholder). On a phone the date over its entries,
  the field and button on one 44 px row under the entry's words.
- Policies (`#/policies`, no board): the usual page head. "In force at your own station" is one `table.cards policies`
  with fixed columns (Value now 8 rem, Allowed range 9 rem; a longer language wraps its heads); the rule's words in the body weight (not
  semibold: they are sentences), the value a 17 px semibold tabular figure, the range in `--text-2`. "Make a policy
  stricter" is a `record-form` card, three fields to a row, the reason full width, Save filled. "Recent changes" is a
  `section.panel` with ruled lines in `--text-2`; none is the centred muted empty line. On a phone each rule is a card,
  its words over the value and range as two sunken boxes side by side (the name small above the figure).

## Boards and screens

| # | Board | Screen in the app | State |
|---|---|---|---|
| 1 | Main · Officer dashboard | `#/` Dashboard | built 2 Nov (session 59) |
| 2 | Intake · FIR intake and fact check | FIR screen, part "Case details" | restyled; AI fact check, first version (session 79: one document, the FIR text; no conflicts across documents, no cross-case links); AI section suggestion below it (session 80, A2; board 3 shows the sections on the plan part) |
| 3 | Playbook · plan, sections, deadlines | FIR part "Deadlines" | restyled; plan of tasks still to build |
| 4 | Notices | FIR part "Notices" | restyled |
| 5 | Evidence, custody, 63(4) | FIR part "Evidence" | restyled |
| 6 | Statements and witnesses | FIR part "Statements" | built 3 Nov (session 65): witness tracker and statements kept as said (V40); translation, differences to clarify and the video player still to build |
| 7 | Field seizure on tablet | FIR part `search` (`Search.tsx`) | first version (session 76): memo, witnesses, recording hash, sealed items, forwarding; no photos, selfie, QR or offline sync |
| 8 | Money trail and accused links | — | to build |
| 9 | Readiness check | FIR part "Readiness check" | restyled with status chips (session 59); in Marathi each playbook text has its draft translation on a muted line under the English, with one note that nobody has reviewed it (session 139; the board has no second language) |
| 10 | Draft chargesheet and sign | FIR part "Final report": draft, submit, approve or return, sign (V41); AI draft (A6, session 91); court print with the custody sequence and the index of papers; "Papers that go with the report" is the board's annexures card (session 138): one line per kind, open ones named with their chip. Differences: no Export Word or PDF buttons (the browser prints), no "I have read every AI paragraph" tick (sentences are ticked one by one as they are taken), no AI paragraph shown blocked. The accused's copies (session 150: the requests to leave a part out, the note to the Magistrate and one copy per accused, below the papers list) are on no board; they use the shared form, card, chip and paper classes. On a phone a paper's words now wrap and only a wide table scrolls inside it. "Copies submitted or handed over" (session 153, V79) is on no board either: the same card, form and chip classes, checked at 1280 and 390 px | built (sessions 66, 91, 138) |
| 11 | Supervisor review | `#/supervisor` (permission `chargesheet.approve`): open cases by nearest deadline, open gaps, final report waiting; AI briefing per case (A9, session 100) | built (session 67; A9 session 100); the board's "AI use in this case" counts are not built (they need a gateway read route) |
| 12 | Court and trial tracker | `#/court` (`Court.tsx`) | built (session 71): dates and witness summons (a summons not served before a date within 7 days marked, session 166; also a line under "Needs your attention" on the Dashboard, session 167); no ICJS feed, prosecutor brief or victim-update button |
| 13 | Front desk: voice complaint, golden hour | `#/front-desk`, `#/complaints/{id}` | restyled; page head with the action, complaint as a page of cards, numbered steps (UI design 1 Dec 2026) |
| 14 | Case diary (BNSS 192) | FIR part "Case diary" (`#/firs/{id}/diary`, V39) | built 2 Nov (session 59) |
| 15 | Case property with QR custody | custody inside Evidence | own screen to build |
| 16 | Forensic and medical requests | `#/expert` | built (session 70) |
| 17 | Type in any language | `#/type` | restyled |
| 18 | Old law to new law finder | `#/laws` (`LawFinder.tsx`, `GET /api/law-finder`) | built (session 72): IPC, CrPC and Evidence Act sections beside BNS, BNSS and BSA from `packs/IN/law-concordance.json` (draft); no AI explanation yet |
| 19 | Ask the case file | FIR part "Ask the case file" (`#/firs/{id}/ask`, `GET /api/firs/{id}/case-file`) | built 6 Nov (session 73), first version: keyword retrieval in the browser |
| 20 | Audit log | `#/audit` (session 74; AI entries and case export session 135; one filtered list and the court paper session 137, `GET /v1/ai-events`, `GET /api/audit-log?kind=`, `POST /api/audit-log/exports`) | built: one list of the station's log and the AI drafts and decisions, narrowed by filter buttons, then one case's export as a CSV file or a court paper, and the state's AI counts. Differences: the filters are Everything, AI, Protected details read, Gap accepted, Case audit exported, Record checks and Admin change (the board has All, AI, Victim details, Overrides, Exports), the export form is under the list and asks which court or inquiry asked, no "logs kept 7 years" line (no retention is set), no month tiles |
| 21 | State setup and approvals | Policies, Admin; `#/state-setup` (`StatePage.tsx`, `GET/POST /api/pack-changes`, V46) | built (session 75): the pack in one line, changes proposed to it, approved or sent back by another person of the state. No editing of forms or playbooks on the screen, no list of other states, no connections panel; an approval records the decision, the pack files change with a release |

Screens the board does not have (kept, in the same look): Policies, Load data, Protected reads, Admin, AI settings,
Change password.
The 112 events list (`#/calls-112`) has no board either (its look is under "Station screens"), and the dashboard shows a sent event as a row of "Needs your attention".

## Differences on purpose
- A form opened from its button is a panel from the right (one field to a row), not a box inside the page; the board draws forms inline.
- Fonts: Noto, not Plex (above).
- Sidebar menu lines are 36 px on a desktop, not the board's 40, and the menu scrolls inside the sidebar, so the languages and Sign out stay in view (the board has no languages there and a "Synced" line the app does not have).
- Text-field borders are darker than the board's `#C3CCD6` (`--field` `#808C99`), and the keyboard ring is blue, not amber: the board's values are under 3:1 on white (WCAG 1.4.11). Secondary buttons keep `#C3CCD6`.
- The board's numbers and names are examples; the app shows only what the case file holds. A board panel whose data the
  app does not have yet is left out rather than faked.
- Words that judge are not used: the board's "Proved" in the readiness check is shown as **"Linked"** (the check says what
  the file contains, never that something is proved; CLAUDE.md hard rules).

## Printed papers
Every paper the app prints follows the courts' format (Supreme Court circular of 12 Mar 2020): A4, Times New Roman 14 pt,
1.5 line spacing, quotations 12 pt single-spaced, margins 4 cm left and right and 2 cm top and bottom, black on white,
heading centred in bold capitals, numbered paragraphs in the order of the state's form, the officer's name, rank and
signature block at the end. `index.css` (`@page`, `.print-copy`) holds it; a new paper reuses `.print-copy`.
A paper that may run over several pages is wrapped in `PaperPages.tsx`: the FIR number and police station are the head of
a layout table, which the browser repeats on every printed page (the final report, the FIR copy, the case diary page;
`tests/e2e/test_fir_copy.py` reads the PDF page by page).
Plan and list of papers: `docs/AI-AND-SCREENS-PLAN.md` section 8.
