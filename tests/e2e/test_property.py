"""Case property register in a real browser: the malkhana keeper sees the station's seized items from one screen, records a
hand-over to a lab with a broken seal, the item moves from "in malkhana" to "at a lab or court", the log keeps both rows. The
IO writes the hand-overs of the phone, which is not on the register, on the case's Evidence part, with the time it happened; an
impossible time is refused. An IO of another station sees nothing of it. Fictional data only."""
import datetime

from playwright.sync_api import expect

from conftest import ROOT
from test_load_data import setup_station, sign_in


def test_the_malkhana_keeper_records_a_hand_over_and_the_register_follows(core, page):
    api, _, _ = core
    accounts = setup_station(core, "prp", roles=("io", "malkhana"))
    other = setup_station(core, "prq", roles=("io",))
    io = api.token("io.prp", accounts["io.prp"])
    _, me = api.call("GET", "/api/me", token=io)
    status, fir = api.call("POST", "/api/firs", {
        "stationId": me["station_id"], "firYear": 2026, "firNo": 51, "gdEntryNo": "GD-51", "registeredAt": "2026-10-30T10:00:00+05:30",
        "informationReceivedAt": "2026-10-30T09:30:00+05:30", "contentsOriginal": "Fictional information about a fictional theft.",
        "contentsLanguage": "en", "actionTaken": "investigate", "ioId": me["id"]}, io)
    assert status == 201, fir
    status, item = api.call("POST", f"/api/firs/{fir['id']}/evidence", {
        "label": "P1", "description": "Fictional iron rod", "kind": "physical", "seizedAt": "2026-10-30T12:00:00+05:30",
        "seizureMemo": "Seizure memo SM-9 (fictional)"}, io)
    assert status == 201, item
    status, _ = api.call("POST", f"/api/firs/{fir['id']}/evidence", {
        "label": "E1", "description": "Fictional phone", "kind": "electronic", "seizedAt": "2026-10-30T12:00:00+05:30",
        "seizureMemo": "Seizure memo SM-10 (fictional)", "sha256": "a" * 64}, io)
    assert status == 201

    sign_in(page, "malkhana.prp", accounts["malkhana.prp"])
    page.goto(page.url.split("#")[0] + "#/property")
    expect(page.get_by_role("heading", name="Case property (malkhana)")).to_be_visible()
    table = page.get_by_role("table", name="Seized items")
    expect(table.get_by_role("row")).to_have_count(2)   # the header and the physical item; the phone is evidence, not property
    expect(table.get_by_role("row").filter(has_text="P1")).to_contain_text("No hand-over written")
    expect(page.get_by_text("In malkhana: 0")).to_be_visible()

    table.get_by_role("button", name="P1").click()
    page.get_by_label("Handed over by").fill("SI Fictional Investigator")
    page.get_by_label("Received by", exact=True).fill("HC Fictional Store")
    page.get_by_label("Where", exact=True).fill("Fictional malkhana")
    page.get_by_label("Why", exact=True).fill("Safe keeping")
    page.get_by_role("button", name="Save hand-over").click()
    expect(page.get_by_text("In malkhana: 1")).to_be_visible()

    page.get_by_label("Handed over by").fill("HC Fictional Store")
    page.get_by_label("Received by", exact=True).fill("Fictional lab clerk")
    page.get_by_label("Where", exact=True).fill("Fictional forensic lab")
    page.get_by_label("Place now").select_option("lab")
    page.get_by_label("Why", exact=True).fill("Fingerprint analysis")
    page.get_by_label("Seal intact").uncheck()
    page.get_by_role("button", name="Save hand-over").click()
    expect(page.get_by_text("At a lab or court: 1")).to_be_visible()
    expect(page.get_by_text("In malkhana: 0")).to_be_visible()
    expect(table.get_by_role("row").filter(has_text="P1")).to_contain_text("Fictional forensic lab")
    expect(table.get_by_role("row").filter(has_text="P1")).to_contain_text("Seal not intact")
    log = page.get_by_role("table", name="Hand-overs of P1")
    expect(log.get_by_role("row")).to_have_count(3)   # the log only grows: the first row is still there
    expect(log.get_by_role("row").nth(1)).to_contain_text("Safe keeping")

    # the phone's custody is written on the case's Evidence part, by the case team, with the time it happened
    page.get_by_role("button", name="Sign out").click()
    sign_in(page, "io.prp", accounts["io.prp"])
    page.goto(page.url.split("#")[0] + f"#/firs/{fir['id']}/evidence")
    page.get_by_role("button", name="Hand-overs of E1").click()
    form = page.locator("form.record-form").filter(has_text="Record a hand-over")   # other parts of the case have forms too
    form.get_by_label("When (empty: now)").fill("2026-10-31T11:15")
    form.get_by_label("Handed over by").fill("SI Fictional Investigator")
    form.get_by_label("Received by", exact=True).fill("Fictional lab clerk")
    form.get_by_label("Where", exact=True).fill("Fictional forensic lab")
    form.get_by_label("Place now").select_option("lab")
    form.get_by_label("Why", exact=True).fill("Image of the memory")
    form.get_by_role("button", name="Save hand-over").click()
    custody = page.get_by_role("table", name="Hand-overs of E1")
    expect(custody.get_by_role("row")).to_have_count(2)
    expect(custody.get_by_role("row").nth(1)).to_contain_text("2026-10-31 11:15 IST")
    form.get_by_label("When (empty: now)").fill("2026-10-30T09:00")   # before the seizure at 12:00
    for label, value in (("Handed over by", "Fictional lab clerk"), ("Received by", "HC Fictional Store"),
                         ("Where", "Fictional malkhana"), ("Why", "Returned")):
        form.get_by_label(label, exact=True).fill(value)
    form.get_by_role("button", name="Save hand-over").click()
    expect(page.get_by_role("alert")).to_contain_text("A hand-over cannot be before the item was seized.")
    expect(custody.get_by_role("row")).to_have_count(2)
    expect(form.get_by_label("Where", exact=True)).to_have_value("Fictional malkhana")   # what was typed is kept to be corrected
    page.screenshot(path=ROOT / "apps/core/target/custody-evidence-1280.png", full_page=True)
    page.set_viewport_size({"width": 390, "height": 844})
    assert page.evaluate("document.documentElement.scrollWidth") <= 390
    page.screenshot(path=ROOT / "apps/core/target/custody-evidence-390.png", full_page=True)
    page.set_viewport_size({"width": 1280, "height": 720})

    # the IO of another station has no such case: an empty register
    page.get_by_role("button", name="Sign out").click()
    sign_in(page, "io.prq", other["io.prq"])
    page.goto(page.url.split("#")[0] + "#/property")
    expect(page.get_by_text("No seized property to show.")).to_be_visible()


