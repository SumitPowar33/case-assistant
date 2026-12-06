"""Checks every playbook in packs/*/playbooks is well formed. Stdlib only."""
import json
import pathlib
import re
import unicodedata

import pytest

ROOT = pathlib.Path(__file__).parents[1]
PLAYBOOKS = sorted(ROOT.glob("*/playbooks/*.json"))
ID = re.compile(r"^[a-z][a-z0-9_]*$|^[a-z][a-z0-9-]*$")
NOTICE_KINDS = {"BNSS_94", "BNSS_35_3", "BNSS_179", "follow_up"}  # must match V1__core.sql
SEVERITIES = {"critical", "high", "medium"}
# a charge is a section the officer can add to an FIR: an act fir_section takes (V1__core.sql) and a section (Playbooks.check)
NATIONAL_ACTS = ["BNS", "IPC", "IT Act", "NDPS Act", "POCSO Act", "Arms Act", "SC/ST Act", "Other"]
CHARGE_LAW = re.compile(r"^(BNS|IPC|IT Act|NDPS Act|POCSO Act|Arms Act|SC/ST Act|Other) [0-9][0-9A-Za-z()/.-]*$")
STATE_ACT = re.compile(r"^[A-Z][A-Za-z/-]*( [A-Za-z/-]+)* Act$")   # V57 state_act, Modules.ACT


def own_acts(module):
    return json.loads((ROOT / module / "module.json").read_text(encoding="utf-8")).get("acts", [])


def charge_law_ok(law, acts):
    """Playbooks.check: one of these acts, a space, a section."""
    return any(law.startswith(a + " ") and re.fullmatch(r"[0-9][0-9A-Za-z()/.-]*", law[len(a) + 1:]) for a in acts)


def test_there_is_at_least_one_playbook():
    assert PLAYBOOKS


@pytest.mark.parametrize("path", PLAYBOOKS, ids=lambda p: p.name)
def test_playbook_shape(path):
    pb = json.loads(path.read_text(encoding="utf-8"))
    for key in ("id", "version", "status", "charges", "rules", "tasks"):
        assert key in pb, key
    assert pb["status"] in {"draft", "approved", "retired"}
    if pb["status"] == "draft":
        assert pb.get("review_note"), "draft playbooks must say who must review them"
    seen = set()
    for ch in pb["charges"]:
        assert ID.match(ch["id"]) and ch["id"] not in seen
        seen.add(ch["id"])
        assert charge_law_ok(ch["law"], NATIONAL_ACTS + own_acts(path.parents[1].name)), ch["law"]
        assert ch["ingredients"], ch["id"]
        ing_ids = [i["id"] for i in ch["ingredients"]]
        assert len(ing_ids) == len(set(ing_ids))
        for ing in ch["ingredients"]:
            assert ing["text"] and ing["proof"]
    rule_ids = [r["id"] for r in pb["rules"]]
    assert len(rule_ids) == len(set(rule_ids))
    for r in pb["rules"]:
        assert r["severity"] in SEVERITIES and r["text"]
    task_ids = [t["id"] for t in pb["tasks"]]
    assert len(task_ids) == len(set(task_ids))
    for t in pb["tasks"]:
        if "notice_kind" in t:
            assert t["notice_kind"] in NOTICE_KINDS


@pytest.mark.parametrize("law,ok", [
    ("BNS 318(4)", True), ("IT Act 66D", True), ("SC/ST Act 3(1)(r)", True), ("BNSS 173", False), ("BSA 63", False),
    ("BNS", False), ("BNS  318", False), ("BNS 318 (4)", False), ("IT 66D", False),
])
def test_a_charge_law_is_an_act_of_the_fir_and_a_section(law, ok):
    assert bool(CHARGE_LAW.match(law)) is ok


def test_no_ai_judgement_words():
    """Playbooks guide evidence collection; they must never score guilt or credibility."""
    banned = re.compile(r"\b(guilty|credib\w*|truthful|liar|probability of guilt|risk score)\b", re.I)
    for path in PLAYBOOKS:
        assert not banned.search(path.read_text(encoding="utf-8")), path.name


