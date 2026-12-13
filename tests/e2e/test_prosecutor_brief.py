"""AI brief for the prosecutor on the Court and trial tracker (item 13i, board 12) in a real browser against the real core and
the real gateway with the offline `fake` provider. The admin sets the feature `prosecutor_brief` to `fake`. The IO of the demo
case starts its court record with a coming framing of charge and a summons to a fictional witness, then asks for the brief in
Marathi: the request goes through the real gateway, which asks the core whether the IO is on the case team, and carries only
numbered facts (sections, court dates by stage, summons counted by step, evidence counted per ingredient of the playbook),
never a name, the court's name or a note. The offline provider only echoes the prompt, so the test puts a model's answer in
its draft, built from the facts the request sent: a sentence resting on an ingredient's fact is shown with that fact, one that says
what the defence will argue is not, and the IO marks the brief useful. Fictional data only."""
import datetime
import json
import re

from playwright.sync_api import expect, sync_playwright

from test_admin_scripts import admin_web  # noqa: F401  (the fixture: core with the demo case, gateway, web app)
from test_court import ist_today
from test_load_data import sign_in


def test_the_io_asks_for_a_brief_for_the_prosecutor_and_the_decision_is_logged(admin_web):  # noqa: F811
    web, admin, password, demo = admin_web
    posts, prompts = [], []
    coming = (ist_today() + datetime.timedelta(days=20)).isoformat()
    with sync_playwright() as p:
        browser = p.chromium.launch()
        page = browser.new_page(viewport={"width": 1280, "height": 900})
        page.set_default_timeout(15000)
        page.on("request", lambda r: posts.append((r.url.rsplit("/", 1)[-1], r.post_data)) if "/ai/v1/" in r.url and r.method == "POST" else None)
        page.goto(web)
        sign_in(page, admin, password)
        page.locator("header select").first.select_option("en")
        page.evaluate("location.hash = '#/settings'")
        name = "Brief the prosecutor on a case in court"
        page.get_by_label(f"Provider for {name}").select_option("fake")
        page.get_by_role("button", name=f"Save {name}").click()
        expect(page.get_by_text(f"Saved: {name} now uses fake")).to_be_visible()
        page.get_by_role("button", name="Sign out").click()

        def model_answer(route):
            real = route.fetch()   # the real gateway checks the case team, answers and logs the request
            body = real.json()
            assert real.status == 200 and body["provider"] == "fake", body
            prompts.append(body["draft"])
            facts = json.loads(route.request.post_data)["prompt"]   # the fake provider's echo is cut short; the request holds them
            ingredient = re.search(r'^(F\d+): BNS 318\(4\) \(.+?\), ingredient "(.+?)": no evidence linked yet$', facts, re.M)
            body["draft"] = json.dumps([
                {"text": f"{ingredient.group(2)} has no evidence linked yet.", "facts": [ingredient.group(1)]},
                {"text": "The defence will say the witness was never served.", "facts": ["F1"]},
            ])
            route.fulfill(response=real, json=body)

        page.route("**/ai/v1/generate", model_answer)
        sign_in(page, "io.adminui", demo["accounts"]["io.adminui"])
        page.evaluate("location.hash = '#/court'")
        start = page.get_by_role("heading", name="Start a court record").locator("xpath=ancestor::form")
        start.locator("select").first.select_option(index=1)   # the demo case, the IO's only FIR
        start.get_by_label("Stage").select_option("charge_framing")
        start.get_by_label("Date").fill(coming)
        start.get_by_label("Court", exact=True).fill("Fictional Court 4")
        start.get_by_role("button", name="Save date").click()
        row = page.get_by_role("table", name="Cases in court").get_by_role("row").nth(1)
        expect(row).to_contain_text(coming)
        row.get_by_role("button").first.click()
        summons = page.get_by_role("heading", name="Record a summons step").locator("xpath=ancestor::form")
        summons.get_by_label("Witness").fill("Fictional Bank Officer")
        summons.get_by_label("Note").fill("Fictional Nagar address")
        summons.get_by_role("button", name="Save summons step").click()
        expect(row).to_contain_text("Not yet served: 1")

        brief = page.get_by_role("region", name=re.compile("Brief for the prosecutor on FIR"))
        brief.get_by_label("Language of the briefing").select_option("mr")
        brief.get_by_role("button", name="Draft the brief with AI").click()
        expect(brief.get_by_text("has no evidence linked yet.").first).to_be_visible()
        expect(brief.get_by_text(re.compile(r'^From: BNS 318\(4\) \(.+\), ingredient ".+": no evidence linked yet$'))).to_be_visible()
        expect(brief.get_by_text("never served")).to_have_count(0)
        expect(brief.get_by_role("note")).to_contain_text("1 that argued the case")
        expect(brief.get_by_text("The brief lists what the record says. Arguments are for the prosecutor.")).to_be_visible()
        brief.get_by_role("button", name="Useful", exact=True).click()
        expect(brief.get_by_text("Your answer (all kept) is logged.")).to_be_visible()

        assert [k for k, _ in posts] == ["generate", "decisions"], posts
        sent = json.loads(posts[0][1])
        assert sent["feature"] == "prosecutor_brief" and sent["case_ref"] == demo["fir_id"] and "in Marathi" in sent["prompt"]
        assert f"court date {coming}: Framing of charge (coming)" in sent["prompt"]
        assert "witness summons, by the newest step for each witness: 1 sent and not yet served" in sent["prompt"]
        assert "1 evidence item linked, of them 1 electronic without a complete BSA 63(4) certificate" in sent["prompt"]
        assert json.loads(posts[1][1])["decision"] == "accepted"
        # no name, court or note reaches the gateway: not the witness, the people of the demo case or the officers
        assert "Fictional" not in sent["prompt"] and "Fictional" not in prompts[0], sent["prompt"]
        expect(page.get_by_role("alert")).to_have_count(0)
        browser.close()
