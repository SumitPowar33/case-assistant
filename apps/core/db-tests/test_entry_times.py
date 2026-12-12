"""V82 and V83: the moment a notice's reply, a 63(4) certificate, a seized item and a custody hand-over are put on record,
kept beside the time the officer writes, and the arrests as they stood on record at a moment (V83 `arrest_as_of`), so an
accused's copy can leave out what was put on record after the signing. All data is fictional."""
import datetime as dt

import psycopg
import pytest

from test_schema import MIGRATIONS, URL, db, one, seed_case  # noqa: F401  (db is the fixture)

V82 = next(m for m in MIGRATIONS if m.name.startswith("V82__"))
V83 = next(m for m in MIGRATIONS if m.name.startswith("V83__"))
H = "a" * 64


def _item(db, fir):
    return one(db, """INSERT INTO evidence_item(fir_id,label,description,kind,seized_at,seizure_memo,sha256)
                      VALUES (%s,'214/E-01','Fictional phone','electronic','2026-08-19 10:00+05:30','N-01',%s) RETURNING id""", fir, H)[0]


def _notice(db, fir, io):
    return one(db, """INSERT INTO notice(fir_id,kind,addressee,items_requested,body,status,signed_by,issued_at)
                      VALUES (%s,'BNSS_94','Fictional Bank','{statement}','Fictional demand.','sent',%s,'2026-08-19 10:00+05:30') RETURNING id""", fir, io)[0]


CERT = """INSERT INTO certificate_63_4(item_id,part,signer_name,device_type,hash_algo,hash_value,signed_at,place)
          VALUES (%s,'A','Fictional signer','mobile phone','SHA256',%s,'2026-08-20 10:00+05:30','Fictional Station') RETURNING id"""
REPLY = "INSERT INTO notice_reply(notice_id,received_at,channel) VALUES (%s,'2026-08-21 10:00+05:30','email') RETURNING id"


def test_a_new_reply_and_certificate_carry_the_moment_they_were_put_on_record_which_cannot_be_changed(db):
    st, io, fir = seed_case(db)
    reply = one(db, REPLY, _notice(db, fir, io))[0]
    cert = one(db, CERT, _item(db, fir), H)[0]
    for table, row in (("notice_reply", reply), ("certificate_63_4", cert)):
        at = one(db, f"SELECT recorded_at FROM {table} WHERE id=%s", row)[0]
        assert at is not None and one(db, "SELECT %s > now() - interval '1 minute'", at)[0]   # now, not the day written on it
        with pytest.raises(psycopg.errors.RaiseException):
            db.execute(f"UPDATE {table} SET recorded_at = '2026-08-01' WHERE id=%s", (row,))


def test_rows_made_before_the_migration_say_nothing_of_when_they_were_put_on_record():
    conn = psycopg.connect(URL, autocommit=True)
    schema = "t_v82"
    conn.execute(f"DROP SCHEMA IF EXISTS {schema} CASCADE")
    conn.execute(f"CREATE SCHEMA {schema}")
    conn.execute(f"SET search_path TO {schema}, public")
    try:
        for m in MIGRATIONS[:MIGRATIONS.index(V82)]:
            conn.execute(m.read_text())
        st, io, fir = seed_case(conn)
        reply = one(conn, REPLY, _notice(conn, fir, io))[0]
        cert = one(conn, CERT, _item(conn, fir), H)[0]
        conn.execute(V82.read_text())
        # null, never the moment of the migration (that would put every older reply after every older signing)
        assert one(conn, "SELECT recorded_at FROM notice_reply WHERE id=%s", reply)[0] is None
        assert one(conn, "SELECT recorded_at FROM certificate_63_4 WHERE id=%s", cert)[0] is None
    finally:
        conn.execute(f"DROP SCHEMA {schema} CASCADE")
        conn.close()


HAND_OVER = """INSERT INTO custody_event(item_id,at,handed_by,received_by,location,purpose,seal_intact)
               VALUES (%s,'2026-08-21 10:00+05:30','Fictional A','Fictional B','Fictional shelf','Fictional',true) RETURNING id"""