def test_punishment_tables_use_known_classes():
    classes = {"death", "life", "10_years_or_more", "less_than_10_years"}  # must match V1__core.sql
    for path in ROOT.glob("*/punishments.json"):
        t = json.loads(path.read_text(encoding="utf-8"))
        assert t["status"] != "draft" or t.get("review_note"), "draft tables must say who reviews them"
        assert t["sections"] and set(t["sections"].values()) <= classes
        assert not set(t["sections"]) & set(t.get("no_penalty_of_their_own", []))


def test_a_state_module_adds_punishments_only_for_sections_the_national_table_does_not_name():
    # Punishments.java refuses the same at start-up: a state cannot give a national section another class,
    # lighter or heavier, or take it out of the table.
    nat = json.loads((ROOT / "IN" / "punishments.json").read_text(encoding="utf-8"))
    national = set(nat["sections"]) | set(nat.get("no_penalty_of_their_own", []))
    for path in ROOT.glob("*/punishments.json"):
        if path.parent.name == "IN":
            continue
        t = json.loads(path.read_text(encoding="utf-8"))
        named = set(t.get("sections", {})) | set(t.get("no_penalty_of_their_own", []))
        assert not named & national, f"{path.parent.name} changes national sections {sorted(named & national)}"


def test_a_state_punishment_table_names_only_sections_of_its_own_state_laws():
    # A state table holds only for FIRs of its own state, so it may only name the laws its module.json declares.
    for path in ROOT.glob("*/punishments.json"):
        if path.parent.name == "IN":
            continue
        acts = json.loads((path.parent / "module.json").read_text(encoding="utf-8")).get("acts", [])
        t = json.loads(path.read_text(encoding="utf-8"))
        for key in set(t.get("sections", {})) | set(t.get("no_penalty_of_their_own", [])):
            assert any(key.startswith(a + " ") for a in acts), f"{path.parent.name}: {key} is not a section of its own laws"


def test_the_mh_table_gives_mpid_3_the_60_day_class_and_leaves_mcoca_to_the_officer():
    # decision 19: MPID Act 3 is three to six years (60 days, BNSS 187(3)); the MCOC Act has its own limit (MCOC 21)
    t = json.loads((ROOT / "MH" / "punishments.json").read_text(encoding="utf-8"))
    assert t["sections"]["MPID Act 3"] == "less_than_10_years"
    assert not any(k.startswith("MCOC Act") for k in t["sections"])


def test_roles_files_use_declared_permissions_and_valid_scopes():
    files = sorted(ROOT.glob("*/roles.json"))
    assert files
    declared = set()
    for path in files:
        declared |= set(json.loads(path.read_text(encoding="utf-8"))["permissions"])
    for path in files:
        data = json.loads(path.read_text(encoding="utf-8"))
        for code, role in data["roles"].items():
            assert re.fullmatch(r"[a-z][a-z_]{1,29}", code), code
            assert role["case_scope"] in {"none", "station", "district"}, code
            assert isinstance(role["station_required"], bool) and role["label"]
            assert set(role["permissions"]) <= declared, code


def test_policies_have_a_default_inside_their_bounds():
    for path in ROOT.glob("*/policies.json"):
        data = json.loads(path.read_text(encoding="utf-8"))
        assert data["module"] == path.parent.name
        assert data.get("policies") or data.get("state_values")
        for key, p in data.get("policies", {}).items():
            assert re.fullmatch(r"[a-z][a-z_.]{1,59}", key), key
            assert p["label"] and p["min"] <= p["default"] <= p["max"], key


def test_every_policy_the_core_reads_is_declared_nationally_with_the_same_default():
    """The core reads a policy with its default written in SQL (effective_policy_days(station, 'key', default)); the
    national pack must declare that key with that default, which is also its loosest value (weekly review 5 Dec 2026)."""
    national = json.loads((ROOT / "IN" / "policies.json").read_text(encoding="utf-8"))["policies"]
    core = ROOT.parent / "apps" / "core" / "src" / "main"
    read = {(k, int(n)) for f in list(core.rglob("*.java")) + list(core.rglob("*.sql"))
            for k, n in re.findall(r"effective_policy_days\([^,()]+(?:\([^()]*\))?, *'([a-z_]+)', *(\d+)\)", f.read_text(encoding="utf-8"))}
    assert ("expert_reminder_days", 30) in read and ("victim_update_days", 90) in read
    for key, default in read:
        assert key in national, key
        assert national[key]["default"] == default == national[key]["max"], key


