"""Property out of the malkhana in a real browser against the real core: one seized item goes to a lab 40 days ago with no
report, another to court two days ago, a third goes to a lab and comes back. The malkhana keeper's screen shows the first
two, the long one first and red, and not the returned one; after the keeper writes the lab item back into the malkhana on
the property register it leaves the screen. An IO of another station sees nothing. Fictional data only."""
import datetime as dt
from pathlib import Path

from playwright.sync_api import expect

from test_load_data import setup_station, sign_in

IST = dt.timezone(dt.timedelta(hours=5, minutes=30))


def test_the_malkhana_keeper_sees_what_is_out_and_a_return_takes_it_off(core, page):
    api, _, _ = core
    accounts = setup_station(core, "pmo", roles=("io", "malkhana"))
    other = setup_station(core, "pmp", roles=("io",))
    io = api.token("io.pmo", accounts["io.pmo"])
    _, me = api.call("GET", "/api/me", token=io)
    now = dt.datetime.now(IST).replace(microsecond=0)
    status, fir = api.call("POST", "/api/firs", {
        "stationId": me["station_id"], "firYear": 2026, "firNo": 91, "gdEntryNo": "GD-91", "registeredAt": (now - dt.timedelta(days=60)).isoformat(),
        "informationReceivedAt": (now - dt.timedelta(days=60, hours=1)).isoformat(), "contentsOriginal": "Fictional information about a fictional theft.",
        "contentsLanguage": "en", "actionTaken": "investigate", "ioId": me["id"]}, io)
    assert status == 201, fir

    def item(label, description):
        status, out = api.call("POST", f"/api/firs/{fir['id']}/evidence", {
            "label": label, "description": description, "kind": "physical", "seizedAt": (now - dt.timedelta(days=50)).isoformat(),
            "seizureMemo": f"Seizure memo {label} (fictional)"}, io)
        assert status == 201, out
        return out["id"]

    def move(item_id, days_ago, place, where):
        status, out = api.call("POST", f"/api/firs/{fir['id']}/evidence/{item_id}/custody", {
            "at": (now - dt.timedelta(days=days_ago)).isoformat(), "handedBy": "HC Fictional Store", "receivedBy": "Fictional clerk",
            "location": where, "purpose": "Fictional purpose", "sealIntact": True, "place": place}, io)
        assert status == 201, out

    rod, phone, bag = item("P1", "Fictional iron rod"), item("P2", "Fictional handset"), item("P3", "Fictional bag")
    move(rod, 40, "lab", "Fictional forensic lab")
    move(phone, 2, "court", "Fictional court store")
    move(bag, 20, "lab", "Fictional forensic lab")
    move(bag, 10, "malkhana", "Fictional malkhana")

    sign_in(page, "malkhana.pmo", accounts["malkhana.pmo"])
    expect(page.get_by_role("link", name="Property out").first).to_be_attached()   # in the menu
    page.goto(page.url.split("#")[0] + "#/property-out")
    expect(page.get_by_role("heading", name="Property out of the malkhana")).to_be_visible()
    table = page.get_by_role("table", name="Items out and not yet back")
    expect(table.get_by_role("row")).to_have_count(3)
    first = table.get_by_role("row").nth(1)
    expect(first).to_contain_text("P1")
    expect(first).to_contain_text("Critical")
    expect(first).to_contain_text("40 days at a lab, no report written down")
    expect(first).to_contain_text("Fictional iron rod")
    expect(first).to_contain_text("Fictional forensic lab")
    second = table.get_by_role("row").nth(2)
    expect(second).to_contain_text("P2")
    expect(second).to_contain_text("In court")
    expect(second).to_contain_text("Out")
    expect(page.get_by_text("Fictional bag")).to_have_count(0)   # it came back
    expect(page.get_by_text("At a lab: 1")).to_be_visible()

    page.set_viewport_size({"width": 390, "height": 844})
    assert page.evaluate("document.documentElement.scrollWidth <= window.innerWidth")   # fits a phone
    shots = Path(__file__).resolve().parents[2] / "apps/core/target/screens"   # to look at (build output, not kept)
    shots.mkdir(parents=True, exist_ok=True)
    page.screenshot(path=str(shots / "property-out-390.png"), full_page=True)
    page.set_viewport_size({"width": 1280, "height": 900})
    page.screenshot(path=str(shots / "property-out-1280.png"), full_page=True)

    page.get_by_role("link", name="Open the case property register to write a hand-over").click()
    expect(page.get_by_role("heading", name="Case property (malkhana)")).to_be_visible()
    page.get_by_role("table", name="Seized items").get_by_role("button", name="P1").click()
    page.get_by_label("Handed over by").fill("Fictional lab clerk")
    page.get_by_label("Received by", exact=True).fill("HC Fictional Store")
    page.get_by_label("Where", exact=True).fill("Fictional malkhana")
    page.get_by_label("Why", exact=True).fill("Returned")
    page.get_by_role("button", name="Save hand-over").click()
    expect(page.get_by_text("In malkhana: 2")).to_be_visible()
    page.goto(page.url.split("#")[0] + "#/property-out")
    expect(page.get_by_role("table", name="Items out and not yet back").get_by_role("row")).to_have_count(2)
    expect(page.get_by_text("Fictional iron rod")).to_have_count(0)

    page.get_by_role("button", name="Sign out").click()
    sign_in(page, "io.pmp", other["io.pmp"])
    page.goto(page.url.split("#")[0] + "#/property-out")
    expect(page.get_by_text("No item of yours is out at a lab or a court.")).to_be_visible()
