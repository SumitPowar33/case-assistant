"""Court and trial tracker in a real browser: the IO starts a court record on a case with a date, adds a coming hearing and the
summons to a witness, the list shows the next date and the open summons, and an IO of another station sees nothing.
Fictional data only."""
import datetime

from playwright.sync_api import expect

from test_load_data import setup_station, sign_in


def ist_today():
    """Today in India, as the server counts days (weekly review 12 Dec 2026: the machine's own date was used)."""
    return datetime.datetime.now(datetime.timezone(datetime.timedelta(hours=5, minutes=30))).date()


def test_the_io_follows_the_court_dates_and_the_summons_of_a_case(core, page):
    api, _, _ = core
    accounts = setup_station(core, "crt", roles=("io",))
    other = setup_station(core, "cru", roles=("io",))
    io = api.token("io.crt", accounts["io.crt"])
    _, me = api.call("GET", "/api/me", token=io)
    status, fir = api.call("POST", "/api/firs", {
        "stationId": me["station_id"], "firYear": 2026, "firNo": 62, "gdEntryNo": "GD-62", "registeredAt": "2026-10-30T10:00:00+05:30",
        "informationReceivedAt": "2026-10-30T09:30:00+05:30", "contentsOriginal": "Fictional information about a fictional cheque forgery.",
        "contentsLanguage": "en", "actionTaken": "investigate", "ioId": me["id"]}, io)
    assert status == 201, fir
    coming = (ist_today() + datetime.timedelta(days=20)).isoformat()

    sign_in(page, "io.crt", accounts["io.crt"])
    page.goto(page.url.split("#")[0] + "#/court")
    expect(page.get_by_role("heading", name="Court and trial tracker")).to_be_visible()
    expect(page.get_by_text("None yet.")).to_be_visible()

    start = page.get_by_role("heading", name="Start a court record").locator("xpath=ancestor::form")
    start.locator("select").first.select_option(label="FIR 62/2026")   # the case picker (its label holds the options)
    start.get_by_label("Stage").select_option("chargesheet_filed")
    start.get_by_label("Date").fill("2026-11-02")
    start.get_by_label("Court", exact=True).fill("Fictional Court 4")
    start.get_by_label("Court case number").fill("CC 62/2026")
    start.get_by_role("button", name="Save date").click()
    table = page.get_by_role("table", name="Cases in court")
    row = table.get_by_role("row").filter(has_text="FIR 62/2026")
    expect(row).to_contain_text("Fictional Court 4")
    expect(row).to_contain_text("CC 62/2026")
    expect(page.get_by_text("No coming date: 1")).to_be_visible()

    row.get_by_role("button", name="FIR 62/2026").click()
    add = page.get_by_role("heading", name="Add a court date").locator("xpath=ancestor::form")
    add.get_by_label("Stage").select_option("charge_framing")
    add.get_by_label("Date").fill(coming)
    add.get_by_role("button", name="Save date").click()
    expect(row).to_contain_text(coming)
    expect(page.get_by_text("Coming dates: 1")).to_be_visible()

    summons = page.get_by_role("heading", name="Record a summons step").locator("xpath=ancestor::form")
    summons.get_by_label("Witness").fill("Fictional Bank Officer")
    summons.get_by_label("Status").select_option("sent")
    summons.get_by_role("button", name="Save summons step").click()
    expect(row).to_contain_text("Not yet served: 1")
    summons.get_by_label("Witness").fill("fictional bank officer")
    summons.get_by_label("Status").select_option("served")
    summons.get_by_role("button", name="Save summons step").click()
    expect(row).not_to_contain_text("Not yet served")
    witnesses = page.get_by_role("table", name="Summons to witnesses")
    expect(witnesses.get_by_role("row")).to_have_count(2)   # one row per witness, the newest step
    expect(witnesses).to_contain_text("Served")
    expect(page.get_by_role("table", name="Timeline of court dates").get_by_role("row")).to_have_count(3)

    # the IO of another station has no such case: an empty list
    page.get_by_role("button", name="Sign out").click()
    sign_in(page, "io.cru", other["io.cru"])
    page.goto(page.url.split("#")[0] + "#/court")
    expect(page.get_by_text("None yet.")).to_be_visible()