def test_a_new_seized_item_and_hand_over_carry_the_moment_they_were_put_on_record_which_cannot_be_changed(db):
    st, io, fir = seed_case(db)
    item = _item(db, fir)
    hand_over = one(db, HAND_OVER, item)[0]
    for table, row in (("evidence_item", item), ("custody_event", hand_over)):
        at = one(db, f"SELECT recorded_at FROM {table} WHERE id=%s", row)[0]
        assert at is not None and one(db, "SELECT %s > now() - interval '1 minute'", at)[0]
        with pytest.raises(psycopg.errors.RaiseException):
            db.execute(f"UPDATE {table} SET recorded_at = '2026-08-01' WHERE id=%s", (row,))
        with pytest.raises(psycopg.errors.RaiseException):
            db.execute(f"UPDATE {table} SET recorded_at = NULL WHERE id=%s", (row,))
    # the item's description may still be bettered (V28); its moment stays
    db.execute("UPDATE evidence_item SET description = 'Fictional phone, black' WHERE id=%s", (item,))


def test_seized_items_and_hand_overs_made_before_the_migration_say_nothing_of_when_they_were_put_on_record():
    conn = psycopg.connect(URL, autocommit=True)
    schema = "t_v83"
    conn.execute(f"DROP SCHEMA IF EXISTS {schema} CASCADE")
    conn.execute(f"CREATE SCHEMA {schema}")
    conn.execute(f"SET search_path TO {schema}, public")
    try:
        for m in MIGRATIONS[:MIGRATIONS.index(V83)]:
            conn.execute(m.read_text())
        st, io, fir = seed_case(conn)
        item = _item(conn, fir)
        hand_over = one(conn, HAND_OVER, item)[0]
        conn.execute(V83.read_text())
        assert one(conn, "SELECT recorded_at FROM evidence_item WHERE id=%s", item)[0] is None
        assert one(conn, "SELECT recorded_at FROM custody_event WHERE id=%s", hand_over)[0] is None
        conn.execute("UPDATE evidence_item SET description = 'Fictional phone, black' WHERE id=%s", (item,))   # an older row stays editable
    finally:
        conn.execute(f"DROP SCHEMA {schema} CASCADE")
        conn.close()


def _accused(db, fir, label):
    return one(db, "INSERT INTO person(fir_id,role,label,full_name) VALUES (%s,'accused',%s,'Fictional Accused') RETURNING id", fir, label)[0]


ARREST = """INSERT INTO arrest(person_id,arrested_at,place,grounds,informed_name,arresting_officer,max_punishment,recorded_by,recorded_at,
                               first_remand_on,remand_recorded_by,remand_recorded_at)
            VALUES (%s,'2026-09-01 10:00+05:30','Fictional place','{x}','Fictional relative',%s,'less_than_10_years',%s,%s,%s,%s,%s) RETURNING id"""
AS_OF = "SELECT arrested_at, first_remand_on, max_punishment, released_on, release_basis FROM arrest_as_of(%s) WHERE id=%s"


