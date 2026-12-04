"""The accused's copies of the final report and the parts of statements the court is asked to leave out of them
(item 18, BNSS 193(7) and (8), 230, V78) in a real browser against the real core, on a fresh case at the demo station. A
witness's statement holds a sentence about a neighbour, which the report's facts repeat. The IO selects it in the statement
and asks for it to be left out, sees the note to the Magistrate, and prepares A1's copy from the signed report: neither the
paper nor the printed pages hold the sentence or the officer's reason. A front desk officer is refused. Fits a desktop and a
phone. Fictional data only."""
import datetime as dt
import re
import shutil
import subprocess
import sys

from playwright.sync_api import expect, sync_playwright

from conftest import ROOT, no_tour, running_core, serving_web

sys.path.insert(0, str(ROOT / "scripts"))
from demo_case import load_demo  # noqa: E402
from test_load_data import sign_in  # noqa: E402

DB = "caseapp_e2e_accused_copies"
PART = "A fictional neighbour, Mrs Quill, saw nothing that evening."
SAID = f"I saw the fictional informant at the demo shop. {PART} I then went home."
REASON = "Fictional reason: the neighbour has nothing to do with the matter."
DIARY = "Fictional police note that stays in the case diary."


def test_the_io_asks_for_a_part_to_be_left_out_and_prints_the_accused_s_copy(tmp_path):
    shots = ROOT / "apps/core/target"
    with running_core(DB) as (api, admin, password):
        demo = load_demo(api.base, admin, password, tag="copies")
        tok = {u: api.token(u, p) for u, p in demo["accounts"].items()}
        io, sho, desk = tok["io.copies"], tok["sho.copies"], tok["front_desk.copies"]
        status, me = api.call("GET", "/api/me", token=io)
        assert status == 200, me
        now = dt.datetime.now(dt.timezone.utc).replace(microsecond=0)
        # a fresh case with no section, so the readiness check has no gap to accept before the report is sent
        status, fir = api.call("POST", "/api/firs", {
            "stationId": me["station_id"], "firYear": now.year, "firNo": 71, "gdEntryNo": "GD-71", "registeredAt": now.isoformat(),
            "informationReceivedAt": now.isoformat(), "contentsOriginal": "A fictional caller asked for a code at a fictional shop.",
            "contentsLanguage": "en", "actionTaken": "investigate", "ioId": me["id"]}, desk)
        assert status == 201, fir
        case = f"/api/firs/{fir['id']}"

        def call(method, path, body, token, want):
            status, answer = api.call(method, case + path, body, token)
            assert status == want, (path, status, answer)
            return answer

        def person(role, label, name):
            return call("POST", "/people", {"role": role, "label": label, "identityKnown": True, "fullName": name}, io, 201)["id"]

        person("accused", "A1", "Fictional Account Holder Demo")
        witness = call("POST", "/people", {"role": "witness", "label": "W1", "identityKnown": True, "fullName": "Fictional Shop Keeper Demo"}, io, 201)["id"]
        call("POST", "/diary", {"text": DIARY}, io, 201)
        call("POST", "/statements", {"personId": witness, "language": "en", "medium": "written", "text": SAID}, io, 201)
        call("PUT", "/playbook", {"playbookId": "cyber-fraud"}, io, 204)
        call("PUT", "/final-report", {"language": "en", "facts": f"The fictional money left the account. {PART}",
                                      "evidence": "The bank statement E1 (fictional)."}, io, 200)
        call("POST", "/final-report/submit", None, io, 200)
        call("POST", "/final-report/decision", {"decision": "approve"}, sho, 200)
        call("POST", "/final-report/sign", None, io, 200)
        accused = next(a for a in call("GET", "/final-report/exclusions", None, io, 200)["accused"] if a["label"] == "A1")
        assert api.call("GET", f"{case}/final-report/exclusions", token=desk)[0] == 404
        assert api.call("GET", f"{case}/final-report/copies/{accused['id']}", token=desk)[0] == 404

        with serving_web(api.base) as web, sync_playwright() as p:
            browser = p.chromium.launch()
            page = no_tour(browser.new_page(viewport={"width": 1280, "height": 900}))
            page.set_default_timeout(15000)
            errors = []
            page.on("pageerror", lambda e: errors.append(str(e)))
            page.goto(web)
            sign_in(page, "io.copies", demo["accounts"]["io.copies"])
            page.locator("header select").first.select_option("en")
            # a diary page left open as paper on its own part must not travel with the accused's copy (BNSS 192)
            page.evaluate(f"location.hash = '#/firs/{fir['id']}/diary'")
            page.get_by_role("button", name="Show this page as paper").click()
            expect(page.get_by_role("article", name="Case diary page, paper copy")).to_contain_text(DIARY)
            page.evaluate(f"location.hash = '#/firs/{fir['id']}/finalReport'")
            card = page.get_by_role("region", name="Copies for the accused")
            card.get_by_role("button", name="Open the copies and the parts left out").click()
            card.get_by_role("button", name="Ask to leave out a part").click()
            card.get_by_role("combobox", name="Statement", exact=True).select_option(index=1)
            kept = card.get_by_label("The statement as kept (select the words)")
            expect(kept).to_have_value(SAID)
            kept.evaluate("(box, part) => { box.focus(); box.setSelectionRange(box.value.indexOf(part), box.value.indexOf(part) + part.length) }", PART)
            card.get_by_role("button", name="Use the selected words").click()
            expect(card.get_by_label("Words to leave out", exact=False)).to_have_value(PART)
            card.get_by_label("Reasons for the Magistrate").fill(REASON)
            card.get_by_role("button", name="Keep this request").click()
            expect(card.get_by_text("Left out of the copies", exact=True)).to_be_visible()
            # the report's own index now lists the note that goes to the court
            expect(page.get_by_role("region", name="Papers that go with the report").get_by_text("Requests to leave out part of a statement")).to_be_visible()
            card.screenshot(path=shots / "accused-copies-1280.png")

            card.get_by_role("button", name="Show the note to the Magistrate").click()
            note = page.get_by_role("article", name="Note to the Magistrate, paper")
            expect(note).to_contain_text(PART)
            expect(note).to_contain_text(REASON)
            note.screenshot(path=shots / "accused-copies-note-1280.png")

            card.get_by_role("button", name="Prepare the copy for A1 Fictional Account Holder Demo").click()
            paper = page.get_by_role("article", name="Copy for the accused, paper")
            expect(paper).to_contain_text("Accused: A1 Fictional Account Holder Demo")
            expect(paper).to_contain_text("[withheld]")
            expect(paper).to_contain_text("I saw the fictional informant at the demo shop.")
            expect(paper).not_to_contain_text("Mrs Quill")
            expect(paper).not_to_contain_text(REASON)
            expect(note).to_have_count(0)   # one paper at a time
            expect(card.get_by_role("alert")).to_contain_text("the report")
            paper.screenshot(path=shots / "accused-copy-1280.png")

            page.emulate_media(media="print")
            expect(page.locator("header")).to_be_hidden()
            expect(card.get_by_role("alert")).to_be_hidden()
            pdf = tmp_path / "copy.pdf"
            page.pdf(path=pdf, prefer_css_page_size=True)
            (shots / "accused-copy.pdf").write_bytes(pdf.read_bytes())
            if shutil.which("pdftotext"):
                text = subprocess.run(["pdftotext", "-layout", str(pdf), "-"], capture_output=True, text=True, check=True).stdout
                pages = [t for t in text.split("\f") if t.strip()]
                assert all("Copy for accused A1" in one for one in pages), [one[:200] for one in pages]
                # BNSS 193(8), "duly indexed": the pages of the whole copy are numbered through, report, FIR and statements alike
                numbers = [re.search(r"(\d+)\s*/\s*(\d+)\s*$", one) for one in pages]
                assert [n and (int(n[1]), int(n[2])) for n in numbers] == [(i + 1, len(pages)) for i in range(len(pages))], [one[-200:] for one in pages]
                flat = " ".join(text.split())
                assert "[withheld]" in flat and "statements of witnesses" in flat.lower() and "I then went home." in flat   # headings are in capitals
                for never in (DIARY, "Quill", "nothing to do with the matter", "Read the copy against the file", "Words asked to be left out also stand",
                              "Sign out", "Prepare a copy", "Print this paper"):
                    assert never.lower() not in flat.lower(), never
            page.emulate_media(media="screen")

            # the record of the copy: which accused, where it went, which day (V79)
            record = card.get_by_role("region", name="Copies submitted or handed over")
            expect(record.get_by_text("No copy recorded yet for: A1 Fictional Account Holder Demo")).to_be_visible()
            today = dt.datetime.now(dt.timezone(dt.timedelta(hours=5, minutes=30))).date().isoformat()
            record.get_by_label("Accused person").select_option(accused["id"])
            record.get_by_label("Day of the copy").fill(today)
            record.get_by_role("button", name="Record this copy").click()
            expect(record.get_by_text(f"Copy for A1: Submitted to the court, {today}")).to_be_visible()
            expect(record.get_by_text("No copy recorded yet", exact=False)).to_have_count(0)
            record.screenshot(path=shots / "accused-copies-given-1280.png")

            # the court's own paper, opened after, takes the copy off the page
            page.get_by_role("button", name="Print for the court").click()
            expect(page.get_by_role("article", name="Final report (charge-sheet)")).to_be_visible()
            expect(paper).to_have_count(0)

            page.set_viewport_size({"width": 390, "height": 844})
            card.get_by_role("button", name="Prepare the copy for A1 Fictional Account Holder Demo").click()
            expect(paper).to_contain_text("[withheld]")
            assert page.evaluate("document.documentElement.scrollWidth") <= 390
            # the words of the paper wrap on a phone; only a wide table scrolls inside it
            assert paper.evaluate("e => e.scrollWidth <= e.clientWidth + 1")
            card.screenshot(path=shots / "accused-copies-390.png")
            expect(page.get_by_role("article", name="Final report (charge-sheet)")).to_have_count(0)

            # taken back with a reason: the paper goes, and the request stays on the list
            card.get_by_role("group").filter(has_text="Take back this request").locator("summary").click()
            # a refusal is read inside the open panel, which covers the whole phone screen; the typed words stay
            card.get_by_label("Why it is taken back").fill("short")
            card.get_by_role("button", name="Take back this request").click()
            refused = card.locator("form").filter(has=page.get_by_label("Why it is taken back")).get_by_role("alert")
            expect(refused).to_have_text("Give a reason of at least 10 characters.")
            expect(refused).to_be_in_viewport()
            expect(card.get_by_label("Why it is taken back")).to_have_value("short")
            page.screenshot(path=shots / "accused-copies-refused-390.png")
            card.get_by_label("Why it is taken back").fill("Fictional: the sentence may be given after all.")
            card.get_by_role("button", name="Take back this request").click()
            expect(card.get_by_text("Taken back", exact=True)).to_be_visible()
            expect(paper).to_have_count(0)
            card.get_by_role("button", name="Prepare the copy for A1 Fictional Account Holder Demo").click()
            expect(paper).to_contain_text("Mrs Quill")
            expect(paper).not_to_contain_text("[withheld]")
            # words asked to be left out after a copy went out are pointed out on its record
            expect(record.get_by_text("or after the day of this copy", exact=False)).to_have_count(0)
            call("POST", "/final-report/exclusions", {"statementId": call("GET", "/statements", None, io, 200)["statements"][0]["id"],
                                                      "passage": PART, "ground": "not_relevant", "reason": REASON}, io, 201)
            page.reload()
            card.get_by_role("button", name="Open the copies and the parts left out").click()
            expect(record.get_by_text("Words asked to be left out on or after the day of this copy: 1. Check the copy that was given.")).to_be_visible()
            record.get_by_role("group").locator("summary").click()
            record.get_by_label("Why the record is taken back").select_option("not_given")
            record.get_by_role("button", name="Take back this record").click()
            expect(record.get_by_text("The copy was not given", exact=False).first).to_be_visible()
            expect(record.get_by_text("No copy recorded yet for: A1 Fictional Account Holder Demo")).to_be_visible()
            record.screenshot(path=shots / "accused-copies-given-390.png")
            page.screenshot(path=shots / "accused-copies-page-390.png", full_page=True)
            assert page.evaluate("document.documentElement.scrollWidth") <= 390
            browser.close()
        assert not errors, f"errors in the page: {errors}"