def test_state_values_only_make_a_declared_policy_stricter():
    """The same rules Policies.java checks at start-up: a state module, a declared key, min <= value <= default, a reason."""
    declared = {}
    for path in ROOT.glob("*/policies.json"):
        declared |= json.loads(path.read_text(encoding="utf-8")).get("policies", {})
    for path in ROOT.glob("*/policies.json"):
        data = json.loads(path.read_text(encoding="utf-8"))
        if data.get("state_values"):
            assert data["module"] != "IN", "the national module sets defaults, not state values"
        for key, v in data.get("state_values", {}).items():
            assert key in declared, key
            assert isinstance(v["value"], int) and declared[key]["min"] <= v["value"] <= declared[key]["default"], key
            assert len(v["reason"].strip()) >= 10, key


def test_maharashtra_asks_a_second_person_to_approve_imports():
    """Owner decision of 30 Oct 2026 for the pilot state."""
    mh = json.loads((ROOT / "MH" / "policies.json").read_text(encoding="utf-8"))
    assert mh["state_values"]["import_self_approval"]["value"] == 0


IMPORT_FIELDS = {  # must match what FirImport.check, ArrestImport.check, ChargesheetImport.check, EvidenceImport.check and NoticeImport.check read
    "fir": {"fir_no", "fir_year", "registered_at", "information_received_at", "gd_entry_no", "sections", "complaint_text",
            "io_username", "complainant_name", "victim_names", "accused_names", "witness_names", "status", "zero_fir",
            "outside_limits_place", "source_key"},
    "arrest": {"fir_no", "fir_year", "accused_name", "accused_label", "arrested_at", "place", "grounds", "informed_name",
               "informed_contact", "arresting_officer", "first_remand_on", "max_punishment", "released_on", "release_basis",
               "source_key"},
    "chargesheet": {"fir_no", "fir_year", "report_no", "filed_on", "court", "accused_names", "source_key"},
    "evidence": {"fir_no", "fir_year", "label", "kind", "description", "seized_at", "seizure_memo", "seal_no", "esakshya_id",
                 "sha256", "source_key"},
    "notice": {"fir_no", "fir_year", "kind", "addressee", "issued_on", "items_requested", "reply_due_on", "status", "signed_by",
               "body", "source_key"}}
IMPORT_REQUIRED = {"fir": {"fir_no", "registered_at"}, "arrest": {"fir_no", "accused_name", "arrested_at"},
                   "chargesheet": {"fir_no", "report_no", "filed_on", "accused_names"},
                   "evidence": {"fir_no", "label", "kind", "seized_at"},
                   "notice": {"fir_no", "kind", "addressee", "issued_on"}}


def test_import_profiles_name_known_fields_and_do_not_share_aliases():
    files = sorted(ROOT.glob("*/import-profiles/*.json"))
    assert files
    for path in files:
        p = json.loads(path.read_text(encoding="utf-8"))
        assert p["entity"] in IMPORT_FIELDS and p["id"] == path.stem and p["label"]
        assert set(p["fields"]) <= IMPORT_FIELDS[p["entity"]], path
        assert IMPORT_REQUIRED[p["entity"]] <= {k for k, f in p["fields"].items() if f.get("required")}, "key fields stay required"
        seen = {}
        for field, f in p["fields"].items():
            assert f["aliases"], field
            for alias in f["aliases"]:
                key = re.sub(r"[\s_\-]+", "", alias.lower())
                assert seen.setdefault(key, field) == field, f"alias {alias!r} is used for two fields"


