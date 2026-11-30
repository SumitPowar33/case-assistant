"""Money hold tracker in a real browser against the real core: two online-fraud complaints are taken at the front desk,
one reported on 1930 with its acknowledgement and one not; FIRs are registered from both; the first gets a transfer, a hold
and a BNSS 106 freeze notice to a fictional bank. The IO's tracker lists the one with the 1930 report missing first (red),
then the other with its report time, the money and the freeze waiting for the report to the Magistrate; no account number
and no informant's name is shown; the link opens the case's Money trail part. An IO of another station sees no case.
Fictional data only."""
import datetime as dt

from playwright.sync_api import expect

from test_load_data import setup_station, sign_in

IST = dt.timezone(dt.timedelta(hours=5, minutes=30))


def test_the_io_tracks_the_1930_report_the_holds_and_the_freeze_of_each_online_fraud_case(core, page):
    api, _, _ = core
    accounts = setup_station(core, "mhd")
    other = setup_station(core, "mhe", roles=("io",))
    sho = api.token("sho.mhd", accounts["sho.mhd"])
    io = api.token("io.mhd", accounts["io.mhd"])
    _, me = api.call("GET", "/api/me", token=sho)
    _, io_me = api.call("GET", "/api/me", token=io)
    station = me["station_id"]
    now = dt.datetime.now(IST).replace(microsecond=0)
    firs = []
    for no, ack in ((91, "Ack 2026-555 (fictional)"), (92, None)):
        status, c = api.call("POST", "/api/complaints", {"stationId": station, "receivedAt": (now - dt.timedelta(hours=3)).isoformat(), "mode": "written",
                                                         "informantName": "Fictional Informant Person", "kind": "cyber_financial_fraud",
                                                         "text": f"Fictional words about a fictional online fraud {no}.", "textLanguage": "en"}, sho)
        assert status == 201, c
        if ack:
            status, out = api.call("POST", f"/api/complaints/{c['id']}/steps", {"stepId": "report_1930", "note": ack}, sho)
            assert status == 204, out
        status, out = api.call("POST", f"/api/complaints/{c['id']}/sign", {}, sho)
        assert status == 204, out
        status, fir = api.call("POST", "/api/firs", {"stationId": station, "firYear": 2026, "firNo": no, "gdEntryNo": f"GD-{no}",
                                                     "registeredAt": (now - dt.timedelta(hours=2)).isoformat(), "actionTaken": "investigate",
                                                     "ioId": io_me["id"], "complaintId": c["id"]}, sho)
        assert status == 201, fir
        firs.append(fir["id"])
    first = firs[0]
    # the notice is sent "now": sent an hour earlier, a run just after midnight in India made its report to the Magistrate due today (red)
    for path, body in (("/money-trail/transfers", {"from": "FICTVICTIM01", "to": "FICT 0000 4471", "amount": 9800, "date": now.date().isoformat()}),
                       ("/money-trail/holds", {"account": "FICT00004471", "amount": 6200, "date": now.date().isoformat()}),
                       ("/notices", {"kind": "BNSS_106", "addressee": "Nodal Officer, Fictional Bank", "itemsRequested": ["FICT 0000 4471"],
                                     "body": "Debit-freeze the account listed.", "status": "sent", "issuedAt": now.isoformat()})):
        status, out = api.call("POST", f"/api/firs/{first}{path}", body, io)
        assert status == 201, (path, out)

    sign_in(page, "io.mhd", accounts["io.mhd"])
    expect(page.get_by_role("link", name="Money holds").first).to_be_attached()   # in the menu
    page.goto(page.url.split("#")[0] + "#/money-holds")
    expect(page.get_by_role("heading", name="Money hold tracker")).to_be_visible()
    rows = page.get_by_role("table", name="Online-fraud cases: 2").get_by_role("row")
    expect(rows).to_have_count(3)
    expect(rows.nth(1)).to_contain_text("FIR 92/2026")
    expect(rows.nth(1)).to_contain_text("Critical")                          # an hour past the golden hour
    expect(rows.nth(1)).to_contain_text("Not yet recorded as reported")
    expect(rows.nth(2)).to_contain_text("FIR 91/2026")
    expect(rows.nth(2)).to_contain_text("Note: Ack 2026-555 (fictional)")
    expect(rows.nth(2)).to_contain_text("Moved out: Rs 9,800")
    expect(rows.nth(2)).to_contain_text("Held by banks: Rs 6,200")
    expect(rows.nth(2)).to_contain_text("Nodal Officer, Fictional Bank")
    expect(rows.nth(2)).to_contain_text("Held on these accounts: Rs 6,200")   # the hold matches the notice's account, spaces ignored
    expect(rows.nth(2)).to_contain_text("Reply awaited")
    expect(rows.nth(2)).to_contain_text("Report to the Magistrate due")
    for hidden in ("FICT 0000 4471", "FICTVICTIM01", "Fictional Informant Person"):
        expect(page.get_by_text(hidden, exact=False)).to_have_count(0)
    rows.nth(2).get_by_role("link", name="FIR 91/2026").click()
    expect(page).to_have_url(f"{page.url.split('#')[0]}#/firs/{first}/money")

    page.get_by_role("button", name="Sign out").click()
    sign_in(page, "io.mhe", other["io.mhe"])
    page.goto(page.url.split("#")[0] + "#/money-holds")
    expect(page.get_by_text("No online-fraud case of yours is open.")).to_be_visible()