def test_a_summons_not_served_before_a_court_date_within_7_days_is_marked_until_served(core, page):
    # item 13i (decision 94): the reminder for a summons not served
    api, _, _ = core
    accounts = setup_station(core, "crv", roles=("io",))
    io = api.token("io.crv", accounts["io.crv"])
    _, me = api.call("GET", "/api/me", token=io)
    status, fir = api.call("POST", "/api/firs", {
        "stationId": me["station_id"], "firYear": 2026, "firNo": 64, "gdEntryNo": "GD-64", "registeredAt": "2026-10-30T10:00:00+05:30",
        "informationReceivedAt": "2026-10-30T09:30:00+05:30", "contentsOriginal": "Fictional information about a fictional forgery.",
        "contentsLanguage": "en", "actionTaken": "investigate", "ioId": me["id"]}, io)
    assert status == 201, fir
    soon = (ist_today() + datetime.timedelta(days=5)).isoformat()
    yesterday = (ist_today() - datetime.timedelta(days=1)).isoformat()
    assert api.call("POST", f"/api/firs/{fir['id']}/court-events", {"kind": "prosecution_evidence", "date": soon}, io)[0] == 201
    for witness, step in (("Fictional Seizure Witness", "not_served"), ("Fictional Complainant", "served")):
        assert api.call("POST", f"/api/firs/{fir['id']}/court-summons", {"witness": witness, "status": step, "date": yesterday}, io)[0] == 201

    sign_in(page, "io.crv", accounts["io.crv"])
    page.goto(page.url.split("#")[0] + "#/court")
    row = page.get_by_role("table", name="Cases in court").get_by_role("row").filter(has_text="FIR 64/2026")
    expect(row).to_contain_text(f"Serve before {soon}: 1")
    expect(page.get_by_text("Summons to serve before a court date within 7 days: 1 case(s)")).to_be_visible()
    # the dashboard names it too, and opens the court tracker (reviewer 7 Dec 2026)
    page.goto(page.url.split("#")[0] + "#/")
    attention = page.get_by_role("region", name="Needs your attention")
    expect(attention).to_contain_text(f"FIR 64/2026 · Serve before {soon}: 1")
    attention.get_by_role("link", name="Open").first.click()
    row.get_by_role("button", name="FIR 64/2026").click()
    witnesses = page.get_by_role("table", name="Summons to witnesses")
    expect(witnesses.get_by_role("row").filter(has_text="Fictional Seizure Witness")).to_contain_text(f"Serve before the court date of {soon}")
    expect(witnesses.get_by_role("row").filter(has_text="Fictional Complainant")).not_to_contain_text("Serve before")

    summons = page.get_by_role("heading", name="Record a summons step").locator("xpath=ancestor::form")
    summons.get_by_label("Witness").fill("Fictional Seizure Witness")
    summons.get_by_label("Status").select_option("served")
    summons.get_by_role("button", name="Save summons step").click()
    expect(row).not_to_contain_text("Serve before")
    expect(page.get_by_text("Summons to serve before a court date within 7 days", exact=False)).to_have_count(0)
    page.goto(page.url.split("#")[0] + "#/")
    attention = page.get_by_role("region", name="Needs your attention")   # the summons line is gone; the date itself stays (decision 99)
    expect(attention).to_contain_text(f"FIR 64/2026 · Next court date: {soon}")
    expect(attention).not_to_contain_text("Serve before")


def test_the_next_court_date_is_on_the_dashboard_and_on_the_cases_deadlines(core, page):
    # item 13i (decision 99): a hearing within 7 days, no summons waiting
    api, _, _ = core
    accounts = setup_station(core, "crw", roles=("io",))
    io = api.token("io.crw", accounts["io.crw"])
    _, me = api.call("GET", "/api/me", token=io)
    status, fir = api.call("POST", "/api/firs", {
        "stationId": me["station_id"], "firYear": 2026, "firNo": 66, "gdEntryNo": "GD-66", "registeredAt": "2026-10-30T10:00:00+05:30",
        "informationReceivedAt": "2026-10-30T09:30:00+05:30", "contentsOriginal": "Fictional information about a fictional forgery.",
        "contentsLanguage": "en", "actionTaken": "investigate", "ioId": me["id"]}, io)
    assert status == 201, fir
    soon = (ist_today() + datetime.timedelta(days=4)).isoformat()
    assert api.call("POST", f"/api/firs/{fir['id']}/court-events", {"kind": "arguments", "date": soon}, io)[0] == 201

    sign_in(page, "io.crw", accounts["io.crw"])
    page.goto(page.url.split("#")[0] + "#/")
    expect(page.get_by_role("region", name="Needs your attention")).to_contain_text(f"FIR 66/2026 · Next court date: {soon}")
    expect(page.get_by_role("region", name="Coming deadlines")).to_contain_text("Court date")
    page.goto(page.url.split("#")[0] + f"#/firs/{fir['id']}/deadlines")
    expect(page.get_by_role("link", name=f"Next court date: {soon}")).to_be_visible()