def test_law_concordance_is_a_labelled_draft_hint():
    section = r"\d+[A-Z]?(\(\d+\))?"
    for path in ROOT.glob("*/law-concordance.json"):
        t = json.loads(path.read_text(encoding="utf-8"))
        assert t["status"] == "draft" and "Advisory" in t["note"] and t["module"] == path.parent.name
        assert t["sections"]
        seen = set()
        for e in t["sections"]:
            assert e["law"] in {"IPC", "CrPC", "IEA"} and re.fullmatch(section, e["old"]) and e["what"].strip()
            assert e["new"] is None or re.fullmatch(section, e["new"]), e
            assert set(e) <= {"law", "old", "new", "what", "partial"} and e.get("partial", True) is True
            assert (e["law"], e["old"]) not in seen, f"{e['law']} {e['old']} is listed twice"
            seen.add((e["law"], e["old"]))
        assert {e["law"] for e in t["sections"]} == {"IPC", "CrPC", "IEA"}, "all three old laws are in the table"
        # the sections the importer and the first demo case rely on
        ipc = {e["old"]: e["new"] for e in t["sections"] if e["law"] == "IPC"}
        assert ipc["302"] == "103" and ipc["420"] == "318" and ipc["498A"] == "85"


def test_only_supervising_roles_and_the_state_admin_may_load_records():
    roles = json.loads((ROOT / "IN/roles.json").read_text(encoding="utf-8"))["roles"]
    assert {c for c, r in roles.items() if "import.run" in r["permissions"]} == {"sho", "sp", "state_admin"}


def test_only_supervisors_see_who_read_protected_victim_details():
    """The read log of protected details is for those above the readers: the SHO, the SP and the state admin, never an
    IO, the front desk or the malkhana; and a role that audits must have a reach (a case scope, or admin of its state)."""
    roles = json.loads((ROOT / "IN/roles.json").read_text(encoding="utf-8"))["roles"]
    auditors = {c for c, r in roles.items() if "audit.read_protected" in r["permissions"]}
    assert auditors == {"sho", "sp", "state_admin"}
    assert all(roles[c]["case_scope"] != "none" or "admin.manage" in roles[c]["permissions"] for c in auditors)


PACK_DIRS = sorted(p for p in ROOT.iterdir() if p.is_dir() and p.name not in {"tests", "__pycache__"})


@pytest.mark.parametrize("folder", PACK_DIRS, ids=lambda p: p.name)
def test_every_pack_has_a_module_manifest(folder):
    """packs/{id}/module.json: the same rules the core app checks at start-up (Modules.java)."""
    m = json.loads((folder / "module.json").read_text(encoding="utf-8"))
    assert m["id"] == folder.name and re.fullmatch(r"[A-Z]{2,3}", m["id"])  # must match state_pack.code in V1__core.sql
    assert m["name"].strip() and str(m["version"]).strip()
    assert m["languages"] and all(re.fullmatch(r"[a-z]{2,3}", lang) for lang in m["languages"])
    known = {p.name for p in PACK_DIRS}
    assert set(m.get("depends", [])) <= known - {m["id"]}
    assert m["id"] == "IN" or "IN" in m["depends"], "every module builds on the national module"
    roles = folder / "roles.json"
    if roles.exists():
        assert json.loads(roles.read_text(encoding="utf-8"))["module"] == m["id"]


def test_the_national_module_is_there():
    assert (ROOT / "IN" / "module.json").exists()


def test_import_profile_ids_are_unique_across_modules_and_made_up_layouts_say_so():
    files = sorted(ROOT.glob("*/import-profiles/*.json"))
    ids = [json.loads(p.read_text(encoding="utf-8"))["id"] for p in files]
    assert len(ids) == len(set(ids)), "the core app refuses to start on a profile id used twice"
    for path in files:
        p = json.loads(path.read_text(encoding="utf-8"))
        if "fictional" in p["id"]:
            assert "MADE-UP" in p["label"] and p["note"].startswith("FICTIONAL"), path.name


def test_complaint_kinds_are_well_formed_and_marked_as_draft_until_reviewed():
    """packs/*/complaint-kinds.json: the front-desk kinds and their golden-hour steps (ComplaintKinds checks the same at start-up)."""
    seen = set()
    for path in sorted(ROOT.glob("*/complaint-kinds.json")):
        f = json.loads(path.read_text(encoding="utf-8"))
        assert f["module"] == path.parent.name and f["status"] == "draft" and f["review_note"]
        for kid, k in f["kinds"].items():
            assert re.fullmatch(r"[a-z][a-z_]{1,59}", kid) and kid not in seen and k["label"].strip(), kid
            seen.add(kid)
            ids = [s["id"] for s in k["steps"]]
            assert len(ids) == len(set(ids)), kid
            for s in k["steps"]:
                assert re.fullmatch(r"[a-z][a-z0-9_]{1,59}", s["id"]) and s["text"].strip()
                assert isinstance(s.get("within_minutes", 0), int) and s.get("within_minutes", 0) >= 0
    assert "other" in seen and "cyber_financial_fraud" in seen


