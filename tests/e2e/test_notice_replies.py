"""Notice reply tracker in a real browser against the real core: an FIR gets a BNSS 94 notice to a fictional bank whose
reply day has passed and one to a fictional telecom company not yet due. The IO's tracker shows the bank's notice only,
red, with how many items are missing and none of the items themselves; one click drafts a follow-up, the row then says a
draft waits to be signed, and the link opens the case's Notices part where the draft follow-up lists the missing items.
An IO of another station sees no notice. Fictional data only."""
import datetime as dt

from playwright.sync_api import expect

from test_load_data import setup_station, sign_in

IST = dt.timezone(dt.timedelta(hours=5, minutes=30))


def test_the_io_sees_the_late_notice_by_bank_and_drafts_a_follow_up_in_one_click(core, page):
    api, _, _ = core
    accounts = setup_station(core, "ntr")
    other = setup_station(core, "nts", roles=("io",))
    io = api.token("io.ntr", accounts["io.ntr"])
    _, me = api.call("GET", "/api/me", token=io)
    now = dt.datetime.now(IST).replace(microsecond=0)
    status, fir = api.call("POST", "/api/firs", {
        "stationId": me["station_id"], "firYear": 2026, "firNo": 71, "gdEntryNo": "GD-71", "registeredAt": (now - dt.timedelta(days=30)).isoformat(),
        "informationReceivedAt": (now - dt.timedelta(days=30, hours=1)).isoformat(), "contentsOriginal": "Fictional information about a fictional cheating.",
        "contentsLanguage": "en", "actionTaken": "investigate", "ioId": me["id"]}, io)
    assert status == 201, fir
    for addressee, sent, due, items in (("Nodal Officer, Fictional Bank", 20, -10, ["Statement of account FICT00007711", "KYC of account FICT00007711"]),
                                        ("Nodal Officer, Fictional Telecom", 3, 4, ["CAF of 90000 07711"])):
        status, out = api.call("POST", f"/api/firs/{fir['id']}/notices", {
            "kind": "BNSS_94", "addressee": addressee, "itemsRequested": items, "body": "Fictional notice text.", "status": "sent",
            "issuedAt": (now - dt.timedelta(days=sent)).isoformat(), "replyDueOn": (now + dt.timedelta(days=due)).date().isoformat()}, io)
        assert status == 201, out

    sign_in(page, "io.ntr", accounts["io.ntr"])
    expect(page.get_by_role("link", name="Notice replies").first).to_be_attached()   # in the menu
    page.goto(page.url.split("#")[0] + "#/notice-replies")
    expect(page.get_by_role("heading", name="Notice reply tracker")).to_be_visible()
    table = page.get_by_role("table", name="Late notices to Nodal Officer, Fictional Bank: 1")
    rows = table.get_by_role("row")
    expect(rows).to_have_count(2)
    expect(rows.nth(1)).to_contain_text("FIR 71/2026")
    expect(rows.nth(1)).to_contain_text("Critical")
    expect(rows.nth(1)).to_contain_text("10 day(s) late")
    expect(rows.nth(1)).to_contain_text("2 of 2 item(s) still missing")
    expect(page.get_by_text("Fictional Telecom", exact=False)).to_have_count(0)        # not yet due
    expect(page.get_by_text("FICT00007711", exact=False)).to_have_count(0)            # no item is shown
    rows.nth(1).get_by_role("button", name="Draft a follow-up").click()
    expect(page.get_by_role("status")).to_contain_text("Follow-up drafted")
    expect(rows.nth(1)).to_contain_text("A follow-up draft is waiting to be signed.")
    expect(rows.nth(1).get_by_role("button")).to_have_count(0)
    rows.nth(1).get_by_role("link", name="Open the Notices part").click()
    expect(page).to_have_url(f"{page.url.split('#')[0]}#/firs/{fir['id']}/notices")
    draft = page.locator("li.card").filter(has_text="draft (not signed)")
    expect(draft).to_contain_text("Follow-up")
    expect(draft).to_contain_text("Nodal Officer, Fictional Bank")
    expect(draft).to_contain_text("Statement of account FICT00007711")
    expect(draft).to_contain_text("KYC of account FICT00007711")
    status, notices = api.call("GET", f"/api/firs/{fir['id']}/notices", token=io)
    body = [n for n in notices if n["kind"] == "follow_up"]
    assert len(body) == 1 and not body[0]["ai_drafted"]                                 # written by the app, not the AI

    page.get_by_role("button", name="Sign out").click()
    sign_in(page, "io.nts", other["io.nts"])
    page.goto(page.url.split("#")[0] + "#/notice-replies")
    expect(page.get_by_text("No notice of yours is past its reply date.")).to_be_visible()
