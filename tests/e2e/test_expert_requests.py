"""Forensic and medical requests in a real browser: the IO raises a lab request on a case, records the lab's receipt and the report,
the list follows each newest step, nothing can be added after the report, and an IO of another station sees nothing of it; a
reminder due is drafted as a letter without what was asked, printed alone and recorded as a step. Fictional data only."""
from playwright.sync_api import expect

from test_load_data import setup_station, sign_in


def test_the_io_raises_a_request_follows_its_steps_and_the_report_closes_it(core, page):
    api, _, _ = core
    accounts = setup_station(core, "exr", roles=("io",))
    other = setup_station(core, "exs", roles=("io",))
    io = api.token("io.exr", accounts["io.exr"])
    _, me = api.call("GET", "/api/me", token=io)
    status, fir = api.call("POST", "/api/firs", {
        "stationId": me["station_id"], "firYear": 2026, "firNo": 61, "gdEntryNo": "GD-61", "registeredAt": "2026-10-30T10:00:00+05:30",
        "informationReceivedAt": "2026-10-30T09:30:00+05:30", "contentsOriginal": "Fictional information about a fictional cheque forgery.",
        "contentsLanguage": "en", "actionTaken": "investigate", "ioId": me["id"]}, io)
    assert status == 201, fir

    sign_in(page, "io.exr", accounts["io.exr"])
    page.goto(page.url.split("#")[0] + "#/expert")
    expect(page.get_by_role("heading", name="Forensic and medical requests")).to_be_visible()
    expect(page.get_by_text("None yet.")).to_be_visible()

    form = page.get_by_role("heading", name="New request").locator("xpath=ancestor::form")
    form.get_by_label("Case").select_option(label="FIR 61/2026")
    form.get_by_label("Kind").select_option("forensic")
    form.get_by_label("What is asked").fill("Handwriting comparison (fictional)")
    form.get_by_label("Sent to").fill("Fictional Document Examiner")
    form.get_by_role("button", name="Record request").click()
    table = page.get_by_role("table", name="Forensic and medical requests")
    row = table.get_by_role("row").filter(has_text="Handwriting comparison")
    expect(row).to_contain_text("FIR 61/2026")
    expect(row.locator(".chip", has_text="Sent")).to_be_visible()
    expect(page.get_by_text("Open: 1")).to_be_visible()

    # a report not received yet is a gap of the case's readiness check (weekly review 5 Dec 2026), named without the lab
    base = page.url.split("#")[0]
    page.goto(base + f"#/firs/{fir['id']}/readiness")
    gap = page.locator(".gaps li", has_text="has not been received")
    expect(gap).to_contain_text("The forensic report asked for on")
    expect(gap).not_to_contain_text("Fictional Document Examiner")
    page.goto(base + "#/expert")
    table.get_by_role("button", name="Handwriting comparison (fictional)").click()
    step = page.get_by_role("heading", name="Record the next step").locator("xpath=ancestor::form")
    step.get_by_label("Status").select_option("at_lab")
    step.get_by_label("Note").fill("Queue 3")
    step.get_by_role("button", name="Save step").click()
    expect(row.locator(".chip", has_text="Received at lab or hospital")).to_be_visible()
    step.get_by_label("Status").select_option("report_received")
    step.get_by_role("button", name="Save step").click()
    expect(row.locator(".chip", has_text="Report received")).to_be_visible()
    expect(page.get_by_text("Report received: 1", exact=True)).to_be_visible()
    expect(page.get_by_text("Open: 0")).to_be_visible()
    log = page.get_by_role("table", name="Steps of this request: Handwriting comparison (fictional)")
    expect(log.get_by_role("row")).to_have_count(4)   # header, sent, at lab, report: the log only grows
    expect(page.get_by_role("heading", name="Record the next step")).to_have_count(0)   # nothing after the report
    page.goto(base + f"#/firs/{fir['id']}/readiness")
    expect(page.locator("select[name=playbook]")).to_be_visible()   # the part has loaded (no playbook chosen yet)
    expect(page.locator(".gaps li", has_text="has not been received")).to_have_count(0)   # the report closed the gap

    # the IO of another station has no such case: an empty list
    page.get_by_role("button", name="Sign out").click()
    sign_in(page, "io.exs", other["io.exs"])
    page.goto(page.url.split("#")[0] + "#/expert")
    expect(page.get_by_text("None yet.")).to_be_visible()