def test_the_high_alert_kinds_have_first_hours_steps_and_each_deadline_is_reasoned():
    """Item 15 (plan section 6): missing child, kidnapping for ransom and death in custody each carry a golden-hour checklist; the
    custody death's Magistrate and post-mortem steps cite BNSS 196, and none of these kinds hides the front desk's text."""
    kinds = json.loads((ROOT / "IN" / "complaint-kinds.json").read_text(encoding="utf-8"))["kinds"]
    assert {"missing_child", "kidnapping_for_ransom", "custodial_death"} <= set(kinds)
    for kid in ("missing_child", "kidnapping_for_ransom", "custodial_death"):
        assert len(kinds[kid]["steps"]) >= 4 and not kinds[kid].get("protects_identity"), kid
        assert any(0 < s.get("within_minutes", 0) <= 120 for s in kinds[kid]["steps"]), kid
    custody = {s["id"]: s for s in kinds["custodial_death"]["steps"]}
    assert custody["inform_magistrate"]["basis"] == "BNSS 196" and custody["post_mortem"]["within_minutes"] == 1440
    assert {"record_description", "track_child", "juvenile_unit"} <= {s["id"] for s in kinds["missing_child"]["steps"]}


def test_the_kinds_naming_a_protected_victim_protect_identity():
    """Before an FIR, only these kinds keep the information from the front desk: sexual offences (BNS 72, POCSO 23) and acid
    attacks (decision 4 of 2 Nov 2026). The flag is a boolean; a state module may add a protected kind, never redeclare one."""
    protected = set()
    for path in sorted(ROOT.glob("*/complaint-kinds.json")):
        for kid, k in json.loads(path.read_text(encoding="utf-8"))["kinds"].items():
            assert isinstance(k.get("protects_identity", False), bool), kid
            if k.get("protects_identity"):
                protected.add(kid)
                assert any(s["id"] == "protect_identity" for s in k["steps"]), kid
    assert {"sexual_offence", "acid_attack"} <= protected and "hurt" not in protected


SCRIPT = {"hi": 0x900, "mr": 0x900, "bn": 0x980, "pa": 0xA00, "gu": 0xA80, "or": 0xB00, "ta": 0xB80, "te": 0xC00, "kn": 0xC80, "ml": 0xD00}


def test_glossary_is_a_labelled_draft_with_every_term_in_its_own_script():
    """packs/*/glossary.json: one word per legal term in every Indian language of the national module (Glossary checks the shape at start-up)."""
    langs = set(json.loads((ROOT / "IN" / "module.json").read_text(encoding="utf-8"))["languages"]) - {"en"}
    assert langs == set(SCRIPT)
    files = sorted(ROOT.glob("*/glossary.json"))
    assert ROOT / "IN" / "glossary.json" in files
    seen = set()
    for path in files:
        f = json.loads(path.read_text(encoding="utf-8"))
        assert f["module"] == path.parent.name
        assert f["status"] == "reviewed" or (f["status"] == "draft" and "not reviewed" in f["review_note"]), path
        for e in f["entries"]:
            assert re.fullmatch(r"[a-z][a-z0-9_]{1,59}", e["id"]) and e["id"] not in seen, e["id"]
            seen.add(e["id"])
            assert e["term"].strip() and e["meaning"].strip(), e["id"]
            assert re.fullmatch(r"(BNSS|BNS|BSA) \d+(\(\w+\))*", e.get("law", "BNS 1")), e["id"]
            assert set(e["terms"]) == langs, e["id"]
            for lang, word in e["terms"].items():
                # every letter in the script of its language (a word pasted into the wrong language is caught);
                # digits, spaces, brackets and hyphens may stand between, and the joiners that some scripts need
                letters = [ch for ch in word if ch not in " 0123456789()-‌‍"]
                assert letters and all(SCRIPT[lang] <= ord(ch) < SCRIPT[lang] + 0x80 for ch in letters), (e["id"], lang, word)
    assert {"fir", "remand", "default_bail", "closure_report", "electronic_record_certificate"} <= seen


