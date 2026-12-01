"""The district view in a real browser against the real core: two fictional stations of one district, one with a notice reply
past its day and a case without an investigating officer, one with a reply due in two weeks. The SP sees both stations, the
late one first and red, and the two cases at risk with no addressee and no name; the link opens the case's readiness check.
The SHO has no such screen. Fictional data only."""
import datetime as dt
import secrets
from pathlib import Path

from playwright.sync_api import expect

from test_load_data import sign_in

IST = dt.timezone(dt.timedelta(hours=5, minutes=30))


def own_station(core, tag, roles):
    """A station in a district of this test's own, so no other test's cases are in the SP's view."""
    api, admin, password = core
    token = api.token(admin, password)
    status, station = api.call("POST", "/api/stations", {"stateCode": "IN", "district": "Fictional View District", "name": f"Fictional {tag} PS"}, token)
    assert status == 201, station
    accounts = {}
    for role in roles:
        username, pw = f"{role}.{tag}", secrets.token_urlsafe(18)
        status, out = api.call("POST", "/api/users", {"username": username, "password": pw, "fullName": f"Fictional {role.upper()}",
                                                      "rank": "Inspector", "role": role, "stationId": station["id"]}, token)
        assert status == 201, out
        accounts[username] = pw
    return accounts


def test_the_sp_compares_the_stations_of_the_district(core, page):
    api, _, _ = core
    first = own_station(core, "dva", ("io", "sp", "sho"))
    second = own_station(core, "dvb", ("io",))
    now = dt.datetime.now(IST).replace(microsecond=0)

    def case(tag, accounts, number, reply_in_days):
        io = api.token(f"io.{tag}", accounts[f"io.{tag}"])
        _, me = api.call("GET", "/api/me", token=io)
        status, fir = api.call("POST", "/api/firs", {
            "stationId": me["station_id"], "firYear": 2026, "firNo": number, "gdEntryNo": f"GD-{number}", "registeredAt": (now - dt.timedelta(days=20)).isoformat(),
            "informationReceivedAt": (now - dt.timedelta(days=20, hours=1)).isoformat(), "contentsOriginal": "Fictional information about a fictional theft.",
            "contentsLanguage": "en", "actionTaken": "investigate", "ioId": me["id"]}, io)
        assert status == 201, fir
        status, out = api.call("POST", f"/api/firs/{fir['id']}/notices", {
            "kind": "BNSS_94", "addressee": "Nodal Officer, Fictional District Bank", "itemsRequested": ["Fictional account statement"],
            "body": "Fictional request.", "status": "sent", "issuedAt": (now - dt.timedelta(days=10)).isoformat(),
            "replyDueOn": (now + dt.timedelta(days=reply_in_days)).date().isoformat()}, io)
        assert status == 201, out
        return fir

    late = case("dva", first, 61, -2)
    case("dvb", second, 62, 14)

    sign_in(page, "sp.dva", first["sp.dva"])
    expect(page.get_by_role("link", name="District view").first).to_be_attached()   # in the menu
    page.goto(page.url.split("#")[0] + "#/district")
    expect(page.get_by_role("heading", name="District view", exact=True)).to_be_visible()
    stations = page.get_by_role("table", name="Stations")
    expect(stations.get_by_role("row")).to_have_count(3)             # the header and the two stations of the district
    mine = stations.get_by_role("row").filter(has_text="Fictional dva PS")
    other = stations.get_by_role("row").filter(has_text="Fictional dvb PS")
    expect(mine).to_contain_text("Critical")
    expect(mine.get_by_role("cell").nth(2)).to_have_text("1")        # overdue
    expect(other).to_contain_text("Upcoming")
    expect(other.get_by_role("cell").nth(4)).to_have_text("1")       # due in 8 to 21 days
    cases = page.get_by_role("table", name="Cases overdue or due within 21 days")
    expect(cases.get_by_role("row")).to_have_count(3)
    row = cases.get_by_role("row").nth(1)                            # the late one first
    expect(row).to_contain_text("FIR 61/2026")
    expect(row).to_contain_text("Reply to a notice")
    expect(row).to_contain_text("2 days overdue")
    expect(cases.get_by_role("row").filter(has_text="FIR 62/2026")).to_contain_text("14 days left")
    expect(page.get_by_text("Fictional District Bank", exact=False)).to_have_count(0)   # no addressee, no name

    shots = Path(__file__).resolve().parents[2] / "apps/core/target/screens"   # to look at (build output, not kept)
    shots.mkdir(parents=True, exist_ok=True)
    page.set_viewport_size({"width": 390, "height": 844})
    assert page.evaluate("document.documentElement.scrollWidth <= window.innerWidth")   # fits a phone
    page.screenshot(path=str(shots / "district-390.png"), full_page=True)
    page.set_viewport_size({"width": 1280, "height": 900})
    page.screenshot(path=str(shots / "district-1280.png"), full_page=True)

    row.get_by_role("link", name="FIR 61/2026").click()
    expect(page).to_have_url(f"{page.url.split('#')[0]}#/firs/{late['id']}/readiness")

    page.get_by_role("button", name="Sign out").click()
    sign_in(page, "sho.dva", first["sho.dva"])
    expect(page.get_by_role("link", name="Supervisor review").first).to_be_attached()
    expect(page.get_by_role("link", name="District view")).to_have_count(0)
