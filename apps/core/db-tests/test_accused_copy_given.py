"""V79: the record that an accused's copy of the signed final report was submitted to the court (BNSS 193(8)) or handed to
the accused (230), and one standing request for the same words of a statement (V78), checked straight in the database.
All data is fictional."""
import datetime as dt
import threading

import psycopg
import pytest

from test_schema import URL, db, one, seed_case  # noqa: F401  (db is the fixture)
from test_statement_exclusions import ASK, BACK, PART, WHY, _other_fir, _statement

REFUSED = (psycopg.errors.RaiseException, psycopg.errors.CheckViolation)
TEXT = "A fictional text of more than twenty characters."
GIVE = "INSERT INTO accused_copy_given(fir_id,person_id,given_to,given_on,recorded_by) VALUES (%s,%s,%s,%s,%s) RETURNING id"
UNDO = "INSERT INTO accused_copy_given_withdrawal(given_id,reason,withdrawn_by) VALUES (%s,%s,%s)"
SIGNED_AT = "2026-09-10 23:30+05:30"   # 18:00 UTC of the same day: the day is India's
SIGNED_ON = dt.date(2026, 9, 10)


def _today(db):
    return one(db, "SELECT ist_date(clock_timestamp())")[0]


def _accused(db, fir, role="accused", label="A1"):
    return one(db, "INSERT INTO person(fir_id,role,label,full_name) VALUES (%s,%s,%s,'Fictional Person') RETURNING id", fir, role, label)[0]


def _signed(db, st, fir, io, until="signed"):
    sho = one(db, "INSERT INTO app_user(station_id,full_name,rank,role) VALUES (%s,'Demo Head','PI','sho') RETURNING id", st)[0]
    d = one(db, "INSERT INTO final_report_draft(fir_id,language,facts_text,evidence_text,created_by) VALUES (%s,'en',%s,%s,%s) RETURNING id", fir, TEXT, TEXT, io)[0]
    for status, extra, args in (("submitted", "submitted_by", io), ("approved", "decided_by", sho), ("signed", "signed_by", io)):
        db.execute(f"UPDATE final_report_draft SET status=%s, {extra}=%s, updated_at=%s WHERE id=%s", (status, args, SIGNED_AT, d))
        if status == until:
            break


def test_a_copy_is_recorded_only_from_a_signed_report(db):
    st, io, fir = seed_case(db)
    a = _accused(db, fir)
    with pytest.raises(REFUSED):   # no report at all
        db.execute(GIVE, (fir, a, "court", SIGNED_ON, io))
    _signed(db, st, fir, io, until="approved")
    with pytest.raises(REFUSED):   # approved is not signed
        db.execute(GIVE, (fir, a, "court", SIGNED_ON, io))
    db.execute("UPDATE final_report_draft SET status='signed', signed_by=%s, updated_at=%s WHERE fir_id=%s", (io, SIGNED_AT, fir))
    one(db, GIVE, fir, a, "court", SIGNED_ON, io)


def test_the_day_runs_from_the_signing_to_today_in_india(db):
    st, io, fir = seed_case(db)
    a = _accused(db, fir)
    _signed(db, st, fir, io)
    today = _today(db)
    for bad in (SIGNED_ON - dt.timedelta(days=1), today + dt.timedelta(days=1)):
        with pytest.raises(REFUSED):
            db.execute(GIVE, (fir, a, "court", bad, io))
    one(db, GIVE, fir, a, "court", SIGNED_ON, io)
    one(db, GIVE, fir, a, "accused", today, io)


def test_only_an_accused_of_that_case_and_only_the_two_receivers(db):
    st, io, fir = seed_case(db)
    _signed(db, st, fir, io)
    a, witness = _accused(db, fir), _accused(db, fir, "witness", "W1")
    suspect = _accused(db, fir, "suspect", "S1")
    other = _other_fir(db, st, io)
    stranger = _accused(db, other, label="A9")
    for person in (witness, suspect, stranger):
        with pytest.raises(REFUSED):
            db.execute(GIVE, (fir, person, "court", SIGNED_ON, io))
    with pytest.raises(REFUSED):
        db.execute(GIVE, (fir, a, "newspaper", SIGNED_ON, io))
    with pytest.raises(REFUSED):   # a case with no signed report of its own
        db.execute(GIVE, (other, stranger, "court", SIGNED_ON, io))


def test_a_record_is_kept_as_written_and_taken_back_once_with_a_listed_reason(db):
    st, io, fir = seed_case(db)
    _signed(db, st, fir, io)
    a = _accused(db, fir)
    x = one(db, GIVE, fir, a, "court", SIGNED_ON, io)[0]
    with pytest.raises(psycopg.errors.UniqueViolation):   # the same record twice
        db.execute(GIVE, (fir, a, "court", SIGNED_ON, io))
    for change in ("UPDATE accused_copy_given SET given_to = 'accused' WHERE id = %s", "DELETE FROM accused_copy_given WHERE id = %s"):
        with pytest.raises(REFUSED):
            db.execute(change, (x,))
    with pytest.raises(REFUSED):   # no free text
        db.execute(UNDO, (x, "Fictional words typed by an officer", io))
    db.execute(UNDO, (x, "wrong_day", io))
    with pytest.raises(psycopg.errors.UniqueViolation):
        db.execute(UNDO, (x, "not_given", io))
    for change in ("UPDATE accused_copy_given_withdrawal SET reason = 'not_given' WHERE given_id = %s",
                   "DELETE FROM accused_copy_given_withdrawal WHERE given_id = %s"):
        with pytest.raises(REFUSED):
            db.execute(change, (x,))
    one(db, GIVE, fir, a, "court", SIGNED_ON, io)   # once taken back it may be written again


def _at_the_same_time(db, sql, args):
    """The same insert from a second connection while the first is not yet committed: the second must wait and be refused."""
    schema = one(db, "SELECT current_schema()")[0]
    first, second = (psycopg.connect(URL, options=f"-c search_path={schema},public") for _ in range(2))
    outcome = []

    def other():
        try:
            second.execute(sql, args)
            second.commit()
            outcome.append("kept")
        except psycopg.errors.UniqueViolation:
            second.rollback()
            outcome.append("refused")

    try:
        first.execute(sql, args)
        thread = threading.Thread(target=other)
        thread.start()
        thread.join(0.5)
        assert thread.is_alive(), outcome   # it waits for the first
        first.commit()
        thread.join(10)
        assert outcome == ["refused"]
    finally:
        first.close()
        second.close()


def test_two_saves_at_the_same_instant_keep_one_request_to_leave_words_out(db):
    st, io, fir = seed_case(db)
    s = _statement(db, fir, io)
    _at_the_same_time(db, ASK, (fir, s, PART, "not_relevant", WHY, io))
    with pytest.raises(psycopg.errors.UniqueViolation):   # nor one after the other
        db.execute(ASK, (fir, s, PART, "not_essential", WHY, io))
    x = one(db, "SELECT id FROM statement_exclusion WHERE statement_id = %s", s)[0]
    db.execute(BACK, (x, "Fictional reason to take it back", io))
    one(db, ASK, fir, s, PART, "not_relevant", WHY, io)


def test_two_saves_at_the_same_instant_keep_one_record_of_a_copy(db):
    st, io, fir = seed_case(db)
    _signed(db, st, fir, io)
    _at_the_same_time(db, GIVE, (fir, _accused(db, fir), "court", SIGNED_ON, io))