def test_an_arrest_as_of_a_moment_holds_only_what_was_on_record_then(db):
    st, io, fir = seed_case(db)
    a = one(db, ARREST, _accused(db, fir, "A1"), io, io, "2026-09-01 11:00+05:30", "2026-09-02", io, "2026-09-02 12:00+05:30")[0]
    db.execute("""UPDATE arrest SET released_on='2026-09-05', release_basis='bail', release_recorded_by=%s, release_recorded_at='2026-09-05 12:00+05:30'
                  WHERE id=%s""", (io, a))
    # put on record on 10 Sep, dated 1 Sep: an arrest memo written late
    late = one(db, ARREST, _accused(db, fir, "A2"), io, io, "2026-09-10 11:00+05:30", None, None, None)[0]
    assert one(db, "SELECT count(*) FROM arrest_as_of('2026-09-09 00:00+05:30') WHERE id=%s", late)[0] == 0
    assert one(db, "SELECT count(*) FROM arrest_as_of('2026-09-10 11:00+05:30') WHERE id=%s", late)[0] == 1
    # before it was put on record, and before the arrest itself: no arrest
    assert one(db, "SELECT count(*) FROM arrest_as_of('2026-09-01 10:30+05:30') WHERE id=%s", a)[0] == 0
    # the remand and the release each count from the moment they were recorded (not from their day alone)
    assert one(db, AS_OF, "2026-09-01 12:00+05:30", a) == (one(db, "SELECT timestamptz '2026-09-01 10:00+05:30'")[0], None, "less_than_10_years", None, None)
    assert one(db, AS_OF, "2026-09-02 11:59+05:30", a)[1] is None
    assert one(db, AS_OF, "2026-09-02 12:00+05:30", a)[1] == dt.date(2026, 9, 2)
    assert one(db, AS_OF, "2026-09-05 11:59+05:30", a)[3:] == (None, None)
    assert one(db, AS_OF, "2026-09-05 12:00+05:30", a)[3:] == (dt.date(2026, 9, 5), "bail")
    # a correction and a time correction count from when they were recorded; a later one replaces them from its own moment
    c1 = one(db, """INSERT INTO arrest_correction(arrest_id,first_remand_on,max_punishment,released_on,release_basis,reason,recorded_by,recorded_at)
                    VALUES (%s,'2026-09-03','life',NULL,NULL,'Fictional reason one.',%s,'2026-09-20 10:00+05:30') RETURNING id""", a, io)[0]
    one(db, """INSERT INTO arrest_correction(arrest_id,supersedes,first_remand_on,max_punishment,released_on,release_basis,reason,recorded_by,recorded_at)
               VALUES (%s,%s,'2026-09-04','death','2026-09-06','other','Fictional reason two.',%s,'2026-09-25 10:00+05:30') RETURNING id""", a, c1, io)
    t1 = one(db, """INSERT INTO arrest_time_correction(arrest_id,arrested_at,reason,recorded_by,recorded_at)
                    VALUES (%s,'2026-09-01 08:00+05:30','Fictional reason one.',%s,'2026-09-20 10:00+05:30') RETURNING id""", a, io)[0]
    one(db, """INSERT INTO arrest_time_correction(arrest_id,supersedes,arrested_at,reason,recorded_by,recorded_at)
               VALUES (%s,%s,'2026-09-01 09:00+05:30','Fictional reason two.',%s,'2026-09-25 10:00+05:30') RETURNING id""", a, t1, io)
    hour = lambda h: one(db, "SELECT timestamptz '2026-09-01 00:00+05:30' + %s * interval '1 hour'", h)[0]
    assert one(db, AS_OF, "2026-09-19 10:00+05:30", a) == (hour(10), dt.date(2026, 9, 2), "less_than_10_years", dt.date(2026, 9, 5), "bail")
    assert one(db, AS_OF, "2026-09-20 10:00+05:30", a) == (hour(8), dt.date(2026, 9, 3), "life", None, None)
    assert one(db, AS_OF, "2026-09-25 10:00+05:30", a) == (hour(9), dt.date(2026, 9, 4), "death", dt.date(2026, 9, 6), "other")


def test_an_arrest_as_of_infinity_is_the_arrest_as_it_stands(db):
    st, io, fir = seed_case(db)
    plain = one(db, ARREST, _accused(db, fir, "A1"), io, io, "2026-09-01 11:00+05:30", None, None, None)[0]
    remanded = one(db, ARREST, _accused(db, fir, "A2"), io, io, "2026-09-01 11:00+05:30", "2026-09-02", io, "2026-09-02 12:00+05:30")[0]
    corrected = one(db, ARREST, _accused(db, fir, "A3"), io, io, "2026-09-01 11:00+05:30", "2026-09-02", io, "2026-09-02 12:00+05:30")[0]
    one(db, """INSERT INTO arrest_correction(arrest_id,first_remand_on,max_punishment,released_on,release_basis,reason,recorded_by)
               VALUES (%s,NULL,'life','2026-09-03','bail','Fictional reason one.',%s) RETURNING id""", corrected, io)
    one(db, """INSERT INTO arrest_time_correction(arrest_id,arrested_at,reason,recorded_by)
               VALUES (%s,'2026-09-01 08:00+05:30','Fictional reason one.',%s) RETURNING id""", corrected, io)
    cols = "id, person_id, arrested_at, first_remand_on, max_punishment, released_on, release_basis"
    now = db.execute(f"SELECT {cols} FROM arrest_current ORDER BY id").fetchall()
    assert len(now) == 3 and {r[0] for r in now} == {plain, remanded, corrected}
    assert db.execute(f"SELECT {cols} FROM arrest_as_of('infinity') ORDER BY id").fetchall() == now


