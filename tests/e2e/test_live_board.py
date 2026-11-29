"""The station live board in a real browser against the real core: the SHO sees who is on duty now, the 112 event not yet
opened (not the one entered in the general diary), the accused in custody and the complaint waiting at the front desk,
without the caller's, informant's or accused person's name, and the board's read of the complaints is not logged as a
read of protected details. The IO sees the accused of the IO's case; the malkhana keeper, who registers no FIRs and is on
no case team, sees the 112 event but no complaints part and nobody in custody. Fits a phone. Fictional data
only."""
import datetime as dt

from playwright.sync_api import expect

from test_load_data import setup_station, sign_in

IST = dt.timezone(dt.timedelta(hours=5, minutes=30))
SHIFT = lambda h: "morning" if h < 14 else "evening" if h < 22 else "night"


def test_the_sho_sees_the_station_now_without_names(core, page):
    api, _, _ = core
    accounts = setup_station(core, "liv", roles=("sho", "io", "malkhana"))
    sho, io = api.token("sho.liv", accounts["sho.liv"]), api.token("io.liv", accounts["io.liv"])
    _, me = api.call("GET", "/api/me", token=sho)
    _, io_me = api.call("GET", "/api/me", token=io)
    station = me["station_id"]
    now = dt.datetime.now(IST).replace(microsecond=0)
    rostered = now.hour >= 6   # before 6 am the shift running is last night's, which can no longer be written
    if rostered:
        status, body = api.call("POST", "/api/duty-roster", {"stationId": station, "officerId": io_me["id"], "date": now.date().isoformat(),
                                                             "kind": "duty", "shift": SHIFT(now.hour), "post": "patrol"}, sho)
        assert status == 201, body

    ids = []
    for kind, place in (("accident", "Fictional Highway Junction"), ("dispute", "Fictional Bazaar Lane")):
        status, ev = api.call("POST", "/api/calls-112", {"stationId": station, "receivedAt": (now - dt.timedelta(minutes=20)).isoformat(),
                                                         "place": place, "kind": kind, "callerName": "Fictional Caller Name",
                                                         "callerContact": "90000 11111", "details": "Fictional words of the caller."}, sho)
        assert status == 201, ev
        ids.append(ev["id"])
    for path, body in ((f"/api/calls-112/{ids[1]}/acknowledge", {}), (f"/api/calls-112/{ids[1]}/open", {"as": "diary"})):
        status, out = api.call("POST", path, body, sho)
        assert status in (200, 201, 204), (path, out)

    status, complaint = api.call("POST", "/api/complaints", {"stationId": station, "receivedAt": (now - dt.timedelta(hours=1)).isoformat(),
                                                             "mode": "written", "informantName": "Fictional Informant Person",
                                                             "kind": "sexual_offence", "text": "Fictional words of the information.",
                                                             "textLanguage": "en"}, sho)
    assert status == 201, complaint

    status, fir = api.call("POST", "/api/firs", {
        "stationId": station, "firYear": 2026, "firNo": 81, "gdEntryNo": "GD-81", "registeredAt": (now - dt.timedelta(hours=6)).isoformat(),
        "informationReceivedAt": (now - dt.timedelta(hours=7)).isoformat(), "contentsOriginal": "Fictional information about a fictional theft.",
        "contentsLanguage": "en", "actionTaken": "investigate", "ioId": io_me["id"]}, sho)
    assert status == 201, fir
    status, person = api.call("POST", f"/api/firs/{fir['id']}/people", {"role": "accused", "label": "A1", "identityKnown": True, "fullName": "Fictional Held Person"}, io)
    assert status == 201, person
    status, arrest = api.call("POST", f"/api/firs/{fir['id']}/arrests", {
        "personId": person["id"], "arrestedAt": (now - dt.timedelta(hours=5)).isoformat(), "place": "Fictional Market",
        "grounds": ["Fictional ground"], "informedName": "Fictional Relative", "maxPunishment": "less_than_10_years"}, io)
    assert status == 201, arrest

    sign_in(page, "sho.liv", accounts["sho.liv"])
    expect(page.get_by_role("link", name="Station live board").first).to_be_attached()   # in the menu
    page.goto(page.url.split("#")[0] + "#/live")
    expect(page.get_by_role("heading", name="Station live board", exact=True)).to_be_visible()
    expect(page.get_by_text("Fictional IO (Inspector): Patrol" if rostered else "Nobody is rostered for this shift.")).to_be_visible()
    calls = page.get_by_role("region", name="Open 112 events: 1")
    expect(calls).to_contain_text("Fictional Highway Junction")
    expect(calls).to_contain_text("Not acknowledged")
    expect(calls).not_to_contain_text("Fictional Bazaar Lane")           # entered in the general diary: no longer open
    held = page.get_by_role("region", name="In custody in your cases: 1")
    expect(held).to_contain_text("A1")
    expect(held).to_contain_text("Produce by")
    desk = page.get_by_role("region", name="Complaints waiting at the front desk: 1")
    expect(desk).to_contain_text("Not yet signed")
    for name in ("Fictional Caller Name", "90000 11111", "Fictional words of the caller.", "Fictional Informant Person", "Fictional Held Person", "Fictional Relative"):
        expect(page.get_by_text(name)).to_have_count(0)
    expect(page.get_by_role("alert")).to_have_count(0)
    # the board asked for the complaints without names, so the SHO's look is not a read of the protected informant
    status, reads = api.call("GET", f"/api/protected-reads?stationId={station}", token=sho)
    assert status == 200, reads
    assert not [r for r in reads if r["what"] == "complaint_list"], reads
    page.set_viewport_size({"width": 390, "height": 844})
    assert page.evaluate("document.documentElement.scrollWidth") <= 390

    page.set_viewport_size({"width": 1280, "height": 900})
    page.get_by_role("button", name="Sign out").click()
    sign_in(page, "io.liv", accounts["io.liv"])
    page.goto(page.url.split("#")[0] + "#/live")
    expect(page.get_by_role("region", name="In custody in your cases: 1")).to_contain_text("A1")
    expect(page.get_by_role("region", name="Open 112 events: 1")).to_be_visible()
    expect(page.get_by_role("region", name="Complaints waiting at the front desk: 1")).to_be_visible()   # IOs register FIRs too

    page.get_by_role("button", name="Sign out").click()
    sign_in(page, "malkhana.liv", accounts["malkhana.liv"])
    page.goto(page.url.split("#")[0] + "#/live")
    expect(page.get_by_role("region", name="Open 112 events: 1")).to_be_visible()
    expect(page.get_by_text("No accused of your cases is in custody.")).to_be_visible()
    expect(page.get_by_role("region", name="Complaints waiting at the front desk", exact=False)).to_have_count(0)