def test_screen_labels_use_the_glossary_word():
    """A glossary entry's screen_keys name screen texts that are exactly that term, so the screens and the glossary agree."""
    i18n = ROOT.parent / "apps" / "web" / "src" / "i18n"
    catalogs = {p.stem: json.loads(p.read_text(encoding="utf-8")) for p in i18n.glob("*.json")}
    checked = 0
    for path in sorted(ROOT.glob("*/glossary.json")):
        for e in json.loads(path.read_text(encoding="utf-8"))["entries"]:
            for key in e.get("screen_keys", []):
                assert catalogs["en"][key].lower() == e["term"].lower(), (e["id"], key)
                for lang, word in e["terms"].items():
                    assert catalogs[lang][key] == word, (e["id"], key, lang, catalogs[lang][key], word)
                    checked += 1
    assert checked >= 50


def test_only_station_and_district_heads_approve_a_final_report():
    """The SHO and the SP approve a chargesheet draft; the role needs a reach over cases (a case scope), so the
    approval is limited to the station or district it belongs to. An IO, the front desk, the malkhana and the state
    admin never approve."""
    roles = json.loads((ROOT / "IN/roles.json").read_text(encoding="utf-8"))["roles"]
    approvers = {c for c, r in roles.items() if "chargesheet.approve" in r["permissions"]}
    assert approvers == {"sho", "sp"}
    assert all(roles[c]["case_scope"] in {"station", "district"} for c in approvers)


def test_the_district_view_is_for_a_role_with_a_district_reach():
    """Plan section 10, screen 7: the district view compares stations, so only a role whose case reach is a district holds it."""
    roles = json.loads((ROOT / "IN/roles.json").read_text(encoding="utf-8"))["roles"]
    viewers = {c for c, r in roles.items() if "district.view" in r["permissions"]}
    assert viewers == {"sp"}
    assert all(roles[c]["case_scope"] == "district" for c in viewers)


def test_acting_charge_is_given_by_the_roles_that_reach_a_station_and_held_by_a_station_role():
    """Acting charge (decision 2, 2 Nov 2026): only roles with a reach over a station (a district or the whole state) give it; the
    role that can be held is a station role that leads cases; nobody who can give it is a role without a reach."""
    roles = json.loads((ROOT / "IN/roles.json").read_text(encoding="utf-8"))["roles"]
    givers = {c for c, r in roles.items() if "acting.grant" in r["permissions"]}
    held = {c for c, r in roles.items() if "acting.allowed" in r["permissions"]}
    assert givers == {"sp", "state_admin"}
    assert held == {"sho"}
    assert all(roles[c]["case_scope"] == "station" and "case.lead" in roles[c]["permissions"] for c in held)
    assert all(roles[c]["case_scope"] == "district" or "admin.manage" in roles[c]["permissions"] for c in givers)
    assert not givers & held


def test_the_duty_roster_is_written_by_a_station_role_and_never_by_a_role_without_a_station_reach():
    """Item 16: only roles that run one station (or act for it) hold roster.manage; no role that rates or judges gets it."""
    roles = json.loads((ROOT / "IN/roles.json").read_text(encoding="utf-8"))["roles"]
    writers = {c for c, r in roles.items() if "roster.manage" in r["permissions"]}
    assert writers == {"sho"}
    assert all(roles[c]["case_scope"] == "station" for c in writers)


def test_112_events_are_handled_by_the_front_desk_and_the_officer_in_charge_only():
    """Item 15: the duty officer (front desk, SHO) writes, acknowledges and opens a station's 112 events; both may register FIRs."""
    roles = json.loads((ROOT / "IN/roles.json").read_text(encoding="utf-8"))["roles"]
    handlers = {c for c, r in roles.items() if "call112.handle" in r["permissions"]}
    assert handlers == {"front_desk", "sho"}
    assert all("fir.register" in roles[c]["permissions"] for c in handlers)   # opening one as a complaint needs it