def test_an_item_of_a_case_with_a_court_date_within_7_days_is_marked_until_it_is_at_the_court(core, page):
    # item 13g: "due in court this week" (decision 97)
    api, _, _ = core
    accounts = setup_station(core, "prc", roles=("io", "malkhana"))
    io = api.token("io.prc", accounts["io.prc"])
    _, me = api.call("GET", "/api/me", token=io)
    status, fir = api.call("POST", "/api/firs", {
        "stationId": me["station_id"], "firYear": 2026, "firNo": 52, "gdEntryNo": "GD-52", "registeredAt": "2026-10-30T10:00:00+05:30",
        "informationReceivedAt": "2026-10-30T09:30:00+05:30", "contentsOriginal": "Fictional information about a fictional theft.",
        "contentsLanguage": "en", "actionTaken": "investigate", "ioId": me["id"]}, io)
    assert status == 201, fir
    status, _ = api.call("POST", f"/api/firs/{fir['id']}/evidence", {
        "label": "P2", "description": "Fictional crowbar", "kind": "physical", "seizedAt": "2026-10-30T12:00:00+05:30",
        "seizureMemo": "Seizure memo SM-11 (fictional)"}, io)
    assert status == 201
    soon = (datetime.date.today() + datetime.timedelta(days=5)).isoformat()
    assert api.call("POST", f"/api/firs/{fir['id']}/court-events", {"kind": "prosecution_evidence", "date": soon}, io)[0] == 201

    sign_in(page, "malkhana.prc", accounts["malkhana.prc"])
    page.goto(page.url.split("#")[0] + "#/property")
    row = page.get_by_role("table", name="Seized items").get_by_role("row").filter(has_text="P2")
    expect(row).to_contain_text(f"Court on {soon}")
    expect(page.get_by_text("Needed in court within 7 days: 1")).to_be_visible()
    row.get_by_role("button", name="P2").click()
    page.get_by_label("Handed over by").fill("HC Fictional Store")
    page.get_by_label("Received by", exact=True).fill("Fictional court clerk")
    page.get_by_label("Where", exact=True).fill("Fictional court")
    page.get_by_label("Place now").select_option("court")
    page.get_by_label("Why", exact=True).fill("Produced at the hearing")
    page.get_by_role("button", name="Save hand-over").click()
    expect(page.get_by_text("Needed in court within 7 days")).to_have_count(0)
    expect(row).not_to_contain_text("Court on")