def test_a_reminder_due_is_drafted_printed_alone_and_recorded(core, page):
    import datetime as dt
    api, _, _ = core
    accounts = setup_station(core, "exm", roles=("io",))
    io = api.token("io.exm", accounts["io.exm"])
    _, me = api.call("GET", "/api/me", token=io)
    status, fir = api.call("POST", "/api/firs", {
        "stationId": me["station_id"], "firYear": 2026, "firNo": 62, "gdEntryNo": "GD-62", "registeredAt": "2026-09-01T10:00:00+05:30",
        "informationReceivedAt": "2026-09-01T09:30:00+05:30", "contentsOriginal": "Fictional information about a fictional assault.",
        "contentsLanguage": "en", "actionTaken": "investigate", "ioId": me["id"]}, io)
    assert status == 201, fir
    sent = (dt.datetime.now(dt.timezone(dt.timedelta(hours=5, minutes=30))) - dt.timedelta(days=40)).date().isoformat()
    status, _ = api.call("POST", f"/api/firs/{fir['id']}/expert-requests", {
        "kind": "medical", "subject": "Injury report of the fictional victim", "sentTo": "Fictional District Hospital", "date": sent}, io)
    assert status == 201

    sign_in(page, "io.exm", accounts["io.exm"])
    page.goto(page.url.split("#")[0] + "#/expert")
    expect(page.get_by_text("Reminder due: 1")).to_be_visible()
    page.get_by_role("table", name="Forensic and medical requests").get_by_role("button", name="Injury report of the fictional victim").click()
    page.get_by_role("button", name="Draft a reminder letter").click()
    box = page.get_by_role("textbox", name="Reminder letter")
    letter = box.input_value()
    assert "Fictional District Hospital" in letter and "FIR No. 62/2026" in letter and "No report has reached us in the 40 days since." in letter
    assert "Injury report" not in letter   # what was asked may name the victim
    box.fill(letter + "\nWith regards.")
    page.get_by_role("button", name="Ready to print").click()
    paper = page.locator(".print-copy")
    expect(paper).to_contain_text("With regards.")
    page.emulate_media(media="print")   # printed alone: the list, the steps and the form are not on the paper
    expect(paper).to_be_visible()
    expect(page.get_by_role("table", name="Forensic and medical requests")).to_be_hidden()
    expect(page.get_by_role("button", name="Record the reminder as sent today")).to_be_hidden()
    page.emulate_media(media="screen")
    page.get_by_role("button", name="Record the reminder as sent today").click()
    expect(page.get_by_text("Reminder due: 0")).to_be_visible()
    expect(page.get_by_text("Last reminder")).to_be_visible()
    expect(page.get_by_role("table", name="Steps of this request: Injury report of the fictional victim").get_by_role("row")).to_have_count(3)


def test_a_sample_sent_with_no_hand_over_on_the_property_register_is_marked_until_the_hand_over_is_written(core, page):
    import datetime as dt
    api, _, _ = core
    accounts = setup_station(core, "exc", roles=("io",))
    io = api.token("io.exc", accounts["io.exc"])
    _, me = api.call("GET", "/api/me", token=io)
    status, fir = api.call("POST", "/api/firs", {
        "stationId": me["station_id"], "firYear": 2026, "firNo": 63, "gdEntryNo": "GD-63", "registeredAt": "2026-09-01T10:00:00+05:30",
        "informationReceivedAt": "2026-09-01T09:30:00+05:30", "contentsOriginal": "Fictional information about a fictional poisoning.",
        "contentsLanguage": "en", "actionTaken": "investigate", "ioId": me["id"]}, io)
    assert status == 201, fir
    status, item = api.call("POST", f"/api/firs/{fir['id']}/evidence", {
        "label": "63/P-01", "description": "Fictional sealed bottle", "kind": "physical", "seizedAt": "2026-09-02T10:00:00+05:30", "seizureMemo": "SM-63"}, io)
    assert status == 201, item
    today = dt.datetime.now(dt.timezone(dt.timedelta(hours=5, minutes=30))).date()
    status, req = api.call("POST", f"/api/firs/{fir['id']}/expert-requests", {
        "kind": "forensic", "subject": "Chemical analysis (fictional)", "sentTo": "Fictional FSL", "date": (today - dt.timedelta(days=3)).isoformat(),
        "evidenceId": item["id"]}, io)
    assert status == 201, req
    status, _ = api.call("POST", f"/api/firs/{fir['id']}/expert-requests/{req['id']}/steps", {"status": "sample_sent", "date": (today - dt.timedelta(days=2)).isoformat()}, io)
    assert status == 201

    sign_in(page, "io.exc", accounts["io.exc"])
    base = page.url.split("#")[0]
    page.goto(base + "#/expert")
    expect(page.get_by_text("Sample hand-over not written: 1")).to_be_visible()
    page.get_by_role("table", name="Forensic and medical requests").get_by_role("button", name="Chemical analysis (fictional)").click()
    expect(page.get_by_text("Item 63/P-01: No hand-over written (property register)")).to_be_visible()
    page.get_by_role("link", name="Write the hand-over on the case's Evidence part").click()
    expect(page).to_have_url(base + f"#/firs/{fir['id']}/evidence")
    # the hand-over to the lab written on the register (through the same route the Evidence part's form uses)
    status, _ = api.call("POST", f"/api/firs/{fir['id']}/evidence/{item['id']}/custody", {
        "at": (dt.datetime.now(dt.timezone.utc) - dt.timedelta(days=2)).isoformat(), "handedBy": "Fictional malkhana keeper", "receivedBy": "Fictional FSL clerk",
        "location": "Fictional FSL", "purpose": "Chemical analysis", "sealIntact": True, "place": "lab"}, io)
    assert status == 201
    page.goto(base + "#/expert")
    expect(page.get_by_text("Open: 1")).to_be_visible()
    expect(page.get_by_text("Sample hand-over not written")).to_have_count(0)
    page.get_by_role("table", name="Forensic and medical requests").get_by_role("button", name="Chemical analysis (fictional)").click()
    expect(page.get_by_text("Item 63/P-01: At a lab or court (property register)")).to_be_visible()
