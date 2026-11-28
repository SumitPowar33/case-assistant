"""Custody clock in a real browser: the IO arrests two accused of a case, one remanded and one not yet produced; the clock
lists both, the not-yet-produced one first with its 24 hours, then the one remanded with the BNSS 187(3) last day; a release
takes a person off; an IO of another station sees nobody. Fictional data only."""
import datetime as dt

from playwright.sync_api import expect

from test_load_data import setup_station, sign_in

IST = dt.timezone(dt.timedelta(hours=5, minutes=30))


def test_the_io_sees_every_accused_in_custody_with_the_time_left(core, page):
    api, _, _ = core
    accounts = setup_station(core, "cus", roles=("io",))
    other = setup_station(core, "cut", roles=("io",))
    io = api.token("io.cus", accounts["io.cus"])
    _, me = api.call("GET", "/api/me", token=io)
    now = dt.datetime.now(IST).replace(microsecond=0)
    status, fir = api.call("POST", "/api/firs", {
        "stationId": me["station_id"], "firYear": 2026, "firNo": 71, "gdEntryNo": "GD-71", "registeredAt": (now - dt.timedelta(days=4)).isoformat(),
        "informationReceivedAt": (now - dt.timedelta(days=4, hours=1)).isoformat(), "contentsOriginal": "Fictional information about a fictional house theft.",
        "contentsLanguage": "en", "actionTaken": "investigate", "ioId": me["id"]}, io)
    assert status == 201, fir
    arrests = {}
    for label, hours_ago, remand in (("A1", 72, (now - dt.timedelta(days=1)).date()), ("A2", 20, None), ("A3", 30, (now - dt.timedelta(days=1)).date())):
        status, person = api.call("POST", f"/api/firs/{fir['id']}/people", {"role": "accused", "label": label, "identityKnown": True, "fullName": f"Fictional {label}"}, io)
        assert status == 201, person
        status, arrest = api.call("POST", f"/api/firs/{fir['id']}/arrests", {
            "personId": person["id"], "arrestedAt": (now - dt.timedelta(hours=hours_ago)).isoformat(), "place": "Fictional Market",
            "grounds": ["Fictional ground"], "informedName": "Fictional Relative", "firstRemandOn": remand and remand.isoformat(),
            "maxPunishment": "less_than_10_years"}, io)
        assert status == 201, arrest
        arrests[label] = arrest["id"]
    status, _ = api.call("POST", f"/api/firs/{fir['id']}/arrests/{arrests['A3']}/release", {"releasedOn": now.date().isoformat(), "basis": "bail"}, io)
    assert status == 204

    sign_in(page, "io.cus", accounts["io.cus"])
    expect(page.get_by_role("link", name="Custody clock").first).to_be_attached()   # in the menu
    page.goto(page.url.split("#")[0] + "#/custody")
    expect(page.get_by_role("heading", name="Custody clock")).to_be_visible()
    table = page.get_by_role("table", name="Accused in custody: 2")
    rows = table.get_by_role("row")
    expect(rows).to_have_count(3)                                    # header, A2, A1; the released A3 is gone
    expect(rows.nth(1)).to_contain_text("A2")
    expect(rows.nth(1)).to_contain_text("Not yet produced before the Magistrate")
    expect(rows.nth(1)).to_contain_text("20 hours since arrest")
    expect(rows.nth(1)).to_contain_text("Critical")                  # under 6 hours of the 24 left
    last_day = (now - dt.timedelta(days=1)).date() + dt.timedelta(days=59)
    expect(rows.nth(2)).to_contain_text("A1")
    expect(rows.nth(2)).to_contain_text(f"Chargesheet by {last_day.isoformat()}")
    expect(rows.nth(2)).to_contain_text("58 days left")
    expect(rows.nth(2)).to_contain_text("First remand recorded after the 24 hours")   # remanded the day after the 24 hours ran out
    expect(page.get_by_text("Fictional A1")).to_have_count(0)        # labels only, never names
    rows.nth(2).get_by_role("link", name="FIR 71/2026").click()
    expect(page).to_have_url(f"{page.url.split('#')[0]}#/firs/{fir['id']}/arrests")

    page.get_by_role("button", name="Sign out").click()
    sign_in(page, "io.cut", other["io.cut"])
    page.goto(page.url.split("#")[0] + "#/custody")
    expect(page.get_by_text("No accused of your cases is in custody.")).to_be_visible()
