"""Court calendar in a real browser against the real core: an FIR gets a court date in two days and one in twelve, a
summons to a fictional witness not yet served, and the SHO rosters the IO on weekly off on the first date. The IO's
calendar shows both days in order; the first is red, says the IO is off that day and that one witness is not yet served,
without the witness's name; the second is further out. An IO of another station sees no court date. Fictional data only."""
import datetime as dt

from playwright.sync_api import expect

from test_load_data import setup_station, sign_in

IST = dt.timezone(dt.timedelta(hours=5, minutes=30))


def test_the_io_sees_the_court_dates_with_the_roster_clash_and_the_summons_count(core, page):
    api, _, _ = core
    accounts = setup_station(core, "cal")
    other = setup_station(core, "cao", roles=("io",))
    sho, io = api.token("sho.cal", accounts["sho.cal"]), api.token("io.cal", accounts["io.cal"])
    _, me = api.call("GET", "/api/me", token=io)
    now = dt.datetime.now(IST).replace(microsecond=0)
    status, fir = api.call("POST", "/api/firs", {
        "stationId": me["station_id"], "firYear": 2026, "firNo": 81, "gdEntryNo": "GD-81", "registeredAt": (now - dt.timedelta(days=90)).isoformat(),
        "informationReceivedAt": (now - dt.timedelta(days=90, hours=1)).isoformat(), "contentsOriginal": "Fictional information about a fictional theft.",
        "contentsLanguage": "en", "actionTaken": "investigate", "ioId": me["id"]}, io)
    assert status == 201, fir
    soon, later = (now + dt.timedelta(days=2)).date(), (now + dt.timedelta(days=12)).date()
    for kind, day in (("prosecution_evidence", soon), ("arguments", later)):
        status, out = api.call("POST", f"/api/firs/{fir['id']}/court-events", {"kind": kind, "date": day.isoformat(),
                                                                                 "court": "Fictional Sessions Court", "caseNo": "SC 81/2026"}, io)
        assert status == 201, out
    status, out = api.call("POST", f"/api/firs/{fir['id']}/court-summons", {"witness": "Fictional Witness Calendar", "status": "sent",
                                                                              "date": now.date().isoformat()}, io)
    assert status == 201, out
    status, out = api.call("POST", "/api/duty-roster", {"stationId": me["station_id"], "officerId": me["id"], "date": soon.isoformat(),
                                                        "kind": "weekly_off"}, sho)
    assert status == 201, out

    sign_in(page, "io.cal", accounts["io.cal"])
    expect(page.get_by_role("link", name="Court calendar").first).to_be_attached()   # in the menu
    page.goto(page.url.split("#")[0] + "#/court-calendar")
    expect(page.get_by_role("heading", name="Court calendar", exact=True)).to_be_visible()
    first = page.get_by_role("table", name=f"Court dates on {soon.isoformat()}: 1").get_by_role("row").nth(1)
    expect(first).to_contain_text("FIR 81/2026")
    expect(first).to_contain_text("Critical")
    expect(first).to_contain_text("Fictional Sessions Court · SC 81/2026")
    expect(first).to_contain_text("Off or on leave that day")
    expect(first).to_contain_text("Weekly off")
    expect(first).to_contain_text("1 of 1 witness(es) not yet served")
    second = page.get_by_role("table", name=f"Court dates on {later.isoformat()}: 1").get_by_role("row").nth(1)
    expect(second).to_contain_text("Upcoming")
    expect(second).to_contain_text("No roster entry to compare yet")
    headings = page.get_by_role("heading", level=2)
    expect(headings).to_have_text([f"{soon.isoformat()} in 2 day(s)", f"{later.isoformat()} in 12 day(s)"])
    expect(page.get_by_text("Fictional Witness Calendar", exact=False)).to_have_count(0)   # counts only, never names
    first.get_by_role("link", name="Open the duty roster").click()
    expect(page).to_have_url(f"{page.url.split('#')[0]}#/roster")

    page.get_by_role("button", name="Sign out").click()
    sign_in(page, "io.cao", other["io.cao"])
    page.goto(page.url.split("#")[0] + "#/court-calendar")
    expect(page.get_by_text("No court date in your cases in the next 30 days.")).to_be_visible()