def test_state_laws_are_named_by_state_modules_only_once_and_never_a_national_act():
    # Modules.java refuses the same at start-up; V57 refuses it in the database
    seen = {}
    for path in sorted(ROOT.glob("*/module.json")):
        acts = own_acts(path.parent.name)
        if path.parent.name == "IN":
            assert not acts, "the national acts are fixed in V1"
        for act in acts:
            assert STATE_ACT.match(act) and len(act) <= 40 and act not in NATIONAL_ACTS, act
            assert act not in seen, f"{act} is a law of {seen.get(act)} already"
            seen[act] = path.parent.name


@pytest.mark.parametrize("law,acts,ok", [
    ("MPID Act 3", NATIONAL_ACTS + ["MPID Act"], True), ("MPID Act 3", NATIONAL_ACTS, False),
    ("BNS 318(4)", NATIONAL_ACTS + ["MPID Act"], True), ("MPID Act", NATIONAL_ACTS + ["MPID Act"], False),
])
def test_a_state_playbook_may_name_its_own_state_laws(law, acts, ok):
    assert charge_law_ok(law, acts) is ok


def test_a_state_playbook_only_adds_to_a_national_charge():
    # Playbooks.java: a charge of a law a national playbook covers keeps every national ingredient unchanged
    national = {}
    for path in sorted((ROOT / "IN" / "playbooks").glob("*.json")):
        for ch in json.loads(path.read_text(encoding="utf-8"))["charges"]:
            national.setdefault(ch["law"], ch)
    for path in PLAYBOOKS:
        if path.parents[1].name == "IN":
            continue
        for ch in json.loads(path.read_text(encoding="utf-8"))["charges"]:
            for ing in national.get(ch["law"], {}).get("ingredients", []):
                assert any(i["id"] == ing["id"] and i["text"] == ing["text"] and set(ing["proof"]) <= set(i["proof"])
                           for i in ch["ingredients"]), (path.name, ch["id"], ing["id"])


def test_playbook_ids_are_unique_across_modules():
    ids = [json.loads(p.read_text(encoding="utf-8"))["id"] for p in PLAYBOOKS]
    assert len(ids) == len(set(ids))


def test_the_mcoc_playbook_keeps_the_approvals_the_act_requires():
    # MCOC Act 23: no information recorded without a DIG's prior approval, an investigating officer of DySP/ACP rank,
    # no cognizance without an Additional DGP's sanction; 21(2): 90 days, extended only by the Special Court to 180.
    pb = json.loads((ROOT / "MH" / "playbooks" / "mh-organised-crime.v1.json").read_text(encoding="utf-8"))
    rules = {r["source"]: r for r in pb["rules"]}
    for source in ("MCOC Act 23(1)(a)", "MCOC Act 23(1)(b)", "MCOC Act 23(2)"):
        assert rules[source]["severity"] == "critical", source
    assert "Deputy Inspector General" in rules["MCOC Act 23(1)(a)"]["text"]
    assert "Additional Director General" in rules["MCOC Act 23(2)"]["text"]
    assert "180 days" in rules["MCOC Act 21(2)"]["text"] and "Special Court" in rules["MCOC Act 21(2)"]["text"]
    assert "MCOC Act" in own_acts("MH")
    assert all(c["law"].startswith("MCOC Act ") for c in pb["charges"])
    main = next(c for c in pb["charges"] if c["law"] == "MCOC Act 3(1)(ii)")
    cua = next(i for i in main["ingredients"] if i["id"] == "continuing_unlawful_activity")
    assert "more than one charge-sheet" in cua["text"] and "ten years" in cua["text"]
    assert "earlier_chargesheets_certified" in cua["proof"]


def test_the_prohibition_playbook_is_a_draft_that_leaves_out_what_it_cannot_cite():
    # clause letters and punishments of sections 65 and 66 are not in it until a reviewer adds them
    pb = json.loads((ROOT / "MH" / "playbooks" / "mh-prohibition.v1.json").read_text(encoding="utf-8"))
    assert pb["status"] == "draft" and "NOT included" in pb["review_note"]
    assert "Maharashtra Prohibition Act" in own_acts("MH")
    assert [c["law"] for c in pb["charges"]] == ["Maharashtra Prohibition Act 65"]
    rules = {r["id"]: r for r in pb["rules"]}
    assert rules["sample_sealed"]["severity"] == "critical" and "Chemical Analyser" in rules["sample_sealed"]["text"]
    assert rules["electronic_record_certificate"]["severity"] == "critical"
    ing = {i["id"]: i for i in pb["charges"][0]["ingredients"]}
    assert "chemical_analysis_report" in ing["intoxicant"]["proof"]


