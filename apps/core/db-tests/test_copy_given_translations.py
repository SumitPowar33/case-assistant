"""V81: whether the checked translations of statements were in a recorded copy of the final report, checked straight in the
database. All data is fictional."""
import psycopg
import pytest

from test_accused_copy_given import REFUSED, SIGNED_AT, SIGNED_ON, UNDO, _accused, _signed
from test_schema import db, one, seed_case  # noqa: F401  (db is the fixture)
from test_statement_exclusions import _statement

GIVE = "INSERT INTO accused_copy_given(fir_id,person_id,given_to,given_on,recorded_by,with_translations) VALUES (%s,%s,%s,%s,%s,%s) RETURNING id"
MAY = "SELECT copy_may_hold_translations(%s)"
BEFORE, AFTER = "2026-09-10 10:00+05:30", "2026-09-11 10:00+05:30"   # the report is signed on the 10th at 23:30


def _case(db, recorded=BEFORE, checked=BEFORE, sign="signed"):
    st, io, fir = seed_case(db)
    s = _statement(db, fir, io)
    db.execute("ALTER TABLE witness_statement DISABLE TRIGGER USER")   # made in Marathi, on the day the test needs
    db.execute("UPDATE witness_statement SET language='mr', recorded_at=%s WHERE id=%s", (recorded, s))
    db.execute("ALTER TABLE witness_statement ENABLE TRIGGER USER")
    if checked:
        db.execute("INSERT INTO statement_translation(statement_id,translated_text,ai_text,ai_request_id,checked_by) "
                   "VALUES (%s,'I saw the fictional van.','I saw the fictional van.',gen_random_uuid(),%s)", (s, io))
        db.execute("ALTER TABLE statement_translation DISABLE TRIGGER USER")
        db.execute("UPDATE statement_translation SET checked_at=%s WHERE statement_id=%s", (checked, s))
        db.execute("ALTER TABLE statement_translation ENABLE TRIGGER USER")
    if sign:
        _signed(db, st, fir, io, until=sign)
    return st, io, fir, _accused(db, fir, label="A7")


def test_yes_and_no_are_kept_and_an_older_record_says_nothing(db):
    st, io, fir, a = _case(db)
    assert one(db, MAY, fir)[0] is True
    yes = one(db, GIVE, fir, a, "court", SIGNED_ON, io, True)[0]
    no = one(db, GIVE, fir, a, "accused", SIGNED_ON, io, False)[0]
    old = one(db, "INSERT INTO accused_copy_given(fir_id,person_id,given_to,given_on,recorded_by) VALUES (%s,%s,'court',%s,%s) RETURNING id",
              fir, _accused(db, fir, label="A8"), SIGNED_ON, io)[0]
    said = {r[0]: r[1] for r in db.execute("SELECT id, with_translations FROM accused_copy_given").fetchall()}
    assert said == {yes: True, no: False, old: None}
    with pytest.raises(REFUSED, match="kept as written"):
        db.execute("UPDATE accused_copy_given SET with_translations=false WHERE id=%s", (yes,))


@pytest.mark.parametrize("case", [dict(checked=None), dict(checked=AFTER), dict(recorded=AFTER), dict(sign="approved")],
                         ids=["no translation", "checked after the signing", "statement after the signing", "not signed"])
def test_yes_is_refused_where_no_translation_could_be_in_a_copy(db, case):
    st, io, fir, a = _case(db, **case)
    assert one(db, MAY, fir)[0] is False
    with pytest.raises(REFUSED):
        db.execute(GIVE, (fir, a, "court", SIGNED_ON, io, True))


@pytest.mark.parametrize("hide", ["UPDATE fir SET sexual_offence=true WHERE id=%s", "UPDATE person SET identity_masked=true WHERE fir_id=%s"],
                         ids=["protected case", "masked person"])
def test_yes_is_refused_on_a_protected_case_and_with_a_masked_person(db, hide):
    st, io, fir, a = _case(db)
    db.execute(hide, (fir,))
    assert one(db, MAY, fir)[0] is False
    with pytest.raises(REFUSED, match="no checked translation"):
        db.execute(GIVE, (fir, a, "court", SIGNED_ON, io, True))
    one(db, GIVE, fir, a, "court", SIGNED_ON, io, None)


def test_a_wrong_answer_is_taken_back_with_its_own_reason_and_the_list_stays_closed(db):
    st, io, fir, a = _case(db)
    g = one(db, GIVE, fir, a, "court", SIGNED_ON, io, True)[0]
    with pytest.raises(REFUSED):
        db.execute(UNDO, (g, "typed words", io))
    db.execute(UNDO, (g, "wrong_translation", io))
    one(db, GIVE, fir, a, "court", SIGNED_ON, io, False)