MARATHI_PART = "काल्पनिक शेजारी बाईंनी काहीच पाहिले नाही."
MARATHI = f"काल्पनिक दुकानात मी माहिती देणाऱ्याला पाहिले. {MARATHI_PART} मग मी घरी गेलो."
ENGLISH_PART = "A fictional neighbour, Mrs Quill, saw nothing at all."
ENGLISH = f"I saw the fictional informant at the shop. {ENGLISH_PART} Then I went home."


def test_the_io_marks_the_words_in_the_checked_translation_and_adds_it_to_the_copy():
    """V80: a Marathi statement with its checked English translation; the report repeats the English words. Until they are
    marked the officer is told and no translation is added; once marked they are in no text of the copy, and the translation
    goes in under the statement when ticked."""
    shots = ROOT / "apps/core/target"
    with running_core(DB + "_tr") as (api, admin, password):
        demo = load_demo(api.base, admin, password, tag="trcopies")
        tok = {u: api.token(u, p) for u, p in demo["accounts"].items()}
        io, sho, desk = tok["io.trcopies"], tok["sho.trcopies"], tok["front_desk.trcopies"]
        me = api.call("GET", "/api/me", token=io)[1]
        now = dt.datetime.now(dt.timezone.utc).replace(microsecond=0)
        status, fir = api.call("POST", "/api/firs", {
            "stationId": me["station_id"], "firYear": now.year, "firNo": 72, "gdEntryNo": "GD-72", "registeredAt": now.isoformat(),
            "informationReceivedAt": now.isoformat(), "contentsOriginal": "A fictional caller asked for a code at a fictional shop.",
            "contentsLanguage": "en", "actionTaken": "investigate", "ioId": me["id"]}, desk)
        assert status == 201, fir
        case = f"/api/firs/{fir['id']}"

        def call(method, path, body, token, want):
            status, answer = api.call(method, case + path, body, token)
            assert status == want, (path, status, answer)
            return answer

        call("POST", "/people", {"role": "accused", "label": "A1", "identityKnown": True, "fullName": "Fictional Account Holder Demo"}, io, 201)
        witness = call("POST", "/people", {"role": "witness", "label": "W1", "identityKnown": True, "fullName": "Fictional Shop Keeper Demo"}, io, 201)["id"]
        statement = call("POST", "/statements", {"personId": witness, "language": "mr", "medium": "written", "text": MARATHI}, io, 201)["id"]
        call("POST", f"/statements/{statement}/translation", {"text": ENGLISH, "aiText": ENGLISH,
                                                             "aiRequestId": "6f1f5c1e-0000-4000-8000-000000000001"}, io, 201)
        call("PUT", "/playbook", {"playbookId": "cyber-fraud"}, io, 204)
        call("PUT", "/final-report", {"language": "en", "facts": f"The witness says: {ENGLISH_PART}", "evidence": "The bank statement E1 (fictional)."}, io, 200)
        call("POST", "/final-report/submit", None, io, 200)
        call("POST", "/final-report/decision", {"decision": "approve"}, sho, 200)
        call("POST", "/final-report/sign", None, io, 200)
        call("POST", "/final-report/exclusions", {"statementId": statement, "passage": MARATHI_PART, "ground": "not_relevant", "reason": REASON}, io, 201)

        with serving_web(api.base) as web, sync_playwright() as p:
            browser = p.chromium.launch()
            page = no_tour(browser.new_page(viewport={"width": 1280, "height": 900}))
            page.set_default_timeout(15000)
            errors = []
            page.on("pageerror", lambda e: errors.append(str(e)))
            page.goto(web)
            sign_in(page, "io.trcopies", demo["accounts"]["io.trcopies"])
            page.locator("header select").first.select_option("en")
            page.evaluate(f"location.hash = '#/firs/{fir['id']}/finalReport'")
            card = page.get_by_role("region", name="Copies for the accused")
            card.get_by_role("button", name="Open the copies and the parts left out").click()
            expect(card.get_by_text("Not yet marked in the English translation")).to_be_visible()
            box = card.get_by_role("checkbox", name="Add the checked English translations of statements")
            box.check()
            prepare = card.get_by_role("button", name="Prepare the copy for A1 Fictional Account Holder Demo")
            prepare.click()
            paper = page.get_by_role("article", name="Copy for the accused, paper")
            expect(card.get_by_role("alert").filter(has_text="not yet marked in a checked English translation of it")).to_be_visible()
            expect(paper).to_contain_text("Mrs Quill")   # the report's English words are unknown until marked
            expect(paper).not_to_contain_text("Then I went home.")

            card.get_by_text("Mark these words in the English translation", exact=True).click()
            kept = card.get_by_label("The checked translation (select the words)")
            kept.evaluate("(box, part) => { box.focus(); box.setSelectionRange(box.value.indexOf(part), box.value.indexOf(part) + part.length) }", ENGLISH_PART)
            card.get_by_role("button", name="Use the selected words").click()
            card.get_by_role("button", name="Keep these words of the translation").click()
            expect(card.get_by_text("Marked in the translation by", exact=False)).to_be_visible()
            expect(paper).to_have_count(0)
            card.screenshot(path=shots / "accused-translation-1280.png")
            prepare.click()
            expect(paper).to_contain_text("Then I went home.")
            expect(paper).to_contain_text("The statement as recorded above is the record.")
            expect(paper).to_contain_text("English translation of the statement of W1")
            expect(paper).to_contain_text("The witness says: [withheld]")
            expect(paper).not_to_contain_text("Mrs Quill")
            expect(paper).not_to_contain_text(MARATHI_PART)
            paper.screenshot(path=shots / "accused-translation-copy-1280.png")
            # the record of this copy says whether the translations were in it (V81); the officer answers
            record = card.get_by_role("region", name="Copies submitted or handed over")
            accused = record.get_by_label("Accused person")
            accused.select_option(index=1)
            today = dt.datetime.now(dt.timezone(dt.timedelta(hours=5, minutes=30))).date().isoformat()
            record.get_by_label("Day of the copy").fill(today)
            record.get_by_role("button", name="Record this copy").click()
            expect(record.get_by_text("No copy recorded yet", exact=False)).to_be_visible()   # not answered: nothing is sent
            record.get_by_label("Checked English translations in this copy").select_option("yes")
            record.get_by_role("button", name="Record this copy").click()
            expect(record.get_by_role("listitem")).to_contain_text("With the checked translations of statements")
            record.screenshot(path=shots / "accused-translation-given-1280.png")
            page.set_viewport_size({"width": 390, "height": 844})
            assert page.evaluate("document.documentElement.scrollWidth") <= 390
            assert paper.evaluate("e => e.scrollWidth <= e.clientWidth + 1")
            card.screenshot(path=shots / "accused-translation-390.png")
            record.screenshot(path=shots / "accused-translation-given-390.png")
            browser.close()
        assert not errors, f"errors in the page: {errors}"