def test_cdr_layouts_are_a_draft_whose_column_names_and_call_types_each_mean_one_thing():
    # CdrController finds the columns of an operator's call records file by these names: one name must not feed two fields
    files = sorted(ROOT.glob("*/cdr-layouts.json"))
    assert files, "the national module names the CDR columns"
    for path in files:
        layout = json.loads(path.read_text(encoding="utf-8"))
        assert layout["status"] == "draft" and "made-up" in layout["note"].lower()
        norm = lambda s: re.sub(r"[\s_\-()]+", "", s.lower())
        names = [norm(a) for f in layout["fields"].values() for a in f["aliases"]]
        assert len(names) == len(set(names)), f"{path}: a column name feeds two fields"
        assert {"other", "duration", "type"} <= {k for k, f in layout["fields"].items() if f.get("required")}
        assert set(layout["types"]) == {"call_out", "call_in", "sms_out", "sms_in"}
        words = [norm(w) for ws in layout["types"].values() for w in ws]
        assert len(words) == len(set(words)), f"{path}: a call type word means two things"


def shown_texts(pb):
    """The playbook texts a screen shows: what it applies to, the charges' labels, the ingredients and the rules."""
    return ([pb["applies_to"]] + [c["label"] for c in pb["charges"]] + [i["text"] for c in pb["charges"] for i in c["ingredients"]]
            + [r["text"] for r in pb["rules"]])


def references(text):
    """Every number (Indian-script digits read as digits) and law code of a text, so a translation cannot change a section or a day."""
    plain = "".join(str(unicodedata.digit(ch)) if ch.isdigit() else ch for ch in text)
    return sorted(re.findall(r"\d+|BNSS|BNS|BSA|IPC|MPID|MCOC", plain))


def test_every_playbook_has_a_marathi_draft_of_each_shown_text_with_the_same_numbers_and_laws():
    """packs/{module}/playbook-texts/{playbook}.{language}.json (decision 5 of 2 Nov: Marathi first, a draft until a prosecutor has
    checked it). The key is the English text itself, so a changed playbook text can never keep an old translation."""
    playbooks = {(p.parents[1].name, json.loads(p.read_text(encoding="utf-8"))["id"]): json.loads(p.read_text(encoding="utf-8")) for p in PLAYBOOKS}
    marathi = set()
    for path in sorted(ROOT.glob("*/playbook-texts/*.json")):
        f = json.loads(path.read_text(encoding="utf-8"))
        key = (path.parents[1].name, f["playbook"])
        assert key in playbooks, f"{path}: no such playbook in this module"
        assert path.name == f"{f['playbook']}.{f['language']}.json" and f["language"] in SCRIPT, path
        assert f["status"] == "reviewed" or (f["status"] == "draft" and "not reviewed" in f["review_note"]), path
        pb = playbooks[key]
        assert set(f["texts"]) == set(shown_texts(pb)), f"{path}: texts out of step with the playbook"
        for en, translated in f["texts"].items():
            assert any(SCRIPT[f["language"]] <= ord(ch) < SCRIPT[f["language"]] + 0x80 for ch in translated), (path.name, en)
            assert references(translated) == references(en), (path.name, en, references(en), references(translated))
        if f["language"] == "mr":
            marathi.add(key)
    assert marathi == set(playbooks), "every playbook needs its Marathi draft"


def test_the_same_english_playbook_text_has_one_marathi_translation():
    """The screens look a translation up by the English text, over every playbook of the user's state."""
    seen = {}
    for path in sorted(ROOT.glob("*/playbook-texts/*.mr.json")):
        for en, translated in json.loads(path.read_text(encoding="utf-8"))["texts"].items():
            assert seen.setdefault(en, translated) == translated, (path.name, en)