V89 = next(m for m in MIGRATIONS if m.name.startswith("V89__"))
DRAFT = """INSERT INTO notice(fir_id,kind,addressee,items_requested,body,status)
           VALUES (%s,'BNSS_94','Fictional Bank','{statement}','Fictional demand.','draft') RETURNING id"""


def test_a_notice_is_put_on_record_as_sent_when_it_is_sent_and_that_moment_never_changes(db):
    """V89 (weekly review 12 Dec 2026): a draft sent after the signing but dated before it must not reach the copy."""
    st, io, fir = seed_case(db)
    draft = one(db, DRAFT, fir)[0]
    made = one(db, "SELECT sent_recorded_at FROM notice WHERE id=%s", draft)[0]
    db.execute("SELECT pg_sleep(0.01)")
    db.execute("UPDATE notice SET status='sent', signed_by=%s, issued_at='2026-08-19 10:00+05:30' WHERE id=%s", (io, draft))
    sent = one(db, "SELECT sent_recorded_at FROM notice WHERE id=%s", draft)[0]
    assert sent > made and one(db, "SELECT %s > now() - interval '1 minute'", sent)[0]   # the sending, not the day typed
    with pytest.raises(psycopg.errors.RaiseException):
        db.execute("UPDATE notice SET sent_recorded_at = '2026-08-01' WHERE id=%s", (draft,))
    db.execute("UPDATE notice SET status='complete' WHERE id=%s", (draft,))   # a later step keeps it
    assert one(db, "SELECT sent_recorded_at FROM notice WHERE id=%s", draft)[0] == sent
    made_sent = _notice(db, fir, io)   # a notice made already sent is put on record at its insert
    assert one(db, "SELECT sent_recorded_at > now() - interval '1 minute' FROM notice WHERE id=%s", made_sent)[0]
    assert one(db, "SELECT count(*) FROM pg_indexes WHERE indexname = 'money_hold_release_fir' AND schemaname = current_schema()")[0] == 1


def test_notices_made_before_v89_say_nothing_of_when_they_were_sent():
    conn = psycopg.connect(URL, autocommit=True)
    schema = "t_v89"
    conn.execute(f"DROP SCHEMA IF EXISTS {schema} CASCADE")
    conn.execute(f"CREATE SCHEMA {schema}")
    conn.execute(f"SET search_path TO {schema}, public")
    try:
        for m in MIGRATIONS[:MIGRATIONS.index(V89)]:
            conn.execute(m.read_text())
        st, io, fir = seed_case(conn)
        sent = _notice(conn, fir, io)
        conn.execute(V89.read_text())
        assert one(conn, "SELECT sent_recorded_at FROM notice WHERE id=%s", sent)[0] is None
    finally:
        conn.execute(f"DROP SCHEMA {schema} CASCADE")
        conn.close()


def test_a_sent_notice_never_goes_back_to_draft_and_its_moments_are_not_written_by_hand(db):
    """V90 (breaker 12 Dec 2026): a sent notice put back to draft and sent again got a later moment of sending, and an insert
    could write any moment (or none, read as an older row by the day typed); the day of issue of a sent notice could change."""
    st, io, fir = seed_case(db)
    sent = _notice(db, fir, io)
    for change in ("status='draft'", "issued_at='2026-08-01 10:00+05:30'"):
        with pytest.raises(psycopg.errors.RaiseException):
            db.execute(f"UPDATE notice SET {change} WHERE id=%s", (sent,))
    for written in ("'2026-08-01'", "NULL"):
        row = one(db, f"""INSERT INTO notice(fir_id,kind,addressee,items_requested,body,status,signed_by,issued_at,sent_recorded_at)
                          VALUES (%s,'BNSS_94','Fictional Bank','{{statement}}','Fictional demand.','sent',%s,'2026-08-19 10:00+05:30',{written})
                          RETURNING sent_recorded_at > now() - interval '1 minute'""", fir, io)[0]
        assert row is True   # the moment of the insert, whatever was written
    draft = one(db, DRAFT, fir)[0]
    db.execute("UPDATE notice SET issued_at='2026-08-19 10:00+05:30', body='Fictional demand, corrected.' WHERE id=%s", (draft,))   # a draft may still change
